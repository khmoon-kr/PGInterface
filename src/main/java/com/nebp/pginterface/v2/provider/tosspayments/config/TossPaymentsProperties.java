package com.nebp.pginterface.v2.provider.tosspayments.config;

import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "nebp.pg.v2.tosspayments")
public record TossPaymentsProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @NotBlank String secretKey,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("20s") Duration readTimeout,
        String encryptionKey
) {

    public static final String DEFAULT_BASE_URL = "https://api.tosspayments.com";
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(20);

    public TossPaymentsProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = DEFAULT_BASE_URL;
        }
        URI parsed = URI.create(baseUrl);
        String scheme = parsed.getScheme();
        if (scheme == null || (!"http".equals(scheme.toLowerCase(Locale.ROOT))
                && !"https".equals(scheme.toLowerCase(Locale.ROOT)))) {
            throw new IllegalArgumentException("toss payments baseUrl must use http or https scheme: " + baseUrl);
        }

        if (connectTimeout == null) {
            connectTimeout = DEFAULT_CONNECT_TIMEOUT;
        }
        if (connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("connectTimeout must be positive: " + connectTimeout);
        }

        if (readTimeout == null) {
            readTimeout = DEFAULT_READ_TIMEOUT;
        }
        if (readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("readTimeout must be positive: " + readTimeout);
        }
    }

    @Override
    public String toString() {
        return "TossPaymentsProperties["
                + "baseUrl=" + baseUrl
                + ", secretKey=[MASKED]"
                + ", connectTimeout=" + connectTimeout
                + ", readTimeout=" + readTimeout
                + ", encryptionKey=[MASKED]"
                + ']';
    }
}
