package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 OAuth 2.0 토큰 발급({@code POST /v1/oauth2/token}) 응답 본문 레코드입니다.
 *
 * <p>서버 API 호출용 {@code access_token} 또는 프론트엔드 Web SDK v6 초기화용 브라우저 안전
 * {@code client_token}이 {@link #accessToken()} 필드로 반환됩니다.
 *
 * @param scope 허용된 페이팔 권한 스코프 공백 구분 문자열
 * @param accessToken 발급된 서버 액세스 토큰 또는 Web SDK v6 {@code clientToken}({@code toString()} 마스킹)
 * @param tokenType 토큰 스킴(일반적으로 {@code "Bearer"})
 * @param appId 페이팔 애플리케이션 ID({@code app_id})
 * @param expiresIn 토큰 만료까지 남은 초({@code expires_in}, 예: Web SDK v6 클라이언트 토큰은 900초/32400초)
 * @param nonce 토큰 발급 일회성 논스({@code toString()} 마스킹)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalOAuthTokenResponse(
        String scope,
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("app_id") String appId,
        @JsonProperty("expires_in") Long expiresIn,
        String nonce
) {

    /**
     * 발급된 {@code accessToken}과 {@code nonce}가 평문으로 로그에 남지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 토큰이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalOAuthTokenResponse[tokenType=" + tokenType
                + ", appId=" + appId
                + ", expiresIn=" + expiresIn
                + ", accessToken=" + (accessToken != null ? "[MASKED]" : "null")
                + ", nonce=" + (nonce != null ? "[MASKED]" : "null") + "]";
    }
}
