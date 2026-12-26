package com.mahayatra.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class NotificationController {

    private final EmailDispatcher emailDispatcher;

    public NotificationController(EmailDispatcher emailDispatcher) {
        this.emailDispatcher = emailDispatcher;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "mahayatra-notification-service"));
    }

    @PostMapping("/notifications/email")
    public ResponseEntity<EmailDispatcher.NotificationResult> sendEmail(
            @Valid @RequestBody EmailNotificationRequest request) {
        return ResponseEntity.ok(emailDispatcher.send(request.to(), request.subject(), request.body()));
    }

    public record EmailNotificationRequest(
            @NotBlank @Email String to,
            @NotBlank String subject,
            @NotBlank String body) {
    }
}
