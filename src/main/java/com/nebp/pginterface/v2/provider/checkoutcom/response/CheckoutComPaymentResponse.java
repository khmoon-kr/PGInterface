package com.nebp.pginterface.v2.provider.checkoutcom.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBalancesInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComLinkInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComPaymentActionInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComPaymentSourceInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComProcessingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComRiskInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComThreeDsResultInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) Unified Payments 승인 요청({@code POST /payments}) 및
 * 결제 단건 조회({@code GET /payments/{id}}) API의 응답 본문을 표현하는 불변 레코드입니다.
 *
 * @param id 결제 고유 식별자(예: {@code pay_...})
 * @param actionId 승인 액션 식별자(예: {@code act_...})
 * @param requestedOn 결제 최초 요청 일시(ISO-8601 UTC, 조회 응답)
 * @param processedOn 승인 처리 일시(ISO-8601 UTC, 승인 응답)
 * @param amount 결제 금액(통화 최소 단위 정수)
 * @param currency ISO 4217 3자리 통화 코드
 * @param paymentType 결제 유형(예: {@code Regular}, {@code Recurring}, {@code Unscheduled})
 * @param reference 가맹점 주문 참조 번호
 * @param description 결제 설명
 * @param approved 승인 성공 여부({@code 201} 승인 시 {@code true}, {@code 202} 비동기 대기 시 {@code null} 가능)
 * @param status 결제 상태(예: {@code Authorized}, {@code Pending}, {@code Captured}, {@code Declined}, {@code Voided}, {@code Refunded})
 * @param authCode 발급사 승인 번호
 * @param responseCode 5자리 응답 코드(예: {@code 10000})
 * @param responseSummary 응답 요약 문자열(예: {@code Approved})
 * @param threeDs 3D Secure 인증 결과 정보
 * @param risk 사기 탐지 결과 정보
 * @param source 결제 수단 메타데이터(저장된 {@code src_...} 식별자 및 마스킹된 카드 정보 포함)
 * @param customer 고객 정보
 * @param balances 승인·취소·매입·환불 잔액 요약(조회 응답)
 * @param processing 매입사 RRN·트랜잭션 ID 및 네트워크 토큰 처리 결과
 * @param eci 전자상거래 지시자(ECI)
 * @param schemeId 카드 브랜드 스킴 트랜잭션 ID(후속 MIT 재결제 참조용)
 * @param actions 요약 액션 목록(선택)
 * @param metadata 사용자 정의 메타데이터 맵(선택)
 * @param links HAL 리소스·액션 링크 맵({@code self}, {@code redirect}, {@code actions}, {@code capture}, {@code void}, {@code refund})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CheckoutComPaymentResponse(
        String id,
        @JsonProperty("action_id") String actionId,
        @JsonProperty("requested_on") String requestedOn,
        @JsonProperty("processed_on") String processedOn,
        Long amount,
        String currency,
        @JsonProperty("payment_type") String paymentType,
        String reference,
        String description,
        Boolean approved,
        String status,
        @JsonProperty("auth_code") String authCode,
        @JsonProperty("response_code") String responseCode,
        @JsonProperty("response_summary") String responseSummary,
        @JsonProperty("3ds") CheckoutComThreeDsResultInfo threeDs,
        CheckoutComRiskInfo risk,
        CheckoutComPaymentSourceInfo source,
        CheckoutComCustomerInfo customer,
        CheckoutComBalancesInfo balances,
        CheckoutComProcessingInfo processing,
        String eci,
        @JsonProperty("scheme_id") String schemeId,
        List<CheckoutComPaymentActionInfo> actions,
        Map<String, Object> metadata,
        @JsonProperty("_links") @JsonAlias("links") Map<String, CheckoutComLinkInfo> links
) {

    /**
     * 컬렉션 및 맵 필드가 {@code null}이 아닐 때 수정 불가능한 사본으로 방어적 복사를 수행합니다.
     */
    public CheckoutComPaymentResponse {
        actions = (actions != null) ? List.copyOf(actions) : null;
        metadata = copyMap(metadata);
        links = copyMap(links);
    }

    /**
     * 지정된 관계명(예: {@code "redirect"}, {@code "self"}, {@code "capture"})의 링크 URL을 조회합니다.
     *
     * @param relation 조회할 HAL 링크 관계명
     * @return 링크 {@code href} 문자열(없으면 {@code null})
     */
    public String linkHref(String relation) {
        if (links == null || relation == null) {
            return null;
        }
        CheckoutComLinkInfo info = links.get(relation);
        return (info != null) ? info.href() : null;
    }

    /**
     * 맵이 {@code null}이 아니면 읽기 전용 {@link LinkedHashMap} 사본을 반환합니다.
     *
     * @param source 원본 맵
     * @param <K> 키 타입
     * @param <V> 값 타입
     * @return 읽기 전용 맵 사본(원본이 {@code null}이면 {@code null})
     */
    private static <K, V> Map<K, V> copyMap(Map<K, V> source) {
        return (source != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(source)) : null;
    }
}
