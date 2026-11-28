package com.backendPosteroid.posteroids.auth.service;

public interface VerificationEmailSender {
    void send(Message message);

    record Message(String from, String to, String subject, String text) {}
}
