package com.enterprise.ai.service.memory;

import com.enterprise.ai.domain.AgentContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class MemoryService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final Integer shortTermWindow;
    private final Integer maxTokenBudget;
    private final Boolean enableEpisodic;
    private final Long ttlSeconds;

    public MemoryService(
            RedisTemplate<String, Object> redisTemplate,
            ObjectMapper objectMapper,
            @Value("${agentic.memory.short-term-window:10}") Integer shortTermWindow,
            @Value("${agentic.memory.max-token-budget:2000}") Integer maxTokenBudget,
            @Value("${agentic.memory.enable-episodic:true}") Boolean enableEpisodic,
            @Value("${agentic.memory.ttl-seconds:86400}") Long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.shortTermWindow = shortTermWindow;
        this.maxTokenBudget = maxTokenBudget;
        this.enableEpisodic = enableEpisodic;
        this.ttlSeconds = ttlSeconds;
    }

    public String resolveContext(String sessionId, String userId, Integer budgetTokens) {
        log.debug("Resolving context - sessionId: {}, userId: {}, budget: {}", sessionId, userId, budgetTokens);

        if (budgetTokens == null) {
            budgetTokens = maxTokenBudget;
        }

        StringBuilder context = new StringBuilder();

        Map<String, Object> profile = getProfile(userId);
        if (profile != null && !profile.isEmpty()) {
            context.append("User Profile:\n");
            profile.forEach((key, value) -> context.append("- ").append(key).append(": ").append(value).append("\n"));
            context.append("\n");
        }

        List<MemoryItem> shortTermMemories = getShortTermMemory(sessionId);
        if (!shortTermMemories.isEmpty()) {
            context.append("Recent Conversation:\n");
            for (MemoryItem memory : shortTermMemories) {
                context.append(memory.getText()).append("\n");
            }
            context.append("\n");
        }

        if (enableEpisodic) {
            List<MemoryItem> episodicMemories = searchEpisodicMemory(userId, "", 3);
            if (!episodicMemories.isEmpty()) {
                context.append("Relevant Past Interactions:\n");
                for (MemoryItem memory : episodicMemories) {
                    context.append("- ").append(memory.getText()).append("\n");
                }
            }
        }

        String result = context.toString();
        log.debug("Context resolved - length: {} chars", result.length());
        return result;
    }

    public void upsert(MemoryItem item) {
        log.debug("Upserting memory - type: {}, scope: {}", item.getType(), item.getScope());

        String key = buildKey(item);
        
        try {
            redisTemplate.opsForValue().set(key, item);
            
            if (item.getTtlSeconds() != null && item.getTtlSeconds() > 0) {
                redisTemplate.expire(key, item.getTtlSeconds(), TimeUnit.SECONDS);
            } else {
                redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
            }
            
            log.debug("Memory upserted successfully - key: {}", key);
        } catch (Exception e) {
            log.error("Failed to upsert memory: {}", e.getMessage(), e);
        }
    }

    public void upsertBatch(List<MemoryItem> items) {
        log.debug("Batch upserting {} memory items", items.size());
        items.forEach(this::upsert);
    }

    public List<MemoryItem> searchEpisodicMemory(String userId, String query, Integer topK) {
        log.debug("Searching episodic memory - userId: {}, query: {}, topK: {}", userId, query, topK);

        String pattern = buildKeyPattern(MemoryType.EPISODIC, MemoryScope.USER, userId);
        Set<String> keys = redisTemplate.keys(pattern);

        if (keys == null || keys.isEmpty()) {
            return Collections.emptyList();
        }

        List<MemoryItem> results = new ArrayList<>();
        for (String key : keys) {
            Object value = redisTemplate.opsForValue().get(key);
            if (value instanceof MemoryItem) {
                results.add((MemoryItem) value);
            }
        }

        return results.stream()
                .sorted(Comparator.comparing(MemoryItem::getLastUsedAt).reversed())
                .limit(topK != null ? topK : 5)
                .toList();
    }

    public void forget(String id) {
        log.debug("Forgetting memory - id: {}", id);
        redisTemplate.delete(id);
    }

    public void forgetByScope(MemoryScope scope, String scopeId) {
        log.debug("Forgetting memories - scope: {}, scopeId: {}", scope, scopeId);
        
        String pattern = buildKeyScopePattern(scope, scopeId);
        Set<String> keys = redisTemplate.keys(pattern);
        
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.info("Deleted {} memories for scope: {}, scopeId: {}", keys.size(), scope, scopeId);
        }
    }

    public void flushSession(String sessionId, AgentContext context) {
        log.debug("Flushing session - sessionId: {}", sessionId);

        try {
            List<MemoryItem> shortTermMemories = new ArrayList<>();
            
            for (AgentContext.Message message : context.getConversationHistory()) {
                MemoryItem item = MemoryItem.builder()
                        .id(UUID.randomUUID().toString())
                        .type(MemoryType.SHORT)
                        .scope(MemoryScope.SESSION)
                        .text(message.getRole() + ": " + message.getContent())
                        .metadata(message.getMetadata())
                        .ttlSeconds(ttlSeconds)
                        .confidence(1.0)
                        .lastUsedAt(Instant.now())
                        .createdAt(Instant.now())
                        .build();
                
                shortTermMemories.add(item);
            }

            upsertBatch(shortTermMemories);

            if (enableEpisodic && context.getUserId() != null) {
                String summary = summarizeSession(context);
                if (summary != null && !summary.isEmpty()) {
                    MemoryItem episodicItem = MemoryItem.builder()
                            .id(UUID.randomUUID().toString())
                            .type(MemoryType.EPISODIC)
                            .scope(MemoryScope.USER)
                            .text(summary)
                            .metadata(Map.of("sessionId", sessionId, "timestamp", Instant.now().toString()))
                            .ttlSeconds(ttlSeconds * 7)
                            .confidence(0.8)
                            .lastUsedAt(Instant.now())
                            .createdAt(Instant.now())
                            .build();
                    
                    upsert(episodicItem);
                }
            }

            log.info("Session flushed successfully - sessionId: {}", sessionId);
        } catch (Exception e) {
            log.error("Failed to flush session: {}", e.getMessage(), e);
        }
    }

    private List<MemoryItem> getShortTermMemory(String sessionId) {
        String pattern = buildKeyPattern(MemoryType.SHORT, MemoryScope.SESSION, sessionId);
        Set<String> keys = redisTemplate.keys(pattern);

        if (keys == null || keys.isEmpty()) {
            return Collections.emptyList();
        }

        List<MemoryItem> memories = new ArrayList<>();
        for (String key : keys) {
            Object value = redisTemplate.opsForValue().get(key);
            if (value instanceof MemoryItem) {
                memories.add((MemoryItem) value);
            }
        }

        return memories.stream()
                .sorted(Comparator.comparing(MemoryItem::getCreatedAt))
                .limit(shortTermWindow)
                .toList();
    }

    private Map<String, Object> getProfile(String userId) {
        if (userId == null) {
            return Collections.emptyMap();
        }

        String pattern = buildKeyPattern(MemoryType.PROFILE, MemoryScope.USER, userId);
        Set<String> keys = redisTemplate.keys(pattern);

        if (keys == null || keys.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, Object> profile = new HashMap<>();
        for (String key : keys) {
            Object value = redisTemplate.opsForValue().get(key);
            if (value instanceof MemoryItem) {
                MemoryItem item = (MemoryItem) value;
                if (item.getKey() != null) {
                    profile.put(item.getKey(), item.getText());
                }
            }
        }

        return profile;
    }

    private String summarizeSession(AgentContext context) {
        if (context.getConversationHistory().isEmpty()) {
            return null;
        }

        StringBuilder summary = new StringBuilder();
        summary.append("Session summary: ");
        
        for (AgentContext.Message message : context.getConversationHistory()) {
            if ("user".equals(message.getRole())) {
                summary.append(message.getContent()).append(" ");
            }
        }

        return summary.toString().trim();
    }

    private String buildKey(MemoryItem item) {
        return String.format("memory:%s:%s:%s:%s", 
                item.getType(), 
                item.getScope(), 
                item.getScope() == MemoryScope.SESSION ? "session" : "user",
                item.getId());
    }

    private String buildKeyPattern(MemoryType type, MemoryScope scope, String scopeId) {
        return String.format("memory:%s:%s:%s:*", type, scope, scopeId);
    }

    private String buildKeyScopePattern(MemoryScope scope, String scopeId) {
        return String.format("memory:*:%s:%s:*", scope, scopeId);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemoryItem {
        private String id;
        private MemoryType type;
        private MemoryScope scope;
        private String key;
        private String text;
        private List<Double> embedding;
        private Map<String, Object> metadata;
        private Long ttlSeconds;
        private Double confidence;
        private Instant lastUsedAt;
        private Instant createdAt;
    }

    public enum MemoryType {
        SHORT,
        PROFILE,
        EPISODIC
    }

    public enum MemoryScope {
        SESSION,
        USER,
        TENANT
    }
}
