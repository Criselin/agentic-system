package com.enterprise.ai.agent.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Agent 请求模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentRequest {

    /**
     * 用户输入内容
     */
    private String input;

    /**
     * 会话 ID
     */
    private String sessionId;

    /**
     * 用户 ID
     */
    private String userId;

    /**
     * 额外的上下文信息
     */
    @Builder.Default
    private Map<String, Object> context = new HashMap<>();

    /**
     * 配置参数
     */
    @Builder.Default
    private Map<String, Object> config = new HashMap<>();

    /**
     * 最大迭代次数
     */
    @Builder.Default
    private int maxIterations = 5;

    /**
     * 超时时间（毫秒）
     */
    @Builder.Default
    private long timeout = 30000;
}
