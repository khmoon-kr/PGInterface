package com.nebp.pginterface.v2.provider.stripe.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.stripe.model.StripeBillingDetailsInfo;
import com.nebp.pginterface.v2.provider.stripe.model.StripeCardDetail;
import java.util.Map;

/**
 * 스트라이프 {@code PaymentMethod} 조회·연결(Attach)·분리(Detach) API의 공통 JSON 응답 레코드입니다.
 *
 * @param id 결제수단 고유 식별자({@code pm_...})
 * @param object 리소스 타입({@code payment_method})
 * @param type 결제수단 유형(예: {@code card})
 * @param customer 연결된 고객 식별자({@code cus_...}, 분리된 경우 {@code null})
 * @param billingDetails 청구인 성명·이메일·주소 정보
 * @param card 비민감 카드 브랜드·만료일·끝 4자리 상세({@code type=card}일 때 포함)
 * @param created 생성 시각(Unix epoch 초)
 * @param livemode 라이브 운영 환경 여부
 * @param metadata 키-값 메타데이터 맵
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripePaymentMethodResponse(
        String id,
        String object,
        String type,
        String customer,
        @JsonProperty("billing_details") StripeBillingDetailsInfo billingDetails,
        StripeCardDetail card,
        Long created,
        Boolean livemode,
        Map<String, String> metadata
) {

    /**
     * 메타데이터 맵을 불변 사본으로 방어적 복사합니다.
     */
    public StripePaymentMethodResponse {
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }
}
