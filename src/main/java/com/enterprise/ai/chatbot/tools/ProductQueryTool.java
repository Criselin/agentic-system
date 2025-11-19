package com.enterprise.ai.chatbot.tools;

import com.enterprise.ai.agent.core.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 产品查询工具
 */
@Slf4j
@Component
public class ProductQueryTool implements Tool {

    @Override
    public String getName() {
        return "product_query";
    }

    @Override
    public String getDescription() {
        return "查询产品信息，包括价格、库存、规格等。输入产品名称或产品ID。";
    }

    @Override
    public String execute(String input) {
        log.info("Executing product query with input: {}", input);

        String query = input.toLowerCase().trim();

        // 模拟产品数据库查询
        if (query.contains("iphone") || query.contains("苹果手机")) {
            return """
                    产品名称: iPhone 15 Pro
                    价格: ¥7999
                    库存: 有货
                    规格:
                      - 颜色: 深空黑、银色、金色、深紫色
                      - 容量: 128GB / 256GB / 512GB / 1TB
                      - 屏幕: 6.1英寸 OLED 超视网膜 XDR 显示屏
                    特色功能:
                      - A17 Pro 芯片
                      - 4800万像素主摄
                      - 钛金属设计
                    """;
        } else if (query.contains("macbook") || query.contains("笔记本")) {
            return """
                    产品名称: MacBook Pro 14英寸
                    价格: ¥14999
                    库存: 有货
                    规格:
                      - 处理器: Apple M3 芯片
                      - 内存: 16GB / 32GB
                      - 存储: 512GB / 1TB SSD
                      - 屏幕: 14.2英寸 Liquid 视网膜 XDR 显示屏
                    特色功能:
                      - 最长 17 小时电池续航
                      - ProMotion 自适应刷新率技术
                      - 三个雷雳 4 端口
                    """;
        } else if (query.contains("airpods") || query.contains("耳机")) {
            return """
                    产品名称: AirPods Pro (第二代)
                    价格: ¥1899
                    库存: 有货
                    特色功能:
                      - 主动降噪
                      - 通透模式
                      - 自适应音频
                      - 个性化空间音频
                      - MagSafe 充电盒
                      - 最长可播放 6 小时(单次充电)
                    """;
        } else {
            return "抱歉，没有找到相关产品信息。请提供更具体的产品名称或产品编号。";
        }
    }

    @Override
    public String getParametersSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "product_name": {
                      "type": "string",
                      "description": "产品名称或产品ID"
                    }
                  },
                  "required": ["product_name"]
                }
                """;
    }
}
