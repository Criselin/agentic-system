package com.enterprise.ai.agent.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 响应模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentResponse {

    /**
     * 最终输出内容
     */
    private String output;

    /**
     * 是否成功
     */
    @Builder.Default
    private boolean success = true;

    /**
     * 错误信息（如果有）
     */
    private String error;

    /**
     * Agent 执行的步骤记录
     */
    @Builder.Default
    private List<AgentStep> steps = new ArrayList<>();

    /**
     * 额外的元数据
     */
    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();

    /**
     * 使用的 token 数量
     */
    private Integer totalTokens;

    /**
     * 执行时间（毫秒）
     */
    private Long executionTime;

    /**
     * 响应时间戳
     */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
