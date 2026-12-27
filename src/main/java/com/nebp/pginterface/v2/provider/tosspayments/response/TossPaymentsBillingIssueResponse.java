package com.nebp.pginterface.v2.provider.tosspayments.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsBillingTransferInfo;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsCardInfo;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 토스페이먼츠 빌링키 발급 API 응답 본문({@code Billing} 객체)을 역직렬화하는 불변 DTO 레코드입니다.
 *
 * <p>{@link #toString()} 호출 시 평문 {@code billingKey}와 {@code cardNumber}는 {@code [MASKED]} 처리됩니다.
 *
 * @param mId 토스페이먼츠 상점 아이디(MID)
 * @param billingKey 발급된 평문 빌링키(저장 전 반드시 암호화 필요)
 * @param customerKey 가맹점 고객 식별자
 * @param method 등록된 결제수단 유형(예: {@code 카드}, {@code 계좌이체})
 * @param authenticatedAt 본인·결제수단 인증 완료 시각
 * @param cardCompany 카드 발급사명(카드 등록 시)
 * @param cardNumber 마스킹된 카드 번호(카드 등록 시)
 * @param card 카드 상세 정보(카드 등록 시)
 * @param transfers 자동결제 등록 계좌 목록(계좌 등록 시)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsBillingIssueResponse(
        String mId,
        String billingKey,
        String customerKey,
        String method,
        OffsetDateTime authenticatedAt,
        String cardCompany,
        String cardNumber,
        TossPaymentsCardInfo card,
        List<TossPaymentsBillingTransferInfo> transfers
) {

    /**
     * 자동결제 등록 계좌 목록({@code transfers})이 {@code null}이 아닌 경우 불변 리스트로 방어적 복사합니다.
     */
    public TossPaymentsBillingIssueResponse {
        if (transfers != null) {
            transfers = List.copyOf(transfers);
        }
    }

    /**
     * 로그 출력 시 {@code billingKey} 및 {@code cardNumber} 필드를 {@code [MASKED]}로 치환한
     * 문자열 표현을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 응답 DTO 문자열
     */
    @Override
    public String toString() {
        return "TossPaymentsBillingIssueResponse["
                + "mId=" + mId
                + ", billingKey=[MASKED]"
                + ", customerKey=" + customerKey
                + ", method=" + method
                + ", authenticatedAt=" + authenticatedAt
                + ", cardCompany=" + cardCompany
                + ", cardNumber=[MASKED]"
                + ", card=" + card
                + ", transfers=" + transfers
                + ']';
    }
}
