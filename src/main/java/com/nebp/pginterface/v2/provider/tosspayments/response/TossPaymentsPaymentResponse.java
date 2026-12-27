package com.nebp.pginterface.v2.provider.tosspayments.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsCancelDetail;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsCardInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsDiscountInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsEasyPayInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsFailureInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsReceiptInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsTransferInfo;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 토스페이먼츠 결제 승인, 자동결제 승인, 결제 취소 및 단건 조회({@code paymentKey}·{@code orderId}) API의
 * 공통 결제 응답({@code Payment} 객체)을 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param version Payment 객체 응답 버전(예: {@code 2024-06-01})
 * @param paymentKey PG 거래 고유 키
 * @param type 결제 유형({@code NORMAL}, {@code BILLING}, {@code BRANDPAY})
 * @param orderId 가맹점 주문 번호
 * @param orderName 주문명
 * @param mId 토스페이먼츠 상점 아이디(MID)
 * @param currency 결제 통화 코드(예: {@code KRW})
 * @param method 결제수단명({@code 카드}, {@code 간편결제}, {@code 계좌이체} 등)
 * @param status 결제 처리 상태({@code DONE}, {@code CANCELED}, {@code PARTIAL_CANCELED}, {@code ABORTED} 등)
 * @param totalAmount 총 결제 금액
 * @param balanceAmount 취소 가능 잔액
 * @param suppliedAmount 공급가액
 * @param vat 부가세
 * @param taxFreeAmount 결제 금액 중 면세 금액
 * @param taxExemptionAmount 결제 금액 중 과세 제외 금액
 * @param isPartialCancelable 부분 취소 가능 여부
 * @param country 결제 국가 두 자리 코드(예: {@code KR})
 * @param lastTransactionKey 마지막 거래의 키값
 * @param requestedAt 결제 요청 시각
 * @param approvedAt 결제 승인 시각
 * @param easyPay 간편결제 상세 정보
 * @param transfer 계좌이체 상세 정보
 * @param card 카드 결제 상세 정보
 * @param discount 카드·퀵계좌이체 즉시 할인 프로모션 정보
 * @param receipt 발행된 매출전표·영수증 URL 정보
 * @param failure 결제 실패 정보(실패 건 조회 시)
 * @param metadata 결제 요청 시 추가한 커스텀 메타데이터 키-값 맵
 * @param cancels 결제 취소 이력 목록
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsPaymentResponse(
        String version,
        String paymentKey,
        String type,
        String orderId,
        String orderName,
        String mId,
        String currency,
        String method,
        String status,
        Long totalAmount,
        Long balanceAmount,
        Long suppliedAmount,
        Long vat,
        Long taxFreeAmount,
        Long taxExemptionAmount,
        Boolean isPartialCancelable,
        String country,
        String lastTransactionKey,
        OffsetDateTime requestedAt,
        OffsetDateTime approvedAt,
        TossPaymentsEasyPayInfo easyPay,
        TossPaymentsTransferInfo transfer,
        TossPaymentsCardInfo card,
        TossPaymentsDiscountInfo discount,
        TossPaymentsReceiptInfo receipt,
        TossPaymentsFailureInfo failure,
        Map<String, String> metadata,
        List<TossPaymentsCancelDetail> cancels
) {

    /**
     * 메타데이터 맵({@code metadata})과 취소 이력 목록({@code cancels})이 {@code null}이 아닌 경우
     * 각각 수정 불가능한 불변 컬렉션으로 방어적 복사합니다.
     */
    public TossPaymentsPaymentResponse {
        if (metadata != null) {
            metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
        }
        if (cancels != null) {
            cancels = List.copyOf(cancels);
        }
    }
}
