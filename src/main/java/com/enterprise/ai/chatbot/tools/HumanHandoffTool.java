package com.enterprise.ai.chatbot.tools;

import com.enterprise.ai.agent.core.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 人工客服转接工具
 */
@Slf4j
@Component
public class HumanHandoffTool implements Tool {

    @Override
    public String getName() {
        return "human_handoff";
    }

    @Override
    public String getDescription() {
        return "将用户转接到人工客服。当问题复杂或用户明确要求人工服务时使用。输入转接原因。";
    }

    @Override
    public String execute(String input) {
        log.info("Executing human handoff with reason: {}", input);

        // 实际应该触发工单系统或客服系统的转接流程
        String reason = input.trim();

        return String.format("""
                正在为您转接人工客服...

                转接原因: %s
                当前排队人数: 3人
                预计等待时间: 2-3分钟

                您也可以：
                1. 拨打客服热线：400-XXX-XXXX (7×24小时)
                2. 在线留言：我们会在2小时内回复
                3. 发送邮件至：service@example.com

                请稍候，客服人员会尽快为您服务。
                """, reason.isEmpty() ? "用户请求人工服务" : reason);
    }

    @Override
    public String getParametersSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "reason": {
                      "type": "string",
                      "description": "转接原因"
                    }
                  },
                  "required": ["reason"]
                }
                """;
    }
}
