package com.nebp.pginterface.v2.provider.omise.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.omise.model.OmisePlatformFeeInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 오미세(Omise) 카드 결제 생성·승인 API({@code POST /charges})의 요청 본문을 표현하는
 * 불변 레코드입니다.
 *
 * <p>일회용 카드 토큰({@code card = "tokn_..."}), 저장 고객 기본 카드({@code customer = "cust_..."}),
 * 저장 고객 특정 카드({@code customer = "cust_...", card = "card_..."}) 결제를 모두 지원하며,
 * 일회용 카드 토큰이 포함될 수 있는 {@code card} 필드는 {@link #toString()}에서 {@code [MASKED]}로 출력합니다.
 *
 * @param amount 결제 요청 금액(통화 최소 단위 정수, 카드 검증 시 {@code 0} 가능, 필수)
 * @param currency ISO 4217 3자리 통화 코드(예: {@code THB}, {@code JPY}, {@code SGD}, 필수)
 * @param card 미사용 일회용 카드 토큰({@code tokn_...}) 또는 고객 소유 저장 카드 식별자({@code card_...}, {@link #toString()}에서 마스킹)
 * @param customer 저장 카드 과금 대상 고객 식별자(예: {@code cust_...}, 선택/조건부 필수)
 * @param capture 즉시 자동 매입 여부(기본값 {@code true}, 수동 매입 대기 시 {@code false})
 * @param authorizationType 승인 유형({@code pre_auth} 또는 {@code final_auth}, 선택)
 * @param returnUri 3D Secure 인증 완료 후 고객이 복귀할 URL(3DS 활성화 계정 시 조건부 필수)
 * @param description 결제 설명(사기 탐지 정확도 향상을 위해 권장, 선택)
 * @param ip 고객 클라이언트 IP 주소(IPv4/IPv6, 선택)
 * @param refId 오미세 중복 과금 방지용 계정 내 고유 멱등 참조 ID(선택)
 * @param expiresAt 결제 만료 예정 일시(ISO-8601 UTC 문자열, 선택)
 * @param zeroInterestInstallments 무이자 할부 수수료 가맹점 부담 여부(선택)
 * @param platformFee 플랫폼 수수료 설정(선택)
 * @param webhookEndpoints 이벤트 알림을 수신할 커스텀 HTTPS 웹훅 URL 목록(최대 2개, 선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseChargeCreateRequest(
        Long amount,
        String currency,
        String card,
        String customer,
        Boolean capture,
        @JsonProperty("authorization_type") String authorizationType,
        @JsonProperty("return_uri") String returnUri,
        String description,
        String ip,
        @JsonProperty("ref_id") String refId,
        @JsonProperty("expires_at") String expiresAt,
        @JsonProperty("zero_interest_installments") Boolean zeroInterestInstallments,
        @JsonProperty("platform_fee") OmisePlatformFeeInfo platformFee,
        @JsonProperty("webhook_endpoints") List<String> webhookEndpoints,
        Map<String, Object> metadata
) {

    /**
     * 웹훅 엔드포인트 리스트 및 메타데이터 맵이 {@code null}이 아닐 때 방어적 복사를 수행합니다.
     */
    public OmiseChargeCreateRequest {
        webhookEndpoints = (webhookEndpoints != null) ? List.copyOf(webhookEndpoints) : null;
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 일회용 카드 토큰({@code tokn_...})으로 단건 카드 결제를 요청하는 DTO를 생성합니다.
     *
     * @param amount 결제 금액(통화 최소 단위 정수)
     * @param currency ISO 4217 통화 코드
     * @param cardToken 일회용 카드 토큰({@code tokn_...})
     * @param capture 즉시 자동 매입 여부
     * @param returnUri 3DS 인증 복귀 URL(선택)
     * @param refId 멱등 참조 ID(선택)
     * @return {@link OmiseChargeCreateRequest} 인스턴스
     */
    public static OmiseChargeCreateRequest ofToken(
            Long amount,
            String currency,
            String cardToken,
            Boolean capture,
            String returnUri,
            String refId
    ) {
        return new OmiseChargeCreateRequest(
                amount, currency, cardToken, null, capture, null, returnUri,
                null, null, refId, null, null, null, null, null
        );
    }

    /**
     * 고객({@code cust_...})과 특정 저장 카드({@code card_...}, 생략 시 기본 카드)로 빌링 과금을 요청하는 DTO를 생성합니다.
     *
     * @param amount 결제 금액(통화 최소 단위 정수)
     * @param currency ISO 4217 통화 코드
     * @param customerId 오미세 고객 식별자({@code cust_...})
     * @param savedCardId 과금할 저장 카드 식별자({@code card_...}, {@code null}이면 고객의 {@code default_card} 사용)
     * @param capture 즉시 자동 매입 여부
     * @param refId 멱등 참조 ID(선택)
     * @return {@link OmiseChargeCreateRequest} 인스턴스
     */
    public static OmiseChargeCreateRequest ofCustomerCard(
            Long amount,
            String currency,
            String customerId,
            String savedCardId,
            Boolean capture,
            String refId
    ) {
        return new OmiseChargeCreateRequest(
                amount, currency, savedCardId, customerId, capture, null, null,
                null, null, refId, null, null, null, null, null
        );
    }

    /**
     * 로그나 디버그 출력 시 일회용 토큰이 담길 수 있는 {@code card} 필드를 마스킹합니다.
     *
     * @return 민감 카드 토큰이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "OmiseChargeCreateRequest[amount=" + amount
                + ", currency=" + currency
                + ", card=" + (card != null ? "[MASKED]" : "null")
                + ", customer=" + customer
                + ", capture=" + capture
                + ", authorizationType=" + authorizationType
                + ", returnUri=" + returnUri
                + ", refId=" + refId + "]";
    }
}
