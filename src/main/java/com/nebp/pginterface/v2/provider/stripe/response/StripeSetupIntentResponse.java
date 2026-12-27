package com.nebp.pginterface.v2.provider.stripe.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.stripe.model.StripeErrorDetail;
import com.nebp.pginterface.v2.provider.stripe.model.StripeNextActionInfo;
import java.util.List;
import java.util.Map;

/**
 * 스트라이프 {@code SetupIntent} 생성·조회 API의 JSON 응답 레코드입니다.
 *
 * <p>{@code clientSecret}({@code seti_..._secret_...})이 로그나 디버그 출력에 노출되지 않도록
 * {@link #toString()}에서 항상 {@code [MASKED]}로 출력합니다.
 *
 * @param id SetupIntent 고유 식별자({@code seti_...})
 * @param object 리소스 타입({@code setup_intent})
 * @param clientSecret 프론트엔드 수단 인증용 클라이언트 시크릿({@link #toString()} 마스킹 대상)
 * @param customer 연결된 고객 식별자({@code cus_...})
 * @param paymentMethod 등록된 결제수단 식별자({@code pm_...})
 * @param status 현재 상태({@code requires_payment_method}, {@code requires_confirmation}, {@code requires_action}, {@code processing}, {@code canceled}, {@code succeeded})
 * @param usage 향후 결제 사용 방식({@code off_session}, {@code on_session})
 * @param description 수단 등록 설명 문자열
 * @param nextAction {@code requires_action} 상태일 때 수행할 3DS·리다이렉트 조치 상세
 * @param lastSetupError 직전 등록 인증 시도에서 발생한 오류 상세
 * @param latestAttempt 가장 최근 SetupAttempt 식별자({@code setatt_...})
 * @param created 생성 시각(Unix epoch 초)
 * @param livemode 라이브 운영 환경 여부
 * @param paymentMethodTypes 허용 결제수단 타입 목록
 * @param metadata 키-값 메타데이터 맵
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeSetupIntentResponse(
        String id,
        String object,
        @JsonProperty("client_secret") String clientSecret,
        String customer,
        @JsonProperty("payment_method") String paymentMethod,
        String status,
        String usage,
        String description,
        @JsonProperty("next_action") StripeNextActionInfo nextAction,
        @JsonProperty("last_setup_error") StripeErrorDetail lastSetupError,
        @JsonProperty("latest_attempt") String latestAttempt,
        Long created,
        Boolean livemode,
        @JsonProperty("payment_method_types") List<String> paymentMethodTypes,
        Map<String, String> metadata
) {

    /**
     * 응답 컬렉션 및 메타데이터 맵을 불변 사본으로 방어적 복사합니다.
     */
    public StripeSetupIntentResponse {
        paymentMethodTypes = (paymentMethodTypes != null) ? List.copyOf(paymentMethodTypes) : null;
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * {@code clientSecret} 평문이 로그나 예외 문자열에 유출되지 않도록 {@code [MASKED]}로 가린 문자열을 반환합니다.
     *
     * @return {@code clientSecret}이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "StripeSetupIntentResponse[id=" + id
                + ", status=" + status
                + ", usage=" + usage
                + ", clientSecret=[MASKED]"
                + ", customer=" + customer
                + ", paymentMethod=" + paymentMethod + "]";
    }
}
