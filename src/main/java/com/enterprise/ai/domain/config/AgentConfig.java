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
public class AgentConfig {
    
    private String agentId;
    
    private String name;
    
    private String description;
    
    private Capabilities capabilities;
    
    private LoopStrategy loopStrategy;
    
    private Map<String, Object> metadata;
    
    private String version;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Capabilities {
        private List<String> subAgents;
        private List<String> ragPartitions;
        private String memoryScope;
        private List<String> mcpServers;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoopStrategy {
        
        @Builder.Default
        private ExecutionMode mode = ExecutionMode.REACT;
        
        @Builder.Default
        private Integer maxIterations = 5;
        
        @Builder.Default
        private Long timeout = 30000L;
        
        private String observeModel;
        
        private String synthesizeModel;
        
        private String planModel;
        
        private String generateModel;
        
        private String critiqueModel;
        
        private Integer maxReflections;
        
        private String critiquePrompt;
        
        public enum ExecutionMode {
            REACT,
            PLAN_EXECUTE,
            REFLECTION
        }
    }
}
