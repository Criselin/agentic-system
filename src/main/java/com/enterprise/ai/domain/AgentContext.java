package com.enterprise.ai.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentContext {
    
    private String traceId;
    
    private String sessionId;
    
    private String userId;
    
    private String agentId;
    
    @Builder.Default
    private List<Message> conversationHistory = new ArrayList<>();
    
    @Builder.Default
    private Map<String, Object> state = new HashMap<>();
    
    @Builder.Default
    private List<ToolCall> toolCalls = new ArrayList<>();
    
    @Builder.Default
    private Integer currentIteration = 0;
    
    private Integer maxIterations;
    
    @Builder.Default
    private Long startTime = System.currentTimeMillis();
    
    private Long timeout;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Message {
        private String role;
        private String content;
        private Long timestamp;
        private Map<String, Object> metadata;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolCall {
        private String toolId;
        private String toolName;
        private Map<String, Object> parameters;
        private Object result;
        private String status;
        private Long executionTime;
        private String error;
    }
    
    public void addMessage(String role, String content) {
        conversationHistory.add(Message.builder()
                .role(role)
                .content(content)
                .timestamp(System.currentTimeMillis())
                .build());
    }
    
    public void addToolCall(ToolCall toolCall) {
        toolCalls.add(toolCall);
    }
    
    public boolean isTimeout() {
        if (timeout == null) {
            return false;
        }
        return (System.currentTimeMillis() - startTime) > timeout;
    }
    
    public boolean isMaxIterationsReached() {
        if (maxIterations == null) {
            return false;
        }
        return currentIteration >= maxIterations;
    }
    
    public void incrementIteration() {
        currentIteration++;
    }
}
