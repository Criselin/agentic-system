package com.enterprise.ai.agent.pattern.react;

import com.enterprise.ai.agent.core.Agent;
import com.enterprise.ai.agent.core.Tool;
import com.enterprise.ai.agent.core.model.AgentRequest;
import com.enterprise.ai.agent.core.model.AgentResponse;
import com.enterprise.ai.agent.core.model.AgentStep;
import com.enterprise.ai.service.llm.LLMGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ReAct (Reasoning + Acting) Agent 实现
 *
 * ReAct 模式结合了推理和行动，通过以下循环过程工作：
 * 1. Thought - 思考接下来要做什么
 * 2. Action - 决定使用哪个工具
 * 3. Observation - 观察工具执行的结果
 * 4. 重复上述过程直到得出最终答案
 */
@Slf4j
public class ReActAgent implements Agent {

    private final String name;
    private final String description;
    private final LLMGateway llmGateway;
    private final List<Tool> tools;
    private final String systemPrompt;

    private static final String REACT_PROMPT_TEMPLATE = """
            你是一个智能助手，可以使用以下工具来帮助用户解决问题：

            %s

            请使用以下格式来回答：

            Thought: 你应该思考要做什么
            Action: 要执行的动作，必须是以下之一：[%s]
            Action Input: 动作的输入参数
            Observation: 动作执行的结果
            ... (这个 Thought/Action/Action Input/Observation 过程可以重复多次)
            Thought: 我现在知道最终答案了
            Final Answer: 对原始问题的最终答案

            重要提示：
            - 每次只能执行一个 Action
            - 必须等待 Observation 后再继续
            - 如果你知道答案，直接给出 Final Answer
            - Action 必须是可用工具之一

            开始！

            Question: %s
            Thought:""";

    private static final Pattern THOUGHT_PATTERN = Pattern.compile("Thought:\\s*(.+?)(?=\\n(?:Action|Final Answer)|$)", Pattern.DOTALL);
    private static final Pattern ACTION_PATTERN = Pattern.compile("Action:\\s*(.+?)(?=\\n|$)");
    private static final Pattern ACTION_INPUT_PATTERN = Pattern.compile("Action Input:\\s*(.+?)(?=\\n(?:Observation|Thought|Action|Final Answer)|$)", Pattern.DOTALL);
    private static final Pattern FINAL_ANSWER_PATTERN = Pattern.compile("Final Answer:\\s*(.+?)$", Pattern.DOTALL);

    public ReActAgent(String name, String description, LLMGateway llmGateway, List<Tool> tools) {
        this.name = name;
        this.description = description;
        this.llmGateway = llmGateway;
        this.tools = tools;
        this.systemPrompt = buildSystemPrompt();
    }

    @Override
    public AgentResponse execute(AgentRequest request) {
        long startTime = System.currentTimeMillis();
        List<AgentStep> steps = new ArrayList<>();
        StringBuilder agentScratchpad = new StringBuilder();

        try {
            String question = request.getInput();
            int iteration = 0;
            int maxIterations = request.getMaxIterations();

            while (iteration < maxIterations) {
                iteration++;
                log.debug("ReAct iteration {}/{}", iteration, maxIterations);

                // 构建当前的提示词
                String currentPrompt = String.format(REACT_PROMPT_TEMPLATE,
                        getToolsDescription(),
                        getToolNames(),
                        question) + agentScratchpad.toString();

                // 调用 LLM
                ChatResponse response = llmGateway.chat("", currentPrompt);
                String llmOutput = llmGateway.extractContent(response);
                log.debug("LLM output: {}", llmOutput);

                // 解析输出
                agentScratchpad.append(llmOutput).append("\n");

                // 检查是否有最终答案
                Matcher finalAnswerMatcher = FINAL_ANSWER_PATTERN.matcher(llmOutput);
                if (finalAnswerMatcher.find()) {
                    String finalAnswer = finalAnswerMatcher.group(1).trim();

                    AgentStep finalStep = AgentStep.builder()
                            .stepNumber(iteration)
                            .thought("我现在知道最终答案了")
                            .action("Final Answer")
                            .observation(finalAnswer)
                            .type(AgentStep.StepType.FINAL)
                            .build();
                    steps.add(finalStep);

                    return AgentResponse.builder()
                            .output(finalAnswer)
                            .success(true)
                            .steps(steps)
                            .executionTime(System.currentTimeMillis() - startTime)
                            .build();
                }

                // 解析 Thought
                Matcher thoughtMatcher = THOUGHT_PATTERN.matcher(llmOutput);
                String thought = thoughtMatcher.find() ? thoughtMatcher.group(1).trim() : "";

                // 解析 Action
                Matcher actionMatcher = ACTION_PATTERN.matcher(llmOutput);
                if (!actionMatcher.find()) {
                    log.warn("No action found in LLM output");
                    continue;
                }
                String action = actionMatcher.group(1).trim();

                // 解析 Action Input
                Matcher actionInputMatcher = ACTION_INPUT_PATTERN.matcher(llmOutput);
                String actionInput = actionInputMatcher.find() ? actionInputMatcher.group(1).trim() : "";

                // 执行 Action
                String observation;
                try {
                    observation = executeAction(action, actionInput);
                } catch (Exception e) {
                    observation = "Error executing action: " + e.getMessage();
                    log.error("Error executing action {}: {}", action, e.getMessage());
                }

                // 记录步骤
                AgentStep step = AgentStep.builder()
                        .stepNumber(iteration)
                        .thought(thought)
                        .action(action)
                        .actionInput(actionInput)
                        .observation(observation)
                        .type(AgentStep.StepType.ACTION)
                        .build();
                steps.add(step);

                // 添加观察结果到 scratchpad
                agentScratchpad.append("Observation: ").append(observation).append("\n");
                agentScratchpad.append("Thought: ");
            }

            // 达到最大迭代次数
            return AgentResponse.builder()
                    .output("抱歉，我无法在限定的步骤内找到答案。请尝试重新描述您的问题。")
                    .success(false)
                    .error("Reached maximum iterations")
                    .steps(steps)
                    .executionTime(System.currentTimeMillis() - startTime)
                    .build();

        } catch (Exception e) {
            log.error("ReAct agent execution failed: {}", e.getMessage(), e);
            return AgentResponse.builder()
                    .output("抱歉，处理您的请求时出现了错误。")
                    .success(false)
                    .error(e.getMessage())
                    .steps(steps)
                    .executionTime(System.currentTimeMillis() - startTime)
                    .build();
        }
    }

    private String executeAction(String actionName, String actionInput) {
        Tool tool = tools.stream()
                .filter(t -> t.getName().equalsIgnoreCase(actionName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown action: " + actionName));

        return tool.execute(actionInput);
    }

    private String getToolsDescription() {
        return tools.stream()
                .map(tool -> String.format("- %s: %s", tool.getName(), tool.getDescription()))
                .collect(Collectors.joining("\n"));
    }

    private String getToolNames() {
        return tools.stream()
                .map(Tool::getName)
                .collect(Collectors.joining(", "));
    }

    private String buildSystemPrompt() {
        return "你是一个有用的 AI 助手，使用 ReAct 模式来推理和执行任务。";
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return description;
    }
}
