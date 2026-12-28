package com.nebp.pginterface.playground.catalog;

import java.util.List;

/**
 * 플레이그라운드 화면의 PG별 페이지, API 탐색기, 공식 문서 링크, 동적 인증 폼 및 JSON 에디터 프리셋을
 * 구동하는 카탈로그 메타데이터 모델 모음입니다.
 */
public final class CatalogModels {

    private CatalogModels() {
    }

    public record PgProviderSpec(
            String id,
            String name,
            String koName,
            String protocolBadge,
            String versionHeader,
            String authType,
            String authHint,
            String defaultMockUsername,
            String defaultMockPassword,
            String defaultMockBearerToken,
            String extraAuthHeaderName,
            String extraAuthHeaderPlaceholder,
            String defaultSandboxBaseUrl,
            String defaultLiveBaseUrl,
            boolean separateEnvironmentUrls,
            String officialDocsUrl,
            String summary,
            List<ApiEndpointSpec> apis
    ) {
    }

    public record ApiEndpointSpec(
            String id,
            String clientName,
            String methodName,
            String javaSignature,
            String title,
            String httpMethod,
            String endpointPath,
            String description,
            String requestDtoName,
            String responseDtoName,
            boolean hasRequestBody,
            boolean optionalRequestBody,
            boolean supportsIdempotency,
            String idempotencyHeaderName,
            String extraParamName,
            String extraParamLabel,
            String extraParamPlaceholder,
            List<PathParamSpec> pathParams,
            List<DocLinkSpec> docLinks,
            List<PayloadPresetSpec> presets
    ) {
    }

    public record PathParamSpec(
            String name,
            String label,
            String defaultValue,
            boolean actionHref
    ) {
    }

    public record DocLinkSpec(
            String label,
            String url
    ) {
    }

    public record PayloadPresetSpec(
            String id,
            String label,
            String description,
            String json,
            String xml
    ) {
        public PayloadPresetSpec(String id, String label, String description, String json) {
            this(id, label, description, json, null);
        }
    }
}
