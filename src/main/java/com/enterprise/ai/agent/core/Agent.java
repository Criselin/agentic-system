package com.enterprise.ai.agent.core;

import com.enterprise.ai.agent.core.model.AgentRequest;
import com.enterprise.ai.agent.core.model.AgentResponse;

/**
 * Agent 核心接口
 * 定义所有 Agent 实现必须遵循的基本契约
 */
public interface Agent {

    /**
     * 执行 Agent 任务
     *
     * @param request Agent 请求
     * @return Agent 响应
     */
    AgentResponse execute(AgentRequest request);

    /**
     * 获取 Agent 名称
     *
     * @return Agent 名称
     */
    String getName();

    /**
     * 获取 Agent 描述
     *
     * @return Agent 描述
     */
    String getDescription();

    /**
     * 检查 Agent 是否可用
     *
     * @return true 如果可用，否则 false
     */
    default boolean isAvailable() {
        return true;
    }
}
