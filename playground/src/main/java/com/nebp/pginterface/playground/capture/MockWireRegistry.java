package com.nebp.pginterface.playground.capture;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 내장 Mock PG 시뮬레이터가 실제로 수신한 원시 HTTP 요청(메서드, 경로, 헤더, XML/Form-UrlEncoded/JSON 바디)을
 * 요청 추적 ID별로 보관해 플레이그라운드 화면의 전송 프로토콜 탭에 표시하는 레지스트리입니다.
 */
@Component
public class MockWireRegistry {

    private final Map<String, CapturedWire> store = new ConcurrentHashMap<>();

    public void record(String traceId, CapturedWire wire) {
        if (traceId != null && wire != null) {
            store.put(traceId, wire);
        }
    }

    public CapturedWire consume(String traceId) {
        return (traceId != null) ? store.remove(traceId) : null;
    }

    public record CapturedWire(
            String method,
            String path,
            String queryString,
            String contentType,
            Map<String, List<String>> headers,
            String rawBody,
            String rawResponseBody
    ) {
        public CapturedWire(
                String method,
                String path,
                String queryString,
                String contentType,
                Map<String, List<String>> headers,
                String rawBody
        ) {
            this(method, path, queryString, contentType, headers, rawBody, null);
        }
    }
}
