package com.enterprise.ai.service.orchestrator;

import com.enterprise.ai.domain.AgentContext;
import com.enterprise.ai.domain.RequestEnvelope;
import com.enterprise.ai.domain.ResponseEnvelope;
import com.enterprise.ai.domain.config.AgentConfig;
import com.enterprise.ai.service.llm.LLMGateway;
import com.enterprise.ai.service.mcp.MCPServerRegistry;
import com.enterprise.ai.service.memory.MemoryService;
import com.enterprise.ai.service.rag.RAGService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class Orchestrator {

    private final LLMGateway llmGateway;
    private final MCPServerRegistry mcpRegistry;
    private final MemoryService memoryService;
    private final RAGService ragService;
    private final ObjectMapper objectMapper;

    public Orchestrator(
            LLMGateway llmGateway,
            MCPServerRegistry mcpRegistry,
            MemoryService memoryService,
            RAGService ragService,
            ObjectMapper objectMapper) {
        this.llmGateway = llmGateway;
        this.mcpRegistry = mcpRegistry;
        this.memoryService = memoryService;
        this.ragService = ragService;
        this.objectMapper = objectMapper;
    }

    public ResponseEnvelope execute(RequestEnvelope request, AgentConfig agentConfig) {
        String traceId = UUID.randomUUID().toString();
        log.info("Starting agent execution - traceId: {}, agentId: {}, sessionId: {}", 
                traceId, request.getAgentId(), request.getSessionId());

        AgentContext context = initializeContext(request, agentConfig, traceId);

        try {
            AgentConfig.LoopStrategy.ExecutionMode mode = agentConfig.getLoopStrategy().getMode();
            
            switch (mode) {
                case REACT:
                    return executeReActLoop(context, request, agentConfig);
                case PLAN_EXECUTE:
                    return executePlanAndExecute(context, request, agentConfig);
                case REFLECTION:
                    return executeReflection(context, request, agentConfig);
                default:
                    throw new IllegalArgumentException("Unknown execution mode: " + mode);
            }
        } catch (Exception e) {
            log.error("Agent execution failed - traceId: {}, error: {}", traceId, e.getMessage(), e);
            return buildErrorResponse(traceId, e);
        } finally {
            memoryService.flushSession(request.getSessionId(), context);
        }
    }

    private AgentContext initializeContext(RequestEnvelope request, AgentConfig agentConfig, String traceId) {
        AgentContext context = AgentContext.builder()
                .traceId(traceId)
                .sessionId(request.getSessionId())
                .userId(request.getUserId())
                .agentId(request.getAgentId())
                .maxIterations(agentConfig.getLoopStrategy().getMaxIterations())
                .timeout(agentConfig.getLoopStrategy().getTimeout())
                .startTime(System.currentTimeMillis())
                .build();

        String memoryContext = memoryService.resolveContext(
                request.getSessionId(), 
                request.getUserId(), 
                2000);
        
        if (memoryContext != null && !memoryContext.isEmpty()) {
            context.addMessage("system", "Previous context: " + memoryContext);
        }

        context.addMessage("user", request.getContent());

        return context;
    }

    private ResponseEnvelope executeReActLoop(AgentContext context, RequestEnvelope request, AgentConfig agentConfig) {
        log.info("Executing ReAct loop - traceId: {}", context.getTraceId());

        String finalAnswer = null;
        List<ResponseEnvelope.Citation> citations = new ArrayList<>();

        while (!context.isMaxIterationsReached() && !context.isTimeout()) {
            context.incrementIteration();
            log.debug("ReAct iteration {}/{}", context.getCurrentIteration(), context.getMaxIterations());

            ThinkResult thinkResult = thinkPhase(context, agentConfig);
            
            if (thinkResult.isFinalAnswer()) {
                finalAnswer = thinkResult.getAnswer();
                break;
            }

            ActResult actResult = actPhase(context, thinkResult, agentConfig);
            
            citations.addAll(actResult.getCitations());

            ObserveResult observeResult = observePhase(context, actResult, agentConfig);
            
            if (observeResult.isComplete()) {
                finalAnswer = observeResult.getFinalAnswer();
                break;
            }

            context.addMessage("assistant", observeResult.getObservation());
        }

        if (finalAnswer == null) {
            finalAnswer = synthesizePhase(context, agentConfig);
        }

        return buildSuccessResponse(context, finalAnswer, citations);
    }

    private ThinkResult thinkPhase(AgentContext context, AgentConfig agentConfig) {
        log.debug("Think phase - iteration: {}", context.getCurrentIteration());

        String systemPrompt = buildSystemPrompt(agentConfig);
        String userPrompt = buildThinkPrompt(context);

        ChatResponse response = llmGateway.chat(systemPrompt, userPrompt);
        String reasoning = llmGateway.extractContent(response);

        log.debug("Think result: {}", reasoning);

        boolean isFinalAnswer = reasoning.toLowerCase().contains("final answer:");
        String answer = null;
        List<String> toolsToCall = new ArrayList<>();

        if (isFinalAnswer) {
            answer = extractFinalAnswer(reasoning);
        } else {
            toolsToCall = extractToolCalls(reasoning);
        }

        return ThinkResult.builder()
                .reasoning(reasoning)
                .isFinalAnswer(isFinalAnswer)
                .answer(answer)
                .toolsToCall(toolsToCall)
                .build();
    }

    private ActResult actPhase(AgentContext context, ThinkResult thinkResult, AgentConfig agentConfig) {
        log.debug("Act phase - tools to call: {}", thinkResult.getToolsToCall());

        List<ResponseEnvelope.Citation> citations = new ArrayList<>();
        Map<String, Object> toolResults = new HashMap<>();

        for (String toolCall : thinkResult.getToolsToCall()) {
            try {
                Object result = executeTool(toolCall, context, agentConfig);
                toolResults.put(toolCall, result);

                if (result instanceof RAGService.RAGResult) {
                    RAGService.RAGResult ragResult = (RAGService.RAGResult) result;
                    citations.addAll(convertToCitations(ragResult.getChunks()));
                }
            } catch (Exception e) {
                log.warn("Tool execution failed: {} - {}", toolCall, e.getMessage());
                toolResults.put(toolCall, "Error: " + e.getMessage());
            }
        }

        return ActResult.builder()
                .toolResults(toolResults)
                .citations(citations)
                .build();
    }

    private ObserveResult observePhase(AgentContext context, ActResult actResult, AgentConfig agentConfig) {
        log.debug("Observe phase - evaluating results");

        String systemPrompt = "You are evaluating tool execution results. Determine if the results are sufficient to answer the user's question.";
        String userPrompt = buildObservePrompt(context, actResult);

        ChatResponse response = llmGateway.chat(systemPrompt, userPrompt);
        String observation = llmGateway.extractContent(response);

        boolean isComplete = observation.toLowerCase().contains("complete") || 
                           observation.toLowerCase().contains("sufficient");
        String finalAnswer = isComplete ? extractFinalAnswer(observation) : null;

        return ObserveResult.builder()
                .observation(observation)
                .isComplete(isComplete)
                .finalAnswer(finalAnswer)
                .build();
    }

    private String synthesizePhase(AgentContext context, AgentConfig agentConfig) {
        log.debug("Synthesize phase - generating final response");

        String systemPrompt = "You are synthesizing a final answer based on the conversation history and tool results.";
        String userPrompt = buildSynthesizePrompt(context);

        ChatResponse response = llmGateway.chat(systemPrompt, userPrompt);
        return llmGateway.extractContent(response);
    }

    private Object executeTool(String toolCall, AgentContext context, AgentConfig agentConfig) {
        if (toolCall.startsWith("rag:")) {
            String query = toolCall.substring(4);
            List<String> partitions = agentConfig.getCapabilities().getRagPartitions();
            return ragService.search(query, partitions, 5);
        }

        return "Tool execution not implemented: " + toolCall;
    }

    private ResponseEnvelope executePlanAndExecute(AgentContext context, RequestEnvelope request, AgentConfig agentConfig) {
        log.info("Executing Plan-and-Execute mode - traceId: {}", context.getTraceId());
        return buildSuccessResponse(context, "Plan-and-Execute mode not yet implemented", Collections.emptyList());
    }

    private ResponseEnvelope executeReflection(AgentContext context, RequestEnvelope request, AgentConfig agentConfig) {
        log.info("Executing Reflection mode - traceId: {}", context.getTraceId());
        return buildSuccessResponse(context, "Reflection mode not yet implemented", Collections.emptyList());
    }

    private String buildSystemPrompt(AgentConfig agentConfig) {
        return String.format("""
                You are an AI agent with the following capabilities:
                - Agent ID: %s
                - Description: %s
                
                You follow the ReAct (Reasoning and Acting) pattern:
                1. Think: Analyze the situation and decide what to do
                2. Act: Execute tools or retrieve information
                3. Observe: Evaluate the results
                
                Available tools: %s
                
                When you have enough information, provide a final answer starting with "Final Answer:"
                """,
                agentConfig.getAgentId(),
                agentConfig.getDescription(),
                agentConfig.getCapabilities().getMcpServers());
    }

    private String buildThinkPrompt(AgentContext context) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Current conversation:\n");
        
        for (AgentContext.Message msg : context.getConversationHistory()) {
            prompt.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        
        prompt.append("\nWhat should I do next? Think step by step.");
        return prompt.toString();
    }

    private String buildObservePrompt(AgentContext context, ActResult actResult) {
        return String.format("""
                Tool execution results:
                %s
                
                Are these results sufficient to answer the user's question?
                If yes, provide the final answer starting with "Final Answer:"
                If no, explain what additional information is needed.
                """,
                actResult.getToolResults());
    }

    private String buildSynthesizePrompt(AgentContext context) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Based on the following conversation and tool results, provide a comprehensive final answer:\n\n");
        
        for (AgentContext.Message msg : context.getConversationHistory()) {
            prompt.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        
        return prompt.toString();
    }

    private String extractFinalAnswer(String text) {
        int index = text.toLowerCase().indexOf("final answer:");
        if (index >= 0) {
            return text.substring(index + 13).trim();
        }
        return text;
    }

    private List<String> extractToolCalls(String reasoning) {
        List<String> tools = new ArrayList<>();
        if (reasoning.toLowerCase().contains("search") || reasoning.toLowerCase().contains("knowledge")) {
            tools.add("rag:search");
        }
        return tools;
    }

    private List<ResponseEnvelope.Citation> convertToCitations(List<RAGService.DocumentChunk> chunks) {
        return chunks.stream()
                .map(chunk -> ResponseEnvelope.Citation.builder()
                        .source(chunk.getSource())
                        .snippet(chunk.getContent())
                        .score(chunk.getScore())
                        .build())
                .toList();
    }

    private ResponseEnvelope buildSuccessResponse(AgentContext context, String content, List<ResponseEnvelope.Citation> citations) {
        return ResponseEnvelope.builder()
                .requestId(UUID.randomUUID().toString())
                .content(content)
                .citations(citations)
                .traceId(context.getTraceId())
                .build();
    }

    private ResponseEnvelope buildErrorResponse(String traceId, Exception e) {
        return ResponseEnvelope.builder()
                .requestId(UUID.randomUUID().toString())
                .content("Error: " + e.getMessage())
                .traceId(traceId)
                .build();
    }

    @lombok.Data
    @lombok.Builder
    private static class ThinkResult {
        private String reasoning;
        private boolean isFinalAnswer;
        private String answer;
        private List<String> toolsToCall;
    }

    @lombok.Data
    @lombok.Builder
    private static class ActResult {
        private Map<String, Object> toolResults;
        private List<ResponseEnvelope.Citation> citations;
    }

    @lombok.Data
    @lombok.Builder
    private static class ObserveResult {
        private String observation;
        private boolean isComplete;
        private String finalAnswer;
    }
}
