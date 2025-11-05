package com.enterprise.ai.service.llm;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class LLMGateway {

    private final ChatModel chatModel;
    private final String defaultModel;
    private final String fallbackModel;
    private final Integer maxRetries;
    private final Boolean cacheEnabled;

    public LLMGateway(
            ChatModel chatModel,
            @Value("${agentic.llm.default-model:gpt-4o}") String defaultModel,
            @Value("${agentic.llm.fallback-model:gpt-4o-mini}") String fallbackModel,
            @Value("${agentic.llm.max-retries:3}") Integer maxRetries,
            @Value("${agentic.llm.cache-enabled:true}") Boolean cacheEnabled) {
        this.chatModel = chatModel;
        this.defaultModel = defaultModel;
        this.fallbackModel = fallbackModel;
        this.maxRetries = maxRetries;
        this.cacheEnabled = cacheEnabled;
    }

    public ChatResponse chat(String systemPrompt, String userPrompt) {
        return chat(systemPrompt, userPrompt, null);
    }

    public ChatResponse chat(String systemPrompt, String userPrompt, Map<String, Object> options) {
        List<Message> messages = new ArrayList<>();
        
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            messages.add(new SystemMessage(systemPrompt));
        }
        
        messages.add(new UserMessage(userPrompt));
        
        return chatWithMessages(messages, options);
    }

    public ChatResponse chatWithMessages(List<Message> messages, Map<String, Object> options) {
        Prompt prompt = new Prompt(messages);
        
        int retries = 0;
        Exception lastException = null;
        
        while (retries < maxRetries) {
            try {
                log.debug("Calling LLM with {} messages (attempt {}/{})", 
                         messages.size(), retries + 1, maxRetries);
                
                ChatResponse response = chatModel.call(prompt);
                
                log.debug("LLM response received: {} tokens", 
                         response.getMetadata().getUsage().getTotalTokens());
                
                return response;
                
            } catch (Exception e) {
                lastException = e;
                retries++;
                log.warn("LLM call failed (attempt {}/{}): {}", 
                        retries, maxRetries, e.getMessage());
                
                if (retries < maxRetries) {
                    try {
                        Thread.sleep(1000L * retries);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupted during retry backoff", ie);
                    }
                }
            }
        }
        
        throw new RuntimeException("LLM call failed after " + maxRetries + " retries", lastException);
    }

    public Flux<ChatResponse> streamChat(String systemPrompt, String userPrompt) {
        List<Message> messages = new ArrayList<>();
        
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            messages.add(new SystemMessage(systemPrompt));
        }
        
        messages.add(new UserMessage(userPrompt));
        
        Prompt prompt = new Prompt(messages);
        
        return chatModel.stream(prompt);
    }

    @Cacheable(value = "llm-cache", condition = "#cacheEnabled")
    public ChatResponse chatWithCache(String systemPrompt, String userPrompt) {
        return chat(systemPrompt, userPrompt);
    }

    public String extractContent(ChatResponse response) {
        if (response == null || response.getResults().isEmpty()) {
            return "";
        }
        return response.getResult().getOutput().getContent();
    }
}
