package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;

/**
 * 월드페이 WPG 승인 거래의 전액 또는 부분 매입({@code <modify><orderModification><capture>})을
 * 요청하는 레코드입니다.
 *
 * @param merchantCode WPG 가맹점 코드(필수)
 * @param orderCode 매입할 주문 고유 코드(필수)
 * @param amount 매입 금액 정보(필수)
 * @param reference 가맹점 매입 추적 참조 번호(최대 128자, 선택)
 * @param sequenceNumber 다회 부분 매입 시 현재 순번({@code totalCount}와 함께 지정, 선택)
 * @param totalCount 다회 부분 매입 시 전체 예정 횟수({@code sequenceNumber}와 함께 지정, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgCaptureRequest(
        String merchantCode,
        String orderCode,
        WorldpayWpgAmountInfo amount,
        String reference,
        Integer sequenceNumber,
        Integer totalCount
) {

    /**
     * 참조 번호·시퀀스 없이 기본 매입 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 주문 고유 코드
     * @param amount 매입 금액 정보
     * @return 생성된 {@link WorldpayWpgCaptureRequest}
     */
    public static WorldpayWpgCaptureRequest of(
            String merchantCode,
            String orderCode,
            WorldpayWpgAmountInfo amount
    ) {
        return new WorldpayWpgCaptureRequest(merchantCode, orderCode, amount, null, null, null);
    }
}
