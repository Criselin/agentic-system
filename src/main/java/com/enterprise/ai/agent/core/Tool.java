package com.enterprise.ai.agent.core;

/**
 * Agent 工具接口
 */
public interface Tool {

    /**
     * 获取工具名称
     *
     * @return 工具名称
     */
    String getName();

    /**
     * 获取工具描述
     *
     * @return 工具描述
     */
    String getDescription();

    /**
     * 执行工具
     *
     * @param input 输入参数
     * @return 执行结果
     */
    String execute(String input);

    /**
     * 获取工具的参数 Schema（JSON Schema 格式）
     *
     * @return 参数 Schema
     */
    default String getParametersSchema() {
        return "{}";
    }
}
