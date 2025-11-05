package com.enterprise.ai.domain.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubAgentConfig {
    
    private String subAgentId;
    
    private String name;
    
    private String description;
    
    private List<String> capabilities;
    
    private Dependencies dependencies;
    
    private LLMConfig llmConfig;
    
    private PromptTemplate promptTemplate;
    
    private Map<String, Object> metadata;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Dependencies {
        private List<String> requiredTools;
        private List<String> mcpServers;
        private List<String> ragPartitions;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LLMConfig {
        
        @Builder.Default
        private String model = "gpt-4o-mini";
        
        @Builder.Default
        private Double temperature = 0.7;
        
        @Builder.Default
        private Integer maxTokens = 1000;
        
        private Integer topP;
        
        private Double frequencyPenalty;
        
        private Double presencePenalty;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PromptTemplate {
        private String system;
        private String user;
        private List<String> variables;
    }
}
