package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.stripe.StripeMasking;
import org.springframework.util.StringUtils;

/**
 * 스트라이프 HTTP 오류 본문({@code error}) 및 인텐트의 {@code last_payment_error} /
 * {@code last_setup_error}에 공통으로 사용되는 오류 상세 레코드입니다.
 *
 * @param type 오류 분류({@code card_error}, {@code invalid_request_error}, {@code api_error}, {@code idempotency_error} 등)
 * @param code 프로그래밍 분기용 단축 에러 코드(예: {@code card_declined}, {@code authentication_required})
 * @param declineCode 카드 발급사 세부 거절 사유 코드(예: {@code insufficient_funds}, {@code do_not_honor})
 * @param message 마스킹 처리된 오류 설명 메시지
 * @param param 오류와 연관된 요청 파라미터명(예: {@code payment_method})
 * @param docUrl 스트라이프 공식 에러 코드 가이드 URL
 * @param requestLogUrl 스트라이프 대시보드 요청 로그 URL
 * @param charge 실패한 Charge 식별자({@code ch_...}, 선택)
 * @param paymentIntent 오류와 연관된 PaymentIntent 요약 정보(선택)
 * @param setupIntent 오류와 연관된 SetupIntent 요약 정보(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeErrorDetail(
        String type,
        String code,
        @JsonProperty("decline_code") String declineCode,
        String message,
        String param,
        @JsonProperty("doc_url") String docUrl,
        @JsonProperty("request_log_url") String requestLogUrl,
        String charge,
        @JsonProperty("payment_intent") StripeEmbeddedIntentInfo paymentIntent,
        @JsonProperty("setup_intent") StripeEmbeddedIntentInfo setupIntent
) {

    /**
     * 오류 메시지에 시크릿 키나 클라이언트 시크릿이 에코되더라도 역직렬화 즉시 마스킹합니다.
     */
    public StripeErrorDetail {
        if (StringUtils.hasText(message)) {
            message = StripeMasking.MASKER.maskFreeText(message);
        }
    }
}
