package com.enterprise.ai.controller;

import com.enterprise.ai.domain.RequestEnvelope;
import com.enterprise.ai.domain.ResponseEnvelope;
import com.enterprise.ai.domain.config.AgentConfig;
import com.enterprise.ai.service.config.ConfigurationManager;
import com.enterprise.ai.service.orchestrator.Orchestrator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/v1/agents")
@CrossOrigin(origins = "*")
public class AgentController {

    private final Orchestrator orchestrator;
    private final ConfigurationManager configurationManager;

    public AgentController(Orchestrator orchestrator, ConfigurationManager configurationManager) {
        this.orchestrator = orchestrator;
        this.configurationManager = configurationManager;
    }

    @PostMapping("/chat")
    public ResponseEntity<ResponseEnvelope> chat(@RequestBody RequestEnvelope request) {
        log.info("Received chat request - agentId: {}, sessionId: {}", 
                request.getAgentId(), request.getSessionId());

        try {
            validateRequest(request);

            Optional<AgentConfig> agentConfig = configurationManager.getAgentConfig(request.getAgentId());
            if (agentConfig.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(buildErrorResponse("Agent not found: " + request.getAgentId()));
            }

            if (request.getSessionId() == null || request.getSessionId().isEmpty()) {
                request.setSessionId(UUID.randomUUID().toString());
            }

            ResponseEnvelope response = orchestrator.execute(request, agentConfig.get());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("Invalid request: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(buildErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Chat request failed: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(buildErrorResponse("Internal server error: " + e.getMessage()));
        }
    }

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chatStream(
            @RequestParam String agentId,
            @RequestParam(required = false) String sessionId,
            @RequestParam String content) {
        
        log.info("Received streaming chat request - agentId: {}, sessionId: {}", agentId, sessionId);

        return Flux.interval(Duration.ofSeconds(1))
                .map(sequence -> ServerSentEvent.<String>builder()
                        .id(String.valueOf(sequence))
                        .event("message")
                        .data("Streaming response chunk " + sequence)
                        .build())
                .take(5);
    }

    @GetMapping("/{agentId}")
    public ResponseEntity<AgentConfig> getAgentConfig(@PathVariable String agentId) {
        log.debug("Getting agent config: {}", agentId);

        Optional<AgentConfig> config = configurationManager.getAgentConfig(agentId);
        return config.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<?> listAgents() {
        log.debug("Listing all agents");
        return ResponseEntity.ok(configurationManager.getAllAgentConfigs());
    }

    @PostMapping("/{agentId}")
    public ResponseEntity<AgentConfig> createOrUpdateAgent(
            @PathVariable String agentId,
            @RequestBody AgentConfig config) {
        
        log.info("Creating/updating agent: {}", agentId);

        try {
            config.setAgentId(agentId);
            configurationManager.saveAgentConfig(config);
            return ResponseEntity.ok(config);
        } catch (Exception e) {
            log.error("Failed to save agent config: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }

    private void validateRequest(RequestEnvelope request) {
        if (request.getAgentId() == null || request.getAgentId().isEmpty()) {
            throw new IllegalArgumentException("Agent ID is required");
        }
        if (request.getContent() == null || request.getContent().isEmpty()) {
            throw new IllegalArgumentException("Content is required");
        }
    }

    private ResponseEnvelope buildErrorResponse(String errorMessage) {
        return ResponseEnvelope.builder()
                .requestId(UUID.randomUUID().toString())
                .content(errorMessage)
                .build();
    }
}
