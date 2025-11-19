package com.enterprise.ai.chatbot.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 聊天请求模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    /**
     * 用户消息
     */
    @NotBlank(message = "Message cannot be empty")
    private String message;

    /**
     * 会话ID（可选，如果不提供会自动生成）
     */
    private String sessionId;

    /**
     * 用户ID（可选）
     */
    private String userId;
}
