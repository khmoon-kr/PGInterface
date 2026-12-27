package com.nebp.pginterface.v2.provider.tosspayments.exception;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.provider.tosspayments.TossPaymentsMasking;
import org.springframework.web.client.RestClientException;

/**
 * 토스페이먼츠 REST API 호출 중 연결·읽기 타임아웃 또는 네트워크 I/O 장애로
 * HTTP 응답을 받지 못했을 때 발생하는 전송 예외입니다.
 *
 * <p>예외 메시지와 원인 예외 트리 검사 시 {@link TossPaymentsMasking#MASKER}를 적용하여
 * {@code /v1/billing/{billingKey}} 등 민감 경로가 평문으로 노출되지 않도록 차단합니다.
 */
public class TossPaymentsTransportException extends ExternalTransportException {

    /**
     * 작업명과 마스킹할 메시지, 검사할 원인 예외를 담아 토스페이먼츠 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param maskedMessage {@link TossPaymentsMasking#MASKER}로 마스킹할 예외 메시지
     * @param cause 민감정보 노출 여부가 재귀 검사될 하위 원인 예외(선택)
     */
    public TossPaymentsTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause, TossPaymentsMasking.MASKER);
    }

    /**
     * Spring {@link RestClientException}의 메시지에서 민감정보를 마스킹하고 원인 예외 트리의 안전성을
     * {@link TossPaymentsMasking#MASKER}로 검증해 {@link TossPaymentsTransportException}을 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param ex 발생한 {@link RestClientException}
     * @return 민감정보가 마스킹된 {@link TossPaymentsTransportException}
     */
    public static TossPaymentsTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "TossPayments transport error during " + operation + ": "
                + TossPaymentsMasking.MASKER.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        return new TossPaymentsTransportException(operation, message, root);
    }
}
