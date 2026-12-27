package com.nebp.pginterface.v2.provider.omise.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 오미세(Omise) 미매입 승인 거래의 부분·조건부 수동 매입 API({@code POST /charges/{id}/capture})
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * @param captureAmount 부분 매입할 금액(통화 최소 단위 정수, {@code pre_auth} 단건 부분 매입 시 지정)
 * @param subMerchantCountry 하위 가맹점 ISO 3166 2자리 국가 코드(Payfac 환경 시 조건부 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseChargeCaptureRequest(
        @JsonProperty("capture_amount") Long captureAmount,
        @JsonProperty("sub_merchant_country") String subMerchantCountry
) {

    /**
     * 지정된 부분 금액만 수동 매입하는 {@link OmiseChargeCaptureRequest}를 생성합니다.
     *
     * @param captureAmount 부분 매입할 금액(통화 최소 단위 정수)
     * @return 부분 매입 요청 인스턴스
     */
    public static OmiseChargeCaptureRequest partial(Long captureAmount) {
        return new OmiseChargeCaptureRequest(captureAmount, null);
    }
}
