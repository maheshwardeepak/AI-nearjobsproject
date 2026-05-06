package com.nearjobs.auth.email;

/** Outbound transactional email abstraction. */
public interface EmailSender {
    void send(String to, String subject, String body);
}
