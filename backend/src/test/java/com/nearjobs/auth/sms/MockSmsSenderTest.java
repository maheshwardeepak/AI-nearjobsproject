package com.nearjobs.auth.sms;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MockSmsSenderTest {

    @Test
    void retainsAndReturnsLastMessage() {
        final MockSmsSender sender = new MockSmsSender();
        sender.send("+911", "alpha");
        sender.send("+912", "beta");
        sender.send("+911", "gamma");

        assertThat(sender.sent()).hasSize(3);
        assertThat(sender.lastFor("+911").body()).isEqualTo("gamma");
        assertThat(sender.lastFor("+912").body()).isEqualTo("beta");
        assertThat(sender.lastFor("+999")).isNull();
    }

    @Test
    void bufferTrimsBeyondRetention() {
        final MockSmsSender sender = new MockSmsSender();
        for (int i = 0; i < 150; i++) sender.send("+91", "msg-" + i);
        assertThat(sender.sent()).hasSize(100);
    }

    @Test
    void clearWipesBuffer() {
        final MockSmsSender sender = new MockSmsSender();
        sender.send("+1", "x");
        sender.clear();
        assertThat(sender.sent()).isEmpty();
    }
}
