package com.nebp.pginterface.v2.provider.paypal;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.util.regex.Pattern;

/**
 * 페이팔(PayPal) HTTP 통신 로그, 오류 본문 파서 및 전송 장애 예외 메시지에 공통 적용되는
 * 민감정보 마스킹 정책 상수를 보유한 유틸리티 클래스입니다.
 *
 * <p>{@code Authorization} 헤더(Basic/Bearer), {@code PayPal-Auth-Assertion} JWT 헤더,
 * Vault 영구 결제수단 토큰 경로({@code /v3/vault/payment-tokens/{id}}), OAuth2/SDK v6 {@code access_token},
 * 카드 번호·보안코드·암호그램, {@code vault_id} 및 구매자 이메일·전화번호 필드가 로그 및 원인 예외 트리에
 * 평문으로 노출되지 않도록 차단합니다.
 */
public final class PayPalMasking {

    private static final Pattern VAULT_PAYMENT_TOKEN_PATH_PATTERN = Pattern.compile(
            "(/v3/vault/payment-tokens/)([^/?#\\s\"']+)"
    );

    private static final Pattern FREE_TEXT_SECRET_KV_PATTERN = Pattern.compile(
            "(?i)\\b(access_token|refresh_token|id_token|vault_id|PayPal-Auth-Assertion)(\\s*[:=]\\s*)([^&\\s,;\"']+)"
    );

    /**
     * 페이팔 전용 민감 헤더, Vault 토큰 URI 경로, 자유 텍스트 키-값 및 JSON·Form·쿼리 마스킹 정책 인스턴스입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withUriPattern(VAULT_PAYMENT_TOKEN_PATH_PATTERN, "$1[MASKED]")
            .withUriPattern(FREE_TEXT_SECRET_KV_PATTERN, "$1$2[MASKED]")
            .withSensitiveHeaders("paypal-auth-assertion")
            .withSensitiveFields(
                    "access_token",
                    "refresh_token",
                    "id_token",
                    "nonce",
                    "number",
                    "security_code",
                    "cryptogram",
                    "vault_id",
                    "email_address",
                    "national_number",
                    "phone_number",
                    "iban"
            );

    /**
     * 상수 홀더 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private PayPalMasking() {
    }
}
