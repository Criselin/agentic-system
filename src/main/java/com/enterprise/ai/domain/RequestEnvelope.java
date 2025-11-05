package com.enterprise.ai.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestEnvelope {
    
    private String agentId;
    
    private String sessionId;
    
    private String userId;
    
    private String content;
    
    private Map<String, Object> data;
    
    private String locale;
    
    private Map<String, Object> metadata;
    
    @Builder.Default
    private Boolean stream = false;
    
    @Builder.Default
    private Long timeout = 30000L;
}
