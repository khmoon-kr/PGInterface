package com.nebp.pginterface.v2.provider.tosspayments;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.util.regex.Pattern;

/**
 * 토스페이먼츠 API 연동의 HTTP 로깅, 오류 본문 및 전송 예외 전반에 공통으로 적용할
 * {@link SensitiveDataMasker} 정책을 정의하는 유틸리티 클래스입니다.
 *
 * <p>코어 표준 마스킹 정책에 토스페이먼츠 전용 빌링키 경로 패턴
 * ({@code /v1/billing/{billingKey}}, 발급 경로 {@code /v1/billing/authorizations/...} 제외)을 추가합니다.
 */
public final class TossPaymentsMasking {

    /**
     * 토스페이먼츠 빌링키 경로({@code /v1/billing/[MASKED]}), {@code bankAccountNumber} 및
     * 표준 민감 헤더·JSON/XML 필드를 모두 마스킹하는 공유 {@link SensitiveDataMasker} 인스턴스입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withUriPattern(
                    Pattern.compile("(/v1/billing/)(?!authorizations(?:/|$))([^/?#]+)"),
                    "$1[MASKED]"
            )
            .withSensitiveFields("bankAccountNumber");

    /**
     * 상수 제공 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private TossPaymentsMasking() {
    }
}
