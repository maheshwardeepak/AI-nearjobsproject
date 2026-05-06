package com.nearjobs.auth.sms;

import com.nearjobs.common.config.AppProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Picks the right {@link SmsSender} implementation based on
 * {@code nearjobs.twilio.provider} (defaults to {@code mock}).
 *
 * <p>Tests override the bean via {@code @TestConfiguration}; production
 * profiles use {@code twilio}.
 */
@Configuration
public class SmsConfig {

    @Bean
    @ConditionalOnMissingBean
    public SmsSender smsSender(final AppProperties props) {
        final String provider = props.twilio().provider();
        if ("twilio".equalsIgnoreCase(provider)) {
            return new TwilioSmsSender(props);
        }
        return new MockSmsSender();
    }
}
