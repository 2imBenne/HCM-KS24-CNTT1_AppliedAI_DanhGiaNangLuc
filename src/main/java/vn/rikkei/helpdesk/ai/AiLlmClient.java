package vn.rikkei.helpdesk.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.rikkei.helpdesk.common.BusinessException;

@Component
public class AiLlmClient {

    private static final long DEFAULT_RATE_LIMIT_WAIT_MILLIS = 1000L;
    private static final long MAX_RATE_LIMIT_WAIT_MILLIS = 3000L;

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiLlmClient(@Value("${llm.base-url}") String baseUrl,
                       @Value("${llm.api-key}") String apiKey,
                       @Value("${llm.model}") String model,
                       @Value("${llm.timeout-seconds}") int timeoutSeconds,
                       ObjectMapper objectMapper) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.timeoutSeconds = timeoutSeconds;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    public String complete(String systemPrompt, String userPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw unavailable();
        }

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));

        final String serializedBody;
        try {
            serializedBody = objectMapper.writeValueAsString(requestBody);
        } catch (JsonProcessingException ex) {
            throw unavailable();
        }

        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(completionsUrl()))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(serializedBody))
                    .build();
        } catch (IllegalArgumentException ex) {
            throw unavailable();
        }

        HttpResponse<String> response = send(request);
        if (response.statusCode() == 429) {
            waitBeforeRateLimitRetry(response);
            response = send(request);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw unavailable();
        }

        try {
            JsonNode responseBody = objectMapper.readTree(response.body());
            if (responseBody == null) {
                throw badOutput();
            }
            JsonNode content = responseBody.path("choices").path(0).path("message").path("content");
            if (!content.isTextual() || content.asText().isBlank()) {
                throw badOutput();
            }
            return content.asText();
        } catch (JsonProcessingException ex) {
            throw badOutput();
        }
    }

    private String completionsUrl() {
        return baseUrl.replaceAll("/+$", "") + "/chat/completions";
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException ex) {
            throw unavailable();
        }
    }

    private void waitBeforeRateLimitRetry(HttpResponse<?> response) {
        long waitMillis = retryAfterMillis(response);
        if (waitMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(Math.min(waitMillis, MAX_RATE_LIMIT_WAIT_MILLIS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        }
    }

    private long retryAfterMillis(HttpResponse<?> response) {
        String value = response.headers().firstValue("Retry-After").orElse(null);
        if (value == null || value.isBlank()) {
            return DEFAULT_RATE_LIMIT_WAIT_MILLIS;
        }
        try {
            return Math.min(Math.max(0L, Long.parseLong(value.trim())), 3L) * 1000L;
        } catch (NumberFormatException ignored) {
            try {
                Instant retryAt = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
                return Math.max(0L, Duration.between(Instant.now(), retryAt).toMillis());
            } catch (DateTimeParseException | ArithmeticException ex) {
                return DEFAULT_RATE_LIMIT_WAIT_MILLIS;
            }
        }
    }

    private BusinessException unavailable() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE",
                "Dịch vụ AI tạm thời không phản hồi");
    }

    private BusinessException badOutput() {
        return new BusinessException(HttpStatus.BAD_GATEWAY, "AI_BAD_OUTPUT",
                "AI trả kết quả không hợp lệ");
    }
}
