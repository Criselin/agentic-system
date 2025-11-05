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
public class MCPServerConfig {
    
    private String serverId;
    
    private String name;
    
    private String description;
    
    private String endpoint;
    
    private HealthCheck healthCheck;
    
    private List<ToolDefinition> tools;
    
    private Map<String, String> headers;
    
    @Builder.Default
    private Long timeout = 5000L;
    
    private Map<String, Object> metadata;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HealthCheck {
        private String endpoint;
        
        @Builder.Default
        private Long interval = 30000L;
        
        @Builder.Default
        private Long timeout = 5000L;
        
        private String expectedStatus;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolDefinition {
        private String toolId;
        private String name;
        private String description;
        private Map<String, ParameterSchema> parameters;
        private List<String> required;
        private Map<String, Object> metadata;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParameterSchema {
        private String type;
        private String description;
        private Object defaultValue;
        private List<String> enumValues;
        private Map<String, Object> properties;
    }
}
