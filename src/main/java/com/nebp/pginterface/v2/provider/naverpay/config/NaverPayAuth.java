package com.nebp.pginterface.v2.provider.naverpay.config;

import com.nebp.pginterface.v2.core.http.HeaderAuth;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import org.springframework.util.StringUtils;

/**
 * 네이버페이(Naver Pay) API 호출에 필요한 스토어별 인증 헤더({@code X-Naver-Client-Id},
 * {@code X-Naver-Client-Secret}, 선택적 {@code X-NaverPay-Chain-Id})를 코어 {@link HttpAuth}로
 * 조립하는 정적 팩토리 유틸리티 클래스입니다.
 *
 * <p>각 헤더는 {@link HeaderAuth}를 통해 공백·제어문자 유입을 Fail-Fast로 차단하며,
 * {@code toString()} 호출 시 헤더 값이 {@code [MASKED]}로 출력되어 자격 증명 유출을 방지합니다.
 */
public final class NaverPayAuth {

    /** 네이버페이 클라이언트 ID 요청 헤더 이름 */
    public static final String CLIENT_ID_HEADER = "X-Naver-Client-Id";

    /** 네이버페이 클라이언트 시크릿 요청 헤더 이름 */
    public static final String CLIENT_SECRET_HEADER = "X-Naver-Client-Secret";

    /** 네이버페이 체인 ID 요청 헤더 이름(그룹형·플랫폼별 체인 발급 가맹점용) */
    public static final String CHAIN_ID_HEADER = "X-NaverPay-Chain-Id";

    /** 네이버페이 API 멱등성 키 요청·응답 헤더 이름 */
    public static final String IDEMPOTENCY_KEY_HEADER = "X-NaverPay-Idempotency-Key";

    /**
     * 정적 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private NaverPayAuth() {
    }

    /**
     * {@code X-Naver-Client-Id}와 {@code X-Naver-Client-Secret} 두 헤더로 구성된 {@link HttpAuth}를 생성합니다.
     *
     * @param clientId 네이버페이가 발급한 Client ID(필수, 공백·제어문자 불가)
     * @param clientSecret 네이버페이가 발급한 Client Secret(필수, 공백·제어문자 불가)
     * @return 요청 단위 인증 헤더 전략 {@link HttpAuth}
     * @throws IllegalArgumentException {@code clientId} 또는 {@code clientSecret}이 비어 있거나 제어문자를 포함한 경우
     */
    public static HttpAuth of(String clientId, String clientSecret) {
        return of(clientId, clientSecret, null);
    }

    /**
     * {@code X-Naver-Client-Id}, {@code X-Naver-Client-Secret} 및 선택적 {@code X-NaverPay-Chain-Id}
     * 헤더로 구성된 {@link HttpAuth}를 생성합니다.
     *
     * @param clientId 네이버페이가 발급한 Client ID(필수)
     * @param clientSecret 네이버페이가 발급한 Client Secret(필수)
     * @param chainId 네이버페이가 발급한 Chain ID({@code null} 또는 공백이면 헤더를 추가하지 않음)
     * @return 요청 단위 다중 인증 헤더 전략 {@link HttpAuth}
     * @throws IllegalArgumentException 필수 인증 값이 비어 있거나 제어문자를 포함한 경우
     */
    public static HttpAuth of(String clientId, String clientSecret, String chainId) {
        if (!StringUtils.hasText(clientId)) {
            throw new IllegalArgumentException("clientId must not be blank");
        }
        if (!StringUtils.hasText(clientSecret)) {
            throw new IllegalArgumentException("clientSecret must not be blank");
        }
        HttpAuth baseAuth = HeaderAuth.of(CLIENT_ID_HEADER, clientId.trim())
                .andThen(HeaderAuth.of(CLIENT_SECRET_HEADER, clientSecret.trim()));
        if (StringUtils.hasText(chainId)) {
            return baseAuth.andThen(HeaderAuth.of(CHAIN_ID_HEADER, chainId.trim()));
        }
        return baseAuth;
    }
}
