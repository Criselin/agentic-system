package com.enterprise.ai.service.config;

import com.enterprise.ai.domain.config.AgentConfig;
import com.enterprise.ai.domain.config.MCPServerConfig;
import com.enterprise.ai.domain.config.SubAgentConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Slf4j
@Service
public class ConfigurationManager {

    private final Map<String, AgentConfig> agentConfigs = new ConcurrentHashMap<>();
    private final Map<String, SubAgentConfig> subAgentConfigs = new ConcurrentHashMap<>();
    private final Map<String, MCPServerConfig> mcpServerConfigs = new ConcurrentHashMap<>();
    private final Map<String, String> configVersions = new ConcurrentHashMap<>();
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper yamlMapper;
    private final String configBasePath;
    private final Long reloadInterval;

    public ConfigurationManager(
            RedisTemplate<String, Object> redisTemplate,
            @Value("${agentic.config.base-path:./config}") String configBasePath,
            @Value("${agentic.config.reload-interval:60000}") Long reloadInterval) {
        this.redisTemplate = redisTemplate;
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
        this.configBasePath = configBasePath;
        this.reloadInterval = reloadInterval;
    }

    @PostConstruct
    public void initialize() {
        log.info("Initializing Configuration Manager - base path: {}", configBasePath);
        
        File configDir = new File(configBasePath);
        if (!configDir.exists()) {
            log.warn("Config directory does not exist, creating: {}", configBasePath);
            configDir.mkdirs();
        }
        
        loadAllConfigurations();
        loadFromCache();
    }

    @Scheduled(fixedDelayString = "${agentic.config.reload-interval:60000}")
    public void reloadConfigurations() {
        log.debug("Reloading configurations from disk");
        loadAllConfigurations();
    }

    public Optional<AgentConfig> getAgentConfig(String agentId) {
        AgentConfig config = agentConfigs.get(agentId);
        if (config == null) {
            config = loadFromCacheOrDisk(agentId, AgentConfig.class, "agents");
            if (config != null) {
                agentConfigs.put(agentId, config);
            }
        }
        return Optional.ofNullable(config);
    }

    public Optional<SubAgentConfig> getSubAgentConfig(String subAgentId) {
        SubAgentConfig config = subAgentConfigs.get(subAgentId);
        if (config == null) {
            config = loadFromCacheOrDisk(subAgentId, SubAgentConfig.class, "subagents");
            if (config != null) {
                subAgentConfigs.put(subAgentId, config);
            }
        }
        return Optional.ofNullable(config);
    }

    public Optional<MCPServerConfig> getMCPServerConfig(String serverId) {
        MCPServerConfig config = mcpServerConfigs.get(serverId);
        if (config == null) {
            config = loadFromCacheOrDisk(serverId, MCPServerConfig.class, "mcp-servers");
            if (config != null) {
                mcpServerConfigs.put(serverId, config);
            }
        }
        return Optional.ofNullable(config);
    }

    public void saveAgentConfig(AgentConfig config) {
        log.info("Saving agent config: {}", config.getAgentId());
        
        validateAgentConfig(config);
        
        String version = generateVersion();
        config.setVersion(version);
        
        agentConfigs.put(config.getAgentId(), config);
        configVersions.put(config.getAgentId(), version);
        
        saveToDisk(config, "agents", config.getAgentId());
        saveToCache(config, "agents", config.getAgentId());
        
        log.info("Agent config saved successfully: {} (version: {})", config.getAgentId(), version);
    }

    public void saveSubAgentConfig(SubAgentConfig config) {
        log.info("Saving sub-agent config: {}", config.getSubAgentId());
        
        validateSubAgentConfig(config);
        
        subAgentConfigs.put(config.getSubAgentId(), config);
        
        saveToDisk(config, "subagents", config.getSubAgentId());
        saveToCache(config, "subagents", config.getSubAgentId());
        
        log.info("Sub-agent config saved successfully: {}", config.getSubAgentId());
    }

    public void saveMCPServerConfig(MCPServerConfig config) {
        log.info("Saving MCP server config: {}", config.getServerId());
        
        validateMCPServerConfig(config);
        
        mcpServerConfigs.put(config.getServerId(), config);
        
        saveToDisk(config, "mcp-servers", config.getServerId());
        saveToCache(config, "mcp-servers", config.getServerId());
        
        log.info("MCP server config saved successfully: {}", config.getServerId());
    }

    public List<AgentConfig> getAllAgentConfigs() {
        return new ArrayList<>(agentConfigs.values());
    }

    public List<SubAgentConfig> getAllSubAgentConfigs() {
        return new ArrayList<>(subAgentConfigs.values());
    }

    public List<MCPServerConfig> getAllMCPServerConfigs() {
        return new ArrayList<>(mcpServerConfigs.values());
    }

    public String getConfigVersion(String agentId) {
        return configVersions.get(agentId);
    }

    private void loadAllConfigurations() {
        loadConfigurationsFromDirectory("agents", AgentConfig.class, agentConfigs);
        loadConfigurationsFromDirectory("subagents", SubAgentConfig.class, subAgentConfigs);
        loadConfigurationsFromDirectory("mcp-servers", MCPServerConfig.class, mcpServerConfigs);
    }

    private <T> void loadConfigurationsFromDirectory(String subDir, Class<T> configClass, Map<String, T> targetMap) {
        Path dirPath = Paths.get(configBasePath, subDir);
        
        if (!Files.exists(dirPath)) {
            log.debug("Config directory does not exist: {}", dirPath);
            return;
        }

        try (Stream<Path> paths = Files.walk(dirPath)) {
            paths.filter(Files::isRegularFile)
                 .filter(path -> path.toString().endsWith(".yml") || path.toString().endsWith(".yaml"))
                 .forEach(path -> {
                     try {
                         T config = yamlMapper.readValue(path.toFile(), configClass);
                         String id = extractId(config);
                         if (id != null) {
                             targetMap.put(id, config);
                             log.debug("Loaded config: {} from {}", id, path);
                         }
                     } catch (IOException e) {
                         log.error("Failed to load config from {}: {}", path, e.getMessage());
                     }
                 });
        } catch (IOException e) {
            log.error("Failed to walk config directory {}: {}", dirPath, e.getMessage());
        }
    }

    private <T> T loadFromCacheOrDisk(String id, Class<T> configClass, String subDir) {
        String cacheKey = buildCacheKey(subDir, id);
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        
        if (cached != null && configClass.isInstance(cached)) {
            log.debug("Config loaded from cache: {}", id);
            return configClass.cast(cached);
        }

        Path filePath = Paths.get(configBasePath, subDir, id + ".yml");
        if (Files.exists(filePath)) {
            try {
                T config = yamlMapper.readValue(filePath.toFile(), configClass);
                saveToCache(config, subDir, id);
                return config;
            } catch (IOException e) {
                log.error("Failed to load config from disk: {}", filePath, e);
            }
        }

        return null;
    }

    private void loadFromCache() {
        log.debug("Loading configurations from Redis cache");
    }

    private <T> void saveToDisk(T config, String subDir, String id) {
        Path dirPath = Paths.get(configBasePath, subDir);
        try {
            Files.createDirectories(dirPath);
            Path filePath = dirPath.resolve(id + ".yml");
            yamlMapper.writeValue(filePath.toFile(), config);
            log.debug("Config saved to disk: {}", filePath);
        } catch (IOException e) {
            log.error("Failed to save config to disk: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to save configuration", e);
        }
    }

    private <T> void saveToCache(T config, String subDir, String id) {
        String cacheKey = buildCacheKey(subDir, id);
        redisTemplate.opsForValue().set(cacheKey, config, 1, TimeUnit.HOURS);
        log.debug("Config saved to cache: {}", cacheKey);
    }

    private String buildCacheKey(String subDir, String id) {
        return String.format("config:%s:%s", subDir, id);
    }

    private String extractId(Object config) {
        if (config instanceof AgentConfig) {
            return ((AgentConfig) config).getAgentId();
        } else if (config instanceof SubAgentConfig) {
            return ((SubAgentConfig) config).getSubAgentId();
        } else if (config instanceof MCPServerConfig) {
            return ((MCPServerConfig) config).getServerId();
        }
        return null;
    }

    private String generateVersion() {
        return "v" + System.currentTimeMillis();
    }

    private void validateAgentConfig(AgentConfig config) {
        if (config.getAgentId() == null || config.getAgentId().isEmpty()) {
            throw new IllegalArgumentException("Agent ID is required");
        }
        if (config.getLoopStrategy() == null) {
            throw new IllegalArgumentException("Loop strategy is required");
        }
    }

    private void validateSubAgentConfig(SubAgentConfig config) {
        if (config.getSubAgentId() == null || config.getSubAgentId().isEmpty()) {
            throw new IllegalArgumentException("Sub-agent ID is required");
        }
    }

    private void validateMCPServerConfig(MCPServerConfig config) {
        if (config.getServerId() == null || config.getServerId().isEmpty()) {
            throw new IllegalArgumentException("Server ID is required");
        }
        if (config.getEndpoint() == null || config.getEndpoint().isEmpty()) {
            throw new IllegalArgumentException("Endpoint is required");
        }
    }
}
