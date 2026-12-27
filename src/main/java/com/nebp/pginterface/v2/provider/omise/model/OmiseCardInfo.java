package com.nebp.pginterface.v2.provider.omise.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 오미세(Omise) 결제({@code Charge}) 및 고객({@code Customer.cards.data[]}) 응답 내부에 중첩되는
 * 마스킹된 카드 메타데이터({@code "object": "card"})를 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입 문자열({@code "card"})
 * @param id 카드 고유 식별자(예: {@code card_...})
 * @param livemode 운영 환경 리소스 여부({@code true}: 운영, {@code false}: 테스트)
 * @param location 현재 카드 리소스 조회 API 경로
 * @param deleted 카드 삭제 여부
 * @param street1 청구지 주소 첫째 줄
 * @param street2 청구지 주소 둘째 줄
 * @param city 청구지 도시명
 * @param state 청구지 주·도
 * @param phoneNumber 카드 소유자 전화번호
 * @param postalCode 청구지 우편번호
 * @param country 카드 발급 또는 청구 국가 2자리 ISO 코드
 * @param financing 카드 자금 유형(예: {@code credit}, {@code debit}, {@code prepaid})
 * @param bank 발급 은행명
 * @param brand 카드 브랜드명(예: {@code Visa}, {@code Mastercard}, {@code JCB})
 * @param fingerprint 동일 카드 식별용 고유 지문 문자열
 * @param firstDigits 카드 BIN 앞 6자리(계정 권한에 따라 선택 반환)
 * @param lastDigits 카드 번호 끝 4자리
 * @param name 카드 소유자명
 * @param expirationMonth 카드 만료 월(1~12)
 * @param expirationYear 카드 만료 연도(4자리)
 * @param securityCodeCheck 보안 코드 사전 검증 통과 여부
 * @param tokenizationMethod 토큰화 방식(예: {@code googlepay}, 일반 카드는 {@code null})
 * @param createdAt 카드 등록 일시(ISO-8601 UTC 문자열)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseCardInfo(
        String object,
        String id,
        Boolean livemode,
        String location,
        Boolean deleted,
        String street1,
        String street2,
        String city,
        String state,
        @JsonProperty("phone_number") String phoneNumber,
        @JsonProperty("postal_code") String postalCode,
        String country,
        String financing,
        String bank,
        String brand,
        String fingerprint,
        @JsonProperty("first_digits") String firstDigits,
        @JsonProperty("last_digits") String lastDigits,
        String name,
        @JsonProperty("expiration_month") Integer expirationMonth,
        @JsonProperty("expiration_year") Integer expirationYear,
        @JsonProperty("security_code_check") Boolean securityCodeCheck,
        @JsonProperty("tokenization_method") String tokenizationMethod,
        @JsonProperty("created_at") String createdAt
) {
}
