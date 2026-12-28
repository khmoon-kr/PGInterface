package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 페이팔 OAuth 2.0 토큰 발급({@code POST /v1/oauth2/token}, Form-UrlEncoded) 요청 레코드입니다.
 *
 * <p>백엔드 API 호출용 서버 {@code access_token}({@link #serverAccessToken()})과
 * 프론트엔드 PayPal JavaScript Web SDK v6 초기화({@code window.paypal.createInstance({ clientToken })})용
 * 브라우저 안전 15분 단기 클라이언트 토큰({@link #sdkClientToken()}, {@link #sdkClientToken(List, String)})을
 * 모두 지원합니다.
 *
 * @param grantType OAuth2 그랜트 유형(기본값 {@code "client_credentials"})
 * @param responseType 토큰 응답 유형({@code "token"}: 서버 액세스 토큰, {@code "client_token"}: Web SDK v6 초기화 토큰)
 * @param intent 클라이언트 토큰 발급 목적(Web SDK v6 초기화 시 {@code "sdk_init"}, 선택)
 * @param domains Web SDK v6 클라이언트 토큰을 바인딩할 허용 도메인 목록({@code domains[]}, 선택)
 * @param targetCustomerId 저장된 Vault 결제수단을 보유한 기존 고객 ID({@code target_customer_id}, 선택)
 * @param ignoreCache 토큰 캐시 우회 여부(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOAuthTokenRequest(
        @JsonProperty("grant_type") String grantType,
        @JsonProperty("response_type") String responseType,
        String intent,
        List<String> domains,
        @JsonProperty("target_customer_id") String targetCustomerId,
        Boolean ignoreCache
) {

    /**
     * 기본 {@code grantType}을 보정하고 도메인 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalOAuthTokenRequest {
        grantType = (grantType == null || grantType.isBlank()) ? "client_credentials" : grantType;
        domains = (domains != null) ? List.copyOf(domains) : null;
    }

    /**
     * 백엔드 REST API(Orders v2 · Payments v2 · Vault v3) 호출에 사용하는 서버 {@code access_token}
     * 발급 요청을 생성합니다.
     *
     * @return 서버 액세스 토큰 발급용 {@link PayPalOAuthTokenRequest}
     */
    public static PayPalOAuthTokenRequest serverAccessToken() {
        return new PayPalOAuthTokenRequest("client_credentials", null, null, null, null, null);
    }

    /**
     * 프론트엔드 PayPal JavaScript Web SDK v6 초기화({@code window.paypal.createInstance({ clientToken })})에
     * 사용하는 브라우저 안전 {@code client_token} 발급 요청을 생성합니다.
     *
     * @return Web SDK v6 클라이언트 토큰 발급용 {@link PayPalOAuthTokenRequest}
     */
    public static PayPalOAuthTokenRequest sdkClientToken() {
        return new PayPalOAuthTokenRequest("client_credentials", "client_token", "sdk_init", null, null, null);
    }

    /**
     * 특정 도메인 목록({@code domains[]}) 및 기존 Vault 고객 ID({@code target_customer_id})가 바인딩된
     * PayPal Web SDK v6 브라우저 안전 {@code client_token} 발급 요청을 생성합니다.
     *
     * @param domains 토큰 사용을 허용할 프론트엔드 도메인 목록(선택)
     * @param targetCustomerId 기존 Vault 고객 ID(선택)
     * @return 도메인·고객 바인딩 Web SDK v6 클라이언트 토큰 발급용 {@link PayPalOAuthTokenRequest}
     */
    public static PayPalOAuthTokenRequest sdkClientToken(List<String> domains, String targetCustomerId) {
        return new PayPalOAuthTokenRequest(
                "client_credentials",
                "client_token",
                "sdk_init",
                domains,
                targetCustomerId,
                null
        );
    }
}
