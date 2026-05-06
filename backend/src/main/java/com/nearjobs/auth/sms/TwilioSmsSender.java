package com.nearjobs.auth.sms;

import com.nearjobs.common.config.AppProperties;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Twilio-backed implementation of {@link SmsSender}. Wired only when
 * {@code nearjobs.twilio.provider=twilio} (see {@link SmsConfig}).
 */
public class TwilioSmsSender implements SmsSender {

    private static final Logger LOG = LoggerFactory.getLogger(TwilioSmsSender.class);

    private final String fromNumber;

    public TwilioSmsSender(final AppProperties props) {
        final AppProperties.Twilio cfg = props.twilio();
        if (cfg.accountSid() == null || cfg.accountSid().isBlank()
                || cfg.authToken() == null || cfg.authToken().isBlank()) {
            throw new IllegalStateException(
                    "Twilio provider selected but accountSid/authToken are missing");
        }
        Twilio.init(cfg.accountSid(), cfg.authToken());
        this.fromNumber = cfg.from();
    }

    @Override
    public void send(final String toPhone, final String body) {
        try {
            final Message msg = Message.creator(
                    new PhoneNumber(toPhone), new PhoneNumber(fromNumber), body).create();
            LOG.info("Twilio SMS sent: sid={} to={}", msg.getSid(), toPhone);
        } catch (final Exception e) {
            LOG.error("Twilio SMS dispatch failed for {}: {}", toPhone, e.getMessage());
            throw new RuntimeException("SMS dispatch failed", e);
        }
    }
}
