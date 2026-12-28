package com.nebp.pginterface.playground.execution;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebp.pginterface.playground.capture.MockWireRegistry.CapturedWire;
import java.util.List;
import java.util.Map;

/**
 * 플레이그라운드 API 실행 요청·응답 DTO 레코드 모음입니다.
 */
public final class PlaygroundModels {

    private PlaygroundModels() {
    }

    public record PlaygroundExecuteCommand(
            String pgId,
            String apiId,
            String targetMode,
            String endpointEnvironment,
            String subdomainPrefix,
            String simulateOutcome,
            String baseUrlOverride,
            AuthInput auth,
            Map<String, String> pathParams,
            String idempotencyKey,
            String extraParam,
            String requestJson
    ) {
        public PlaygroundExecuteCommand(
                String pgId,
                String apiId,
                String targetMode,
                String simulateOutcome,
                String baseUrlOverride,
                AuthInput auth,
                Map<String, String> pathParams,
                String idempotencyKey,
                String extraParam,
                String requestJson
        ) {
            this(
                    pgId,
                    apiId,
                    targetMode,
                    null,
                    null,
                    simulateOutcome,
                    baseUrlOverride,
                    auth,
                    pathParams,
                    idempotencyKey,
                    extraParam,
                    requestJson
            );
        }
    }

    public record AuthInput(
            String username,
            String password,
            String bearerToken,
            String extraHeaderValue
    ) {
    }

    public record PlaygroundExecuteResult(
            String outcomeType,
            int statusCode,
            long durationMs,
            String targetMode,
            String resolvedEnvironment,
            String effectiveBaseUrl,
            String javaReturnOrExceptionType,
            String summaryMessage,
            JsonNode responseJson,
            String rawResponseXml,
            String dtoToString,
            Map<String, Object> exceptionDetails,
            List<String> sdkMaskedLogs,
            CapturedWire capturedMockWire
    ) {
    }
}
