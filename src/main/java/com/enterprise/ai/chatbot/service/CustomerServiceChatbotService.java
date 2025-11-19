package com.enterprise.ai.chatbot.service;

import com.enterprise.ai.agent.core.Agent;
import com.enterprise.ai.agent.core.Tool;
import com.enterprise.ai.agent.core.model.AgentRequest;
import com.enterprise.ai.agent.core.model.AgentResponse;
import com.enterprise.ai.agent.pattern.react.ReActAgent;
import com.enterprise.ai.chatbot.tools.FAQTool;
import com.enterprise.ai.chatbot.tools.HumanHandoffTool;
import com.enterprise.ai.chatbot.tools.OrderQueryTool;
import com.enterprise.ai.chatbot.tools.ProductQueryTool;
import com.enterprise.ai.service.llm.LLMGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 客服机器人服务
 */
@Slf4j
@Service
public class CustomerServiceChatbotService {

    private final LLMGateway llmGateway;
    private final OrderQueryTool orderQueryTool;
    private final ProductQueryTool productQueryTool;
    private final FAQTool faqTool;
    private final HumanHandoffTool humanHandoffTool;
    private final Agent reactAgent;

    public CustomerServiceChatbotService(
            LLMGateway llmGateway,
            OrderQueryTool orderQueryTool,
            ProductQueryTool productQueryTool,
            FAQTool faqTool,
            HumanHandoffTool humanHandoffTool) {
        this.llmGateway = llmGateway;
        this.orderQueryTool = orderQueryTool;
        this.productQueryTool = productQueryTool;
        this.faqTool = faqTool;
        this.humanHandoffTool = humanHandoffTool;

        // 初始化 ReAct Agent
        List<Tool> tools = Arrays.asList(
                orderQueryTool,
                productQueryTool,
                faqTool,
                humanHandoffTool
        );

        this.reactAgent = new ReActAgent(
                "customer_service_bot",
                "智能客服机器人，使用 ReAct 模式提供客户服务",
                llmGateway,
                tools
        );

        log.info("CustomerServiceChatbotService initialized with {} tools", tools.size());
    }

    /**
     * 处理用户消息
     *
     * @param input 用户输入
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @return Agent响应
     */
    public AgentResponse chat(String input, String sessionId, String userId) {
        log.info("Processing chat request - sessionId: {}, userId: {}, input: {}",
                 sessionId, userId, input);

        AgentRequest request = AgentRequest.builder()
                .input(input)
                .sessionId(sessionId)
                .userId(userId)
                .maxIterations(5)
                .timeout(30000)
                .build();

        try {
            AgentResponse response = reactAgent.execute(request);
            log.info("Chat request completed - sessionId: {}, success: {}, executionTime: {}ms",
                     sessionId, response.isSuccess(), response.getExecutionTime());
            return response;
        } catch (Exception e) {
            log.error("Error processing chat request: {}", e.getMessage(), e);
            return AgentResponse.builder()
                    .output("抱歉，服务暂时不可用。请稍后再试或联系人工客服。")
                    .success(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    /**
     * 获取 Agent 信息
     *
     * @return Agent信息
     */
    public String getAgentInfo() {
        return String.format("Agent: %s - %s", reactAgent.getName(), reactAgent.getDescription());
    }

    /**
     * 检查 Agent 状态
     *
     * @return true如果可用
     */
    public boolean isAvailable() {
        return reactAgent.isAvailable();
    }
}
