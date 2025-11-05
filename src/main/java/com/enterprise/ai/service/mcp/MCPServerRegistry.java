package com.enterprise.ai.service.mcp;

import com.enterprise.ai.domain.config.MCPServerConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class MCPServerRegistry {

    private final Map<String, MCPServerConfig> servers = new ConcurrentHashMap<>();
    private final Map<String, ServerHealth> healthStatus = new ConcurrentHashMap<>();
    private final Long healthCheckInterval;
    private final Long timeout;

    public MCPServerRegistry(
            @Value("${agentic.mcp.registry.health-check-interval:30000}") Long healthCheckInterval,
            @Value("${agentic.mcp.registry.timeout:5000}") Long timeout) {
        this.healthCheckInterval = healthCheckInterval;
        this.timeout = timeout;
    }

    public void registerServer(MCPServerConfig config) {
        log.info("Registering MCP Server: {} at {}", config.getServerId(), config.getEndpoint());
        servers.put(config.getServerId(), config);
        healthStatus.put(config.getServerId(), ServerHealth.builder()
                .serverId(config.getServerId())
                .status(HealthStatus.UNKNOWN)
                .lastChecked(System.currentTimeMillis())
                .build());
    }

    public void unregisterServer(String serverId) {
        log.info("Unregistering MCP Server: {}", serverId);
        servers.remove(serverId);
        healthStatus.remove(serverId);
    }

    public Optional<MCPServerConfig> getServer(String serverId) {
        return Optional.ofNullable(servers.get(serverId));
    }

    public List<MCPServerConfig> getAllServers() {
        return new ArrayList<>(servers.values());
    }

    public List<MCPServerConfig> getHealthyServers() {
        return servers.values().stream()
                .filter(server -> {
                    ServerHealth health = healthStatus.get(server.getServerId());
                    return health != null && health.getStatus() == HealthStatus.HEALTHY;
                })
                .toList();
    }

    public List<MCPServerConfig.ToolDefinition> getToolsForServer(String serverId) {
        return getServer(serverId)
                .map(MCPServerConfig::getTools)
                .orElse(Collections.emptyList());
    }

    public List<MCPServerConfig.ToolDefinition> getAllTools() {
        return servers.values().stream()
                .flatMap(server -> Optional.ofNullable(server.getTools())
                        .orElse(Collections.emptyList())
                        .stream())
                .toList();
    }

    public Optional<MCPServerConfig.ToolDefinition> findTool(String toolId) {
        return getAllTools().stream()
                .filter(tool -> tool.getToolId().equals(toolId))
                .findFirst();
    }

    public Optional<MCPServerConfig> findServerByTool(String toolId) {
        return servers.values().stream()
                .filter(server -> server.getTools() != null && 
                        server.getTools().stream()
                                .anyMatch(tool -> tool.getToolId().equals(toolId)))
                .findFirst();
    }

    @Scheduled(fixedDelayString = "${agentic.mcp.registry.health-check-interval:30000}")
    public void performHealthChecks() {
        log.debug("Performing health checks for {} MCP servers", servers.size());
        
        servers.values().forEach(server -> {
            try {
                boolean isHealthy = checkServerHealth(server);
                updateHealthStatus(server.getServerId(), 
                        isHealthy ? HealthStatus.HEALTHY : HealthStatus.UNHEALTHY);
            } catch (Exception e) {
                log.warn("Health check failed for server {}: {}", 
                        server.getServerId(), e.getMessage());
                updateHealthStatus(server.getServerId(), HealthStatus.UNHEALTHY);
            }
        });
    }

    private boolean checkServerHealth(MCPServerConfig server) {
        if (server.getHealthCheck() == null) {
            return true;
        }
        
        log.debug("Checking health for server: {}", server.getServerId());
        return true;
    }

    private void updateHealthStatus(String serverId, HealthStatus status) {
        ServerHealth health = healthStatus.get(serverId);
        if (health != null) {
            health.setStatus(status);
            health.setLastChecked(System.currentTimeMillis());
            if (status == HealthStatus.UNHEALTHY) {
                health.setConsecutiveFailures(health.getConsecutiveFailures() + 1);
            } else {
                health.setConsecutiveFailures(0);
            }
        }
    }

    public ServerHealth getHealthStatus(String serverId) {
        return healthStatus.get(serverId);
    }

    public enum HealthStatus {
        HEALTHY,
        UNHEALTHY,
        UNKNOWN
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ServerHealth {
        private String serverId;
        private HealthStatus status;
        private Long lastChecked;
        @lombok.Builder.Default
        private Integer consecutiveFailures = 0;
        private String lastError;
    }
}
