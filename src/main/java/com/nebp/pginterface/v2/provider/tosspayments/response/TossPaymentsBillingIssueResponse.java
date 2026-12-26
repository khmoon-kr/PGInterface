package com.nebp.pginterface.v2.provider.tosspayments.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsCardInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsTransferInfo;
import java.time.OffsetDateTime;

/**
 * 토스페이먼츠 빌링키 발급 API 응답 본문을 역직렬화하는 불변 DTO 레코드입니다.
 *
 * <p>{@link #toString()} 호출 시 평문 {@code billingKey}는 {@code [MASKED]} 처리됩니다.
 *
 * @param billingKey 발급된 평문 빌링키(저장 전 반드시 암호화 필요)
 * @param customerKey 가맹점 고객 식별자
 * @param method 등록된 결제수단 유형(예: {@code 계좌이체}, {@code 카드})
 * @param authenticatedAt 본인·결제수단 인증 완료 시각
 * @param transfer 계좌이체 상세 정보(계좌 등록 시)
 * @param card 카드 상세 정보(카드 등록 시)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsBillingIssueResponse(
        String billingKey,
        String customerKey,
        String method,
        OffsetDateTime authenticatedAt,
        TossPaymentsTransferInfo transfer,
        TossPaymentsCardInfo card
) {

    /**
     * 로그 출력 시 {@code billingKey} 민감정보를 {@code [MASKED]}로 치환한 문자열 표현을 반환합니다.
     *
     * @return 빌링키가 마스킹된 응답 DTO 문자열
     */
    @Override
    public String toString() {
        return "TossPaymentsBillingIssueResponse["
                + "billingKey=[MASKED]"
                + ", customerKey=" + customerKey
                + ", method=" + method
                + ", authenticatedAt=" + authenticatedAt
                + ", transfer=" + transfer
                + ", card=" + card
                + ']';
    }
}
