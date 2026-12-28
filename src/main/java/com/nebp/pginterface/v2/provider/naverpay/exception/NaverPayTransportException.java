package com.nebp.pginterface.v2.provider.naverpay.exception;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.provider.naverpay.NaverPayMasking;
import org.springframework.web.client.RestClientException;

/**
 * 네이버페이(Naver Pay) API 호출 중 연결·읽기 타임아웃 또는 네트워크 단절로 HTTP 응답을 수신하지 못했을 때
 * 발생하는 전송 예외입니다.
 *
 * <p>상위 애플리케이션은 승인·취소 호출에서 본 예외가 발생하면 즉시 실패 확정하지 않고 미확정({@code UNKNOWN})
 * 상태로 적재한 뒤 네이버페이 권장 기준(최소 180초 이후) 결제 내역 조회 API로 거래 대사를 수행해야 합니다.
 */
public class NaverPayTransportException extends ExternalTransportException {

    /**
     * 작업명과 마스킹할 메시지, 안전성 검사를 거칠 원인 예외를 담아 네이버페이 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param maskedMessage {@link NaverPayMasking#MASKER}로 마스킹할 예외 메시지
     * @param cause 민감정보 노출 여부가 재귀 검사될 하위 원인 예외(선택)
     */
    public NaverPayTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause, NaverPayMasking.MASKER);
    }

    /**
     * Spring {@link RestClientException}의 메시지에서 민감정보를 마스킹하고 원인 예외 트리의 안전성을
     * {@link NaverPayMasking#MASKER}로 검증해 {@link NaverPayTransportException}을 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param ex 발생한 {@link RestClientException}
     * @return 민감정보가 마스킹된 {@link NaverPayTransportException}
     */
    public static NaverPayTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "NaverPay transport error during " + operation + ": "
                + NaverPayMasking.MASKER.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        return new NaverPayTransportException(operation, message, root);
    }
}
