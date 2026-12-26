package com.mahayatra.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/**
 * Dispatches emails via Resend HTTPS API when RESEND_API_KEY is configured;
 * otherwise logs formatted notifications to the console for zero-config local development.
 */
@Service
public class EmailDispatcher {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatcher.class);
    private static final String RESEND_URL = "https://api.resend.com/emails";

    private final String resendApiKey;
    private final String fromAddress;
    private final HttpClient httpClient;

    public EmailDispatcher(
            @Value("${app.email.resend-api-key:}") String resendApiKey,
            @Value("${app.email.from-address:MahaYatra <onboarding@resend.dev>}") String fromAddress) {
        this.resendApiKey = resendApiKey == null ? "" : resendApiKey.trim();
        this.fromAddress = fromAddress == null ? "MahaYatra <onboarding@resend.dev>" : fromAddress.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public NotificationResult send(String toEmail, String subject, String textBody) {
        if (resendApiKey.isBlank()) {
            log.info("\n[NOTIFICATION SERVICE - DEV CONSOLE]\nTo: {}\nSubject: {}\n{}\n",
                    toEmail, subject, textBody);
            return new NotificationResult("Logged (Dev Mode)", "Console", toEmail, Instant.now());
        }

        String jsonPayload = "{"
                + "\"from\":\"" + escapeJson(fromAddress) + "\","
                + "\"to\":[\"" + escapeJson(toEmail) + "\"],"
                + "\"subject\":\"" + escapeJson(subject) + "\","
                + "\"text\":\"" + escapeJson(textBody) + "\""
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(RESEND_URL))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + resendApiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Resend API error ({}): {}", response.statusCode(), response.body());
                throw new IllegalStateException("Email delivery failed (HTTP " + response.statusCode() + ").");
            }
            log.info("Email sent via Resend HTTPS API to {}", toEmail);
            return new NotificationResult("Sent", "Resend", toEmail, Instant.now());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Email request was interrupted.", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not reach Resend email API.", ex);
        }
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", "\\n");
    }

    public record NotificationResult(String status, String provider, String recipient, Instant sentAtUtc) {
    }
}
