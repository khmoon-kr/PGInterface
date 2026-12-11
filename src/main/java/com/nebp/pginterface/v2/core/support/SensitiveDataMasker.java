package com.nebp.pginterface.v2.core.support;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;

public final class SensitiveDataMasker {

    private static final String MASK = "[MASKED]";
    private static final Pattern BILLING_URI_PATTERN =
            Pattern.compile("(/v1/billing/)(?!authorizations(?:/|$))([^/?#]+)");
    private static final Pattern SENSITIVE_JSON_FIELD_PATTERN =
            Pattern.compile("\"(billingKey|secretKey|authKey)\"\\s*:\\s*\"(?:[^\"\\\\]|\\\\.)*\"");

    private SensitiveDataMasker() {
    }

    public static String maskUri(URI uri) {
        if (uri == null) {
            return "";
        }
        return BILLING_URI_PATTERN.matcher(uri.toString()).replaceAll("$1" + MASK);
    }

    public static Map<String, List<String>> maskHeaders(HttpHeaders headers) {
        Map<String, List<String>> masked = new LinkedHashMap<>();
        if (headers == null) {
            return masked;
        }
        headers.forEach((name, values) -> {
            if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                masked.put(name, List.of("Basic " + MASK));
            } else {
                masked.put(name, List.copyOf(values));
            }
        });
        return masked;
    }

    public static String maskJsonBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        return SENSITIVE_JSON_FIELD_PATTERN.matcher(body).replaceAll("\"$1\":\"" + MASK + "\"");
    }

    public static String maskFreeText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String uriMasked = BILLING_URI_PATTERN.matcher(text).replaceAll("$1" + MASK);
        return SENSITIVE_JSON_FIELD_PATTERN.matcher(uriMasked).replaceAll("\"$1\":\"" + MASK + "\"");
    }
}
