package com.enterprise.ai.chatbot.controller;

import com.enterprise.ai.agent.core.model.AgentResponse;
import com.enterprise.ai.chatbot.model.ChatRequest;
import com.enterprise.ai.chatbot.model.ChatResponse;
import com.enterprise.ai.chatbot.service.CustomerServiceChatbotService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.UUID;

/**
 * 客服机器人 REST API 控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/chatbot")
@CrossOrigin(origins = "*")
public class ChatbotController {

    private final CustomerServiceChatbotService chatbotService;

    public ChatbotController(CustomerServiceChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    /**
     * 聊天接口 - 整体回复（非流式）
     *
     * @param request 聊天请求
     * @return 聊天响应
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        log.info("Received chat request - sessionId: {}, message: {}",
                 request.getSessionId(), request.getMessage());

        try {
            // 生成会话ID（如果没有提供）
            String sessionId = request.getSessionId();
            if (sessionId == null || sessionId.isEmpty()) {
                sessionId = UUID.randomUUID().toString();
            }

            // 调用客服机器人服务
            AgentResponse agentResponse = chatbotService.chat(
                    request.getMessage(),
                    sessionId,
                    request.getUserId()
            );

            // 构建响应
            ChatResponse response = ChatResponse.builder()
                    .sessionId(sessionId)
                    .message(agentResponse.getOutput())
                    .success(agentResponse.isSuccess())
                    .steps(agentResponse.getSteps())
                    .executionTime(agentResponse.getExecutionTime())
                    .timestamp(agentResponse.getTimestamp())
                    .build();

            if (!agentResponse.isSuccess()) {
                response.setError(agentResponse.getError());
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error processing chat request: {}", e.getMessage(), e);

            ChatResponse errorResponse = ChatResponse.builder()
                    .sessionId(request.getSessionId())
                    .message("抱歉，服务暂时不可用。请稍后再试。")
                    .success(false)
                    .error(e.getMessage())
                    .build();

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse);
        }
    }

    /**
     * 健康检查
     *
     * @return 健康状态
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        boolean available = chatbotService.isAvailable();
        if (available) {
            return ResponseEntity.ok("Chatbot is available");
        } else {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Chatbot is not available");
        }
    }

    /**
     * 获取机器人信息
     *
     * @return 机器人信息
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        String info = chatbotService.getAgentInfo();
        return ResponseEntity.ok(info);
    }
}
