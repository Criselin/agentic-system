package com.enterprise.ai.agent.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Agent 执行步骤
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentStep {

    /**
     * 步骤序号
     */
    private int stepNumber;

    /**
     * 思考过程（Thought）
     */
    private String thought;

    /**
     * 执行的动作（Action）
     */
    private String action;

    /**
     * 动作的输入参数
     */
    private String actionInput;

    /**
     * 观察结果（Observation）
     */
    private String observation;

    /**
     * 步骤类型：THOUGHT, ACTION, OBSERVATION, FINAL
     */
    private StepType type;

    /**
     * 时间戳
     */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    public enum StepType {
        THOUGHT,    // 思考
        ACTION,     // 动作
        OBSERVATION,// 观察
        FINAL       // 最终答案
    }
}
