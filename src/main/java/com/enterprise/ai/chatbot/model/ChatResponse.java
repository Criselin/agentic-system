package com.enterprise.ai.chatbot.model;

import com.enterprise.ai.agent.core.model.AgentStep;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 聊天响应模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 机器人回复消息
     */
    private String message;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误信息（如果有）
     */
    private String error;

    /**
     * Agent 执行步骤（调试用）
     */
    private List<AgentStep> steps;

    /**
     * 执行时间（毫秒）
     */
    private Long executionTime;

    /**
     * 响应时间戳
     */
    private LocalDateTime timestamp;
}
