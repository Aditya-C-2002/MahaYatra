package com.mahayatra.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Fail-soft async client for the standalone MahaYatra Notification Microservice.
 * Never blocks or fails core booking, payment, or inquiry workflows if the service is sleeping or offline.
 */
@Service
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final String baseUrl;
    private final String apiKey;
    private final HttpClient httpClient;

    public NotificationClient(
            @Value("${app.notification.base-url:http://localhost:8081}") String baseUrl,
            @Value("${app.notification.api-key:}") String apiKey) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .build();
    }

    public void sendEmailAsync(String toEmail, String subject, String body) {
        if (baseUrl.isBlank() || toEmail == null || toEmail.isBlank()) {
            return;
        }
        String payload = "{"
                + "\"to\":\"" + escapeJson(toEmail.trim()) + "\","
                + "\"subject\":\"" + escapeJson(subject) + "\","
                + "\"body\":\"" + escapeJson(body) + "\""
                + "}";

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/notifications/email"))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8));

        if (!apiKey.isBlank()) {
            builder.header("X-Internal-Key", apiKey);
        }

        httpClient.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenAccept(res -> {
                    if (res.statusCode() >= 200 && res.statusCode() < 300) {
                        log.info("Notification dispatched to {} (HTTP {})", toEmail, res.statusCode());
                    } else {
                        log.warn("Notification service returned HTTP {} for {}", res.statusCode(), toEmail);
                    }
                })
                .exceptionally(ex -> {
                    log.warn("Notification service unreachable ({}): {}", toEmail, ex.getMessage());
                    return null;
                });
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", "\\n");
    }
}
