package com.nearjobs.auth.sms;

/**
 * Outbound SMS abstraction. Two implementations:
 * <ul>
 *     <li>{@link MockSmsSender} - logs to stdout, used in dev/test.</li>
 *     <li>{@code TwilioSmsSender} - production, lazily wired when
 *         {@code nearjobs.twilio.provider=twilio}.</li>
 * </ul>
 */
public interface SmsSender {

    /** Send a text message. Implementations must not throw on transient
     *  failures during local dev (use logging instead). */
    void send(String toPhone, String body);
}
