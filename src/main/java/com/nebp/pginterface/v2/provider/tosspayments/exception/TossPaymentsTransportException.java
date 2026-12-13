package com.nebp.pginterface.v2.provider.tosspayments.exception;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import org.springframework.web.client.RestClientException;

/**
 * 토스페이먼츠 REST API 호출 중 연결·읽기 타임아웃 또는 네트워크 I/O 장애로
 * HTTP 응답을 받지 못했을 때 발생하는 전송 예외입니다.
 *
 * <p>예외 메시지와 원인 예외 검사 시 {@link SensitiveDataMasker}를 적용하여
 * {@code /v1/billing/{billingKey}} 등 민감 경로가 평문으로 노출되지 않도록 차단합니다.
 */
public class TossPaymentsTransportException extends ExternalTransportException {

    /**
     * 작업명과 마스킹된 메시지, 안전한 원인 예외를 담아 토스페이먼츠 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param maskedMessage 민감정보가 마스킹된 예외 메시지
     * @param cause 민감정보가 포함되지 않은 하위 원인 예외(선택)
     */
    public TossPaymentsTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause);
    }

    /**
     * Spring {@link RestClientException}의 메시지에서 민감정보를 마스킹하고 원인 예외 안전성을 검증해
     * {@link TossPaymentsTransportException}을 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param ex 발생한 {@link RestClientException}
     * @return 민감정보가 마스킹된 {@link TossPaymentsTransportException}
     */
    public static TossPaymentsTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "TossPayments transport error during " + operation + ": "
                + SensitiveDataMasker.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        Throwable safeCause = isSafeCause(root) ? root : null;
        return new TossPaymentsTransportException(operation, message, safeCause);
    }

    /**
     * 하위 원인 예외의 메시지가 민감정보 치환 없이 동일한 안전 텍스트인지 검사합니다.
     *
     * @param cause 검사할 원인 예외
     * @return 로그·스택트레이스에 노출해도 안전한 원인 예외이면 {@code true}
     */
    private static boolean isSafeCause(Throwable cause) {
        if (cause == null) {
            return false;
        }
        String causeMessage = cause.getMessage();
        return causeMessage == null || causeMessage.equals(SensitiveDataMasker.maskFreeText(causeMessage));
    }
}
