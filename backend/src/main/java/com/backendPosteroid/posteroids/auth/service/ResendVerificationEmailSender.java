package com.backendPosteroid.posteroids.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "app.email", name = "provider", havingValue = "resend")
public class ResendVerificationEmailSender implements VerificationEmailSender {
    private final RestClient resendClient;

    public ResendVerificationEmailSender(RestClient.Builder restClientBuilder,
                                         @Value("${RESEND_API_KEY:}") String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY is required when MAIL_PROVIDER=resend");
        }
        this.resendClient = restClientBuilder
                .baseUrl("https://api.resend.com")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
    }

    @Override
    public void send(Message message) {
        resendClient.post()
                .uri("/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "from", message.from(),
                        "to", List.of(message.to()),
                        "subject", message.subject(),
                        "text", message.text()))
                .retrieve()
                .toBodilessEntity();
    }
}
