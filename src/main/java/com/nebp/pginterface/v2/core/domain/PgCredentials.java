package com.nebp.pginterface.v2.core.domain;

import org.springframework.util.StringUtils;

/**
 * 멀티 스토어 환경에서 요청마다 앞단(호출 서비스)으로부터 전달받는 PG API 동적 인증 정보 레코드입니다.
 *
 * <p>고정 설정 파일({@code application.yml})에 가맹점 키를 두지 않고 스토어별 인증 키를 요청 시점에
 * 전달받기 위해 사용하며, {@link #toString()} 출력 시 {@code secretKey}와 {@code clientKey}는
 * {@code [MASKED]}로 가려집니다.
 *
 * @param secretKey PG API 서버 간 인증에 사용하는 시크릿 키(필수)
 * @param clientKey 클라이언트 SDK 또는 복합 인증 키가 필요한 PG용 클라이언트 키(선택)
 * @param merchantId 가맹점 식별자(MID 등 복합 인증이 필요한 PG용, 선택)
 */
public record PgCredentials(
        String secretKey,
        String clientKey,
        String merchantId
) {

    /**
     * {@code secretKey}가 비어 있지 않으며 공백·제어 문자를 포함하지 않는지 검증하고,
     * {@code clientKey}에 제어 문자가 포함되지 않았는지 검증합니다.
     */
    public PgCredentials {
        if (!StringUtils.hasText(secretKey)) {
            throw new IllegalArgumentException("secretKey must not be blank");
        }
        for (int i = 0; i < secretKey.length(); i++) {
            char ch = secretKey.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new IllegalArgumentException("secretKey contains invalid whitespace or control characters");
            }
        }
        if (clientKey != null) {
            for (int i = 0; i < clientKey.length(); i++) {
                if (Character.isISOControl(clientKey.charAt(i))) {
                    throw new IllegalArgumentException("clientKey contains invalid control characters");
                }
            }
        }
    }

    /**
     * 시크릿 키 단독 인증을 사용하는 PG(예: 토스페이먼츠) 호출용 인증 객체를 생성합니다.
     *
     * @param secretKey 스토어별 PG API 시크릿 키
     * @return 시크릿 키가 설정된 {@link PgCredentials}
     */
    public static PgCredentials ofSecretKey(String secretKey) {
        return new PgCredentials(secretKey, null, null);
    }

    /**
     * 가맹점 ID·클라이언트 키·시크릿 키 조합이 필요한 PG 확장을 위한 인증 객체를 생성합니다.
     *
     * @param merchantId 가맹점 식별자
     * @param clientKey 클라이언트 키
     * @param secretKey 시크릿 키
     * @return 복합 인증 정보가 담긴 {@link PgCredentials}
     */
    public static PgCredentials of(String merchantId, String clientKey, String secretKey) {
        return new PgCredentials(secretKey, clientKey, merchantId);
    }

    /**
     * 로그나 디버그 출력 시 {@code secretKey}와 {@code clientKey} 평문이 노출되지 않도록
     * {@code [MASKED]}로 치환한 문자열 표현을 반환합니다.
     *
     * @return 민감 인증 키가 마스킹된 문자열
     */
    @Override
    public String toString() {
        return "PgCredentials["
                + "secretKey=[MASKED]"
                + ", clientKey=" + (clientKey != null ? "[MASKED]" : null)
                + ", merchantId=" + merchantId
                + ']';
    }
}
