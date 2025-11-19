package com.enterprise.ai.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * LLM 配置类
 * 支持 OpenAI 和 Azure OpenAI
 */
@Slf4j
@Configuration
public class LLMConfig {

    @Value("${spring.ai.openai.api-key:}")
    private String openaiApiKey;

    @Value("${spring.ai.openai.base-url:https://api.openai.com}")
    private String openaiBaseUrl;

    @Value("${spring.ai.openai.chat.options.model:gpt-4o}")
    private String openaiModel;

    @Value("${spring.ai.openai.chat.options.temperature:0.7}")
    private Double temperature;

    @Value("${spring.ai.openai.chat.options.max-tokens:2000}")
    private Integer maxTokens;

    @Value("${spring.ai.azure.openai.api-key:}")
    private String azureApiKey;

    @Value("${spring.ai.azure.openai.endpoint:}")
    private String azureEndpoint;

    @Value("${spring.ai.azure.openai.deployment-name:}")
    private String azureDeploymentName;

    @Value("${spring.ai.llm.provider:openai}")
    private String llmProvider;

    /**
     * OpenAI ChatModel Bean
     * 当 llmProvider=openai 时使用
     */
    @Bean
    @Primary
    @ConditionalOnProperty(name = "spring.ai.llm.provider", havingValue = "openai", matchIfMissing = true)
    public ChatModel openAiChatModel() {
        log.info("Initializing OpenAI ChatModel with base-url: {}, model: {}", openaiBaseUrl, openaiModel);

        if (openaiApiKey == null || openaiApiKey.isEmpty()) {
            log.warn("OpenAI API key is not configured. Please set spring.ai.openai.api-key");
        }

        OpenAiApi openAiApi = new OpenAiApi(openaiBaseUrl, openaiApiKey);

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .withModel(openaiModel)
                .withTemperature(temperature)
                .withMaxTokens(maxTokens)
                .build();

        return new OpenAiChatModel(openAiApi, options);
    }

    /**
     * Azure OpenAI ChatModel Bean
     * 当 llmProvider=azure 时使用
     */
    @Bean
    @ConditionalOnProperty(name = "spring.ai.llm.provider", havingValue = "azure")
    public ChatModel azureOpenAiChatModel() {
        log.info("Initializing Azure OpenAI ChatModel with endpoint: {}, deployment: {}",
                 azureEndpoint, azureDeploymentName);

        if (azureApiKey == null || azureApiKey.isEmpty()) {
            log.warn("Azure OpenAI API key is not configured. Please set spring.ai.azure.openai.api-key");
        }

        if (azureEndpoint == null || azureEndpoint.isEmpty()) {
            log.warn("Azure OpenAI endpoint is not configured. Please set spring.ai.azure.openai.endpoint");
        }

        // Azure OpenAI API endpoint format
        String azureOpenAiUrl = String.format("%s/openai/deployments/%s",
                azureEndpoint, azureDeploymentName);

        OpenAiApi openAiApi = new OpenAiApi(azureOpenAiUrl, azureApiKey);

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .withModel(azureDeploymentName)
                .withTemperature(temperature)
                .withMaxTokens(maxTokens)
                .build();

        return new OpenAiChatModel(openAiApi, options);
    }
}
