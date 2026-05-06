package com.nearjobs.auth.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Local/dev/test SMS implementation. Logs every dispatched message and
 * keeps a small ring-buffer of the last 100 messages so integration tests
 * can assert that the OTP body actually contained the expected code.
 */
public class MockSmsSender implements SmsSender {

    private static final Logger LOG = LoggerFactory.getLogger(MockSmsSender.class);
    private static final int RETAINED = 100;

    private final List<Sent> log = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void send(final String toPhone, final String body) {
        LOG.info("[MOCK SMS] to={} body={}", toPhone, body);
        synchronized (log) {
            log.add(new Sent(toPhone, body));
            while (log.size() > RETAINED) log.remove(0);
        }
    }

    public List<Sent> sent() {
        synchronized (log) { return List.copyOf(log); }
    }

    public void clear() { synchronized (log) { log.clear(); } }

    /** Last message sent to the given phone number, or {@code null}. */
    public Sent lastFor(final String phone) {
        synchronized (log) {
            for (int i = log.size() - 1; i >= 0; i--) {
                if (log.get(i).to.equals(phone)) return log.get(i);
            }
            return null;
        }
    }

    public record Sent(String to, String body) {}
}
