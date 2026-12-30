package com.campusconnect.service;

import com.campusconnect.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    public AiAssistantService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    public boolean isConfigured() {
        return StringUtils.hasText(appProperties.getAi().getApiKey());
    }

    public Map<String, Object> status() {
        Map<String, Object> res = new LinkedHashMap<>();
        boolean configured = isConfigured();
        res.put("configured", configured);
        res.put("provider", appProperties.getAi().getProvider());
        res.put("model", StringUtils.hasText(appProperties.getAi().getModel()) ? appProperties.getAi().getModel() : "not-set");
        if (!configured) {
            res.put("message", "AI Assistant API credentials are not configured. Set the AI_API_KEY (and optionally AI_API_URL and AI_MODEL) environment variables on the server to enable live AI responses.");
        } else {
            res.put("message", "AI Assistant is configured and ready.");
        }
        return res;
    }

    public Map<String, Object> chat(String prompt, String mode, String contextNote) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (!isConfigured()) {
            res.put("configured", false);
            res.put("reply", null);
            res.put("message", "AI API credentials are missing on the server. To enable live AI answers, configure the environment variables AI_API_KEY, AI_API_URL (default OpenAI-compatible chat completions URL), and AI_MODEL, then restart CampusConnect. CampusConnect does not fabricate AI responses when no API key is configured.");
            return res;
        }

        String apiUrl = StringUtils.hasText(appProperties.getAi().getApiUrl())
                ? appProperties.getAi().getApiUrl()
                : "https://api.openai.com/v1/chat/completions";
        String model = StringUtils.hasText(appProperties.getAi().getModel())
                ? appProperties.getAi().getModel()
                : "gpt-4o-mini";

        String systemPrompt = "You are CampusConnect AI Assistant, a helpful academic and college assistant. " +
                "Mode: " + (mode == null ? "general" : mode) + ". " +
                (StringUtils.hasText(contextNote) ? "Context: " + contextNote : "");

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(appProperties.getAi().getApiKey());

            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", prompt)
                    ),
                    "temperature", 0.4
            );

            HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(apiUrl, req, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            String reply = root.path("choices").path(0).path("message").path("content").asText("");
            res.put("configured", true);
            res.put("model", model);
            res.put("reply", reply);
            return res;
        } catch (Exception e) {
            log.warn("AI provider request failed: {}", e.getMessage());
            res.put("configured", true);
            res.put("error", true);
            res.put("message", "Could not reach the configured AI provider. Please verify AI_API_URL, AI_API_KEY, and AI_MODEL.");
            return res;
        }
    }
}
