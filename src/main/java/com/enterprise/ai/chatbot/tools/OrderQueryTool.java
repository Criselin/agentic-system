package com.enterprise.ai.chatbot.tools;

import com.enterprise.ai.agent.core.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 订单查询工具
 */
@Slf4j
@Component
public class OrderQueryTool implements Tool {

    @Override
    public String getName() {
        return "order_query";
    }

    @Override
    public String getDescription() {
        return "查询订单状态和详情。输入订单号，返回订单的状态、物流信息等。";
    }

    @Override
    public String execute(String input) {
        log.info("Executing order query with input: {}", input);

        // 模拟订单查询
        // 实际应该调用订单系统 API
        String orderId = input.trim();

        // 模拟数据
        if (orderId.isEmpty()) {
            return "请提供订单号";
        }

        // 模拟不同的订单状态
        if (orderId.startsWith("ORD001")) {
            return String.format("""
                    订单号: %s
                    状态: 配送中
                    预计送达: 2024-01-20 18:00
                    物流公司: 顺丰速运
                    快递单号: SF1234567890
                    当前位置: 您的城市配送中心
                    """, orderId);
        } else if (orderId.startsWith("ORD002")) {
            return String.format("""
                    订单号: %s
                    状态: 已签收
                    签收时间: 2024-01-15 14:30
                    签收人: 本人签收
                    """, orderId);
        } else if (orderId.startsWith("ORD003")) {
            return String.format("""
                    订单号: %s
                    状态: 待发货
                    下单时间: 2024-01-18 10:20
                    预计发货: 24小时内
                    """, orderId);
        } else {
            return String.format("未找到订单号 %s 的相关信息，请检查订单号是否正确。", orderId);
        }
    }

    @Override
    public String getParametersSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "order_id": {
                      "type": "string",
                      "description": "订单号"
                    }
                  },
                  "required": ["order_id"]
                }
                """;
    }
}
