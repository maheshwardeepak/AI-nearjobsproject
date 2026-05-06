package com.nearjobs.auth.email;

import com.nearjobs.common.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * SMTP-backed email sender. Uses Spring's {@link JavaMailSender} (configured
 * via {@code spring.mail.*}). In dev this points at MailHog; in production it
 * points at the real transactional provider (SES/Mailgun/etc.).
 */
@Component
@Primary
public class SmtpEmailSender implements EmailSender {

    private static final Logger LOG = LoggerFactory.getLogger(SmtpEmailSender.class);

    private final JavaMailSender mail;
    private final String from;

    public SmtpEmailSender(final JavaMailSender mail, final AppProperties props) {
        this.mail = mail;
        this.from = props.mail().from();
    }

    @Override
    public void send(final String to, final String subject, final String body) {
        try {
            final MimeMessage msg = mail.createMimeMessage();
            final MimeMessageHelper h = new MimeMessageHelper(msg, false, "UTF-8");
            h.setFrom(from);
            h.setTo(to);
            h.setSubject(subject);
            h.setText(body, false);
            mail.send(msg);
            LOG.info("Email sent to {} subject={}", to, subject);
        } catch (final Exception e) {
            LOG.error("Email dispatch to {} failed: {}", to, e.getMessage());
            throw new RuntimeException("Email dispatch failed", e);
        }
    }
}
