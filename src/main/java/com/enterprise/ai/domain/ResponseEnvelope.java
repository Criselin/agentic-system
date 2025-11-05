package com.enterprise.ai.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseEnvelope {
    
    private String requestId;
    
    @Builder.Default
    private Instant timestamp = Instant.now();
    
    private String content;
    
    private String format;
    
    private StructuredOutput structured;
    
    private List<Action> actions;
    
    private List<Citation> citations;
    
    private String traceId;
    
    private Map<String, Object> metadata;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StructuredOutput {
        private String intent;
        private Map<String, Object> entities;
        private Double confidence;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Action {
        private String type;
        private String name;
        private Map<String, Object> parameters;
        private String status;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Citation {
        private String source;
        private String title;
        private String snippet;
        private Double score;
        private String url;
    }
}
