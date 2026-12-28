package com.nebp.pginterface.v2.provider.paypal.config;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.core.http.HeaderAuth;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import org.springframework.util.StringUtils;

/**
 * 페이팔(PayPal) OAuth2 토큰 발급용 {@link BasicAuth}({@code clientId:clientSecret})와
 * Orders v2 · Payments v2 · Vault v3 호출용 {@link BearerAuth} 및 플랫폼/파트너 부가 헤더를
 * 코어 {@link HttpAuth}로 조립하는 정적 팩토리 유틸리티 클래스입니다.
 */
public final class PayPalAuth {

    /** 페이팔 REST API 멱등성 키 요청 헤더 이름 */
    public static final String PAYPAL_REQUEST_ID_HEADER = "PayPal-Request-Id";

    /** 페이팔 리소스 응답 상세 표현 요청 헤더 이름 */
    public static final String PREFER_HEADER = "Prefer";

    /** 페이팔 플랫폼 파트너 BN 코드 요청 헤더 이름 */
    public static final String PAYPAL_PARTNER_ATTRIBUTION_ID_HEADER = "PayPal-Partner-Attribution-Id";

    /** 페이팔 멀티파티 판매자 대행 서명 JWT 요청 헤더 이름 */
    public static final String PAYPAL_AUTH_ASSERTION_HEADER = "PayPal-Auth-Assertion";

    /** 페이팔 FraudNet / Magnes / Web SDK v6 클라이언트 메타데이터 상관관계 헤더 이름 */
    public static final String PAYPAL_CLIENT_METADATA_ID_HEADER = "PayPal-Client-Metadata-Id";

    /**
     * 정적 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private PayPalAuth() {
    }

    /**
     * {@code POST /v1/oauth2/token} 호출에 사용하는 {@code clientId:clientSecret} 기반 {@link BasicAuth}를 생성합니다.
     *
     * @param clientId 페이팔 앱 Client ID(필수)
     * @param clientSecret 페이팔 앱 Client Secret(필수)
     * @return 검증된 {@link BasicAuth} 인스턴스
     */
    public static BasicAuth clientCredentials(String clientId, String clientSecret) {
        if (!StringUtils.hasText(clientSecret)) {
            throw new IllegalArgumentException("clientSecret must not be blank");
        }
        return BasicAuth.of(clientId, clientSecret);
    }

    /**
     * 발급받은 서버 {@code access_token}으로 표준 {@code Authorization: Bearer ...} 인증 객체를 생성합니다.
     *
     * @param accessToken 페이팔 OAuth2 서버 액세스 토큰(필수)
     * @return 검증된 {@link BearerAuth} 인스턴스
     */
    public static BearerAuth bearer(String accessToken) {
        return BearerAuth.of(accessToken);
    }

    /**
     * 서버 {@code access_token}에 선택적 파트너 BN 코드({@code PayPal-Partner-Attribution-Id}),
     * 판매자 대행 서명({@code PayPal-Auth-Assertion}) 및 FraudNet/SDK v6 상관관계 ID
     * ({@code PayPal-Client-Metadata-Id}) 헤더를 조합한 {@link HttpAuth}를 생성합니다.
     *
     * @param accessToken 페이팔 OAuth2 서버 액세스 토큰(필수)
     * @param partnerAttributionId 파트너 BN 코드(선택)
     * @param authAssertion 판매자 대행 JWT 어설션(선택, 로그에서 {@code [MASKED]} 처리)
     * @param clientMetadataId FraudNet/Magnes/Web SDK v6 {@code clientMetadataId}(선택)
     * @return 다중 헤더가 조합된 {@link HttpAuth}
     */
    public static HttpAuth bearerWithContext(
            String accessToken,
            String partnerAttributionId,
            String authAssertion,
            String clientMetadataId
    ) {
        HttpAuth auth = BearerAuth.of(accessToken);
        if (StringUtils.hasText(partnerAttributionId)) {
            auth = auth.andThen(HeaderAuth.of(PAYPAL_PARTNER_ATTRIBUTION_ID_HEADER, partnerAttributionId.trim()));
        }
        if (StringUtils.hasText(authAssertion)) {
            auth = auth.andThen(HeaderAuth.of(PAYPAL_AUTH_ASSERTION_HEADER, authAssertion.trim()));
        }
        if (StringUtils.hasText(clientMetadataId)) {
            auth = auth.andThen(HeaderAuth.of(PAYPAL_CLIENT_METADATA_ID_HEADER, clientMetadataId.trim()));
        }
        return auth;
    }
}
