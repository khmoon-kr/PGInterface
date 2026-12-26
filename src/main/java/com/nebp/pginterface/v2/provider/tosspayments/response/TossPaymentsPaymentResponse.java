package com.nebp.pginterface.v2.provider.tosspayments.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsCancelDetail;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsCardInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsEasyPayInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsTransferInfo;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 토스페이먼츠 결제 승인, 자동결제 승인, 결제 취소 및 주문 조회 API의 공통 결제 응답을
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param paymentKey PG 거래 고유 키
 * @param orderId 가맹점 주문 번호
 * @param orderName 주문명
 * @param status 결제 상태({@code DONE}, {@code CANCELED}, {@code PARTIAL_CANCELED} 등)
 * @param method 결제수단명
 * @param totalAmount 총 결제 금액
 * @param balanceAmount 취소 가능 잔액
 * @param requestedAt 결제 요청 시각
 * @param approvedAt 결제 승인 시각
 * @param easyPay 간편결제 상세 정보
 * @param transfer 계좌이체 상세 정보
 * @param card 카드 결제 상세 정보
 * @param cancels 취소 이력 목록
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsPaymentResponse(
        String paymentKey,
        String orderId,
        String orderName,
        String status,
        String method,
        Long totalAmount,
        Long balanceAmount,
        OffsetDateTime requestedAt,
        OffsetDateTime approvedAt,
        TossPaymentsEasyPayInfo easyPay,
        TossPaymentsTransferInfo transfer,
        TossPaymentsCardInfo card,
        List<TossPaymentsCancelDetail> cancels
) {

    /**
     * 취소 이력 목록({@code cancels})이 {@code null}이 아닌 경우 불변 리스트로 방어적 복사합니다.
     */
    public TossPaymentsPaymentResponse {
        if (cancels != null) {
            cancels = List.copyOf(cancels);
        }
    }
}
