package com.enterprise.ai.chatbot.tools;

import com.enterprise.ai.agent.core.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 常见问题解答工具
 */
@Slf4j
@Component
public class FAQTool implements Tool {

    private static final Map<String, String> FAQ_DATABASE = new HashMap<>();

    static {
        FAQ_DATABASE.put("退货政策", """
                退货政策：
                1. 商品自签收之日起7天内可无理由退货
                2. 商品必须保持原包装完整，不影响二次销售
                3. 定制商品、特价商品不支持退货
                4. 退货需要提供订单号和退货原因
                5. 退款将在收到退货后3-5个工作日内处理

                如需退货，请联系客服或在订单页面申请退货。
                """);

        FAQ_DATABASE.put("配送时效", """
                配送时效说明：
                1. 标准配送：下单后2-3个工作日送达
                2. 快速配送：下单后24小时内送达（部分城市）
                3. 次日达：当日下午3点前下单，次日送达
                4. 偏远地区可能需要额外1-2天

                具体配送时间以订单页面显示为准。
                """);

        FAQ_DATABASE.put("支付方式", """
                支持的支付方式：
                1. 微信支付
                2. 支付宝
                3. 银联卡支付
                4. 信用卡分期（支持3/6/12期）
                5. 货到付款（部分地区支持）

                所有支付方式均安全加密，请放心使用。
                """);

        FAQ_DATABASE.put("发票", """
                发票相关：
                1. 支持增值税普通发票和专用发票
                2. 电子发票：下单时选择，订单完成后自动发送到邮箱
                3. 纸质发票：需要在下单时备注，随货发送
                4. 专用发票需要提供企业资质信息

                如需补开发票，请联系客服处理。
                """);

        FAQ_DATABASE.put("售后服务", """
                售后服务：
                1. 所有商品享受国家三包政策
                2. 质量问题免费退换货
                3. 提供一年质保服务（部分商品延保可选）
                4. 7×24小时客服支持
                5. 全国联保，可就近维修

                售后问题请拨打客服热线：400-XXX-XXXX
                """);
    }

    @Override
    public String getName() {
        return "faq";
    }

    @Override
    public String getDescription() {
        return "查询常见问题解答，包括退货政策、配送时效、支付方式、发票、售后服务等。输入问题关键词。";
    }

    @Override
    public String execute(String input) {
        log.info("Executing FAQ query with input: {}", input);

        String query = input.toLowerCase().trim();

        // 查找最相关的FAQ
        for (Map.Entry<String, String> entry : FAQ_DATABASE.entrySet()) {
            if (query.contains(entry.getKey().toLowerCase()) ||
                entry.getKey().toLowerCase().contains(query)) {
                return entry.getValue();
            }
        }

        // 模糊匹配
        if (query.contains("退") || query.contains("换")) {
            return FAQ_DATABASE.get("退货政策");
        } else if (query.contains("送") || query.contains("快递") || query.contains("物流")) {
            return FAQ_DATABASE.get("配送时效");
        } else if (query.contains("付") || query.contains("支付") || query.contains("钱")) {
            return FAQ_DATABASE.get("支付方式");
        } else if (query.contains("发票") || query.contains("票")) {
            return FAQ_DATABASE.get("发票");
        } else if (query.contains("售后") || query.contains("维修") || query.contains("保修")) {
            return FAQ_DATABASE.get("售后服务");
        }

        return """
                未找到相关FAQ。以下是常见问题分类：
                1. 退货政策
                2. 配送时效
                3. 支付方式
                4. 发票相关
                5. 售后服务

                请提供更具体的问题，或直接联系人工客服。
                """;
    }

    @Override
    public String getParametersSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "question": {
                      "type": "string",
                      "description": "问题关键词或完整问题"
                    }
                  },
                  "required": ["question"]
                }
                """;
    }
}
