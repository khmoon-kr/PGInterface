package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/**
 * 스트라이프 {@code POST /v1/payment_intents/{id}/capture} 수동 매입 요청 본문 레코드입니다.
 *
 * @param amountToCapture 매입할 최소 통화 단위 양수 금액(미지정 시 잔여 승인 금액 전액 매입)
 * @param finalCapture 최종 매입 여부(멀티캡처 사용 시 {@code false}로 지정하면 잔여 승인액을 유지, 선택)
 * @param statementDescriptor 카드 명세서 표시 문구(선택)
 * @param statementDescriptorSuffix 카드 명세서 접미 문구(선택)
 * @param metadata 매입 시점에 갱신·부여할 키-값 메타데이터(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripePaymentIntentCaptureRequest(
        Long amountToCapture,
        Boolean finalCapture,
        String statementDescriptor,
        String statementDescriptorSuffix,
        Map<String, String> metadata
) {

    /**
     * 부분 매입 금액이 지정된 경우 양수 여부를 검증하고 메타데이터를 방어적 복사합니다.
     */
    public StripePaymentIntentCaptureRequest {
        if (amountToCapture != null && amountToCapture <= 0) {
            throw new IllegalArgumentException("amountToCapture must be positive when specified");
        }
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * 잔여 승인 금액 전액을 매입하는 기본 요청을 생성합니다.
     *
     * @return 전액 매입 요청 인스턴스
     */
    public static StripePaymentIntentCaptureRequest full() {
        return new StripePaymentIntentCaptureRequest(null, null, null, null, null);
    }

    /**
     * 지정한 부분 금액만 매입하는 요청을 생성합니다.
     *
     * @param amountToCapture 부분 매입 금액(양수 필수)
     * @param finalCapture 최종 매입 여부(기본 잔여 해제 시 {@code null} 또는 {@code true})
     * @return 부분 매입 요청 인스턴스
     */
    public static StripePaymentIntentCaptureRequest partial(Long amountToCapture, Boolean finalCapture) {
        return new StripePaymentIntentCaptureRequest(amountToCapture, finalCapture, null, null, null);
    }
}
