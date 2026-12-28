package com.nebp.pginterface.v2.provider.paypal.exception;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.provider.paypal.PayPalMasking;

/**
 * 페이팔(PayPal) API 호출 중 연결 실패, 읽기 타임아웃, 네트워크 단절 등 HTTP 응답을 정상 수신하지 못한
 * 전송 계층 장애를 표현하는 예외 클래스입니다.
 *
 * <p>{@link PayPalMasking#MASKER}를 통해 예외 메시지 내 Vault 토큰 경로·액세스 토큰·민감 필드를 마스킹하고,
 * 하위 원인 예외 트리({@code cause}·{@code suppressed})에 민감정보가 포함된 경우 원인 예외 첨부를 차단합니다.
 */
public class PayPalTransportException extends ExternalTransportException {

    /**
     * 수행 중이던 API 작업명과 원본 전송 예외로부터 마스킹된 페이팔 전송 예외를 생성합니다.
     *
     * @param operation 수행 중이던 클라이언트 메서드 작업명(예: {@code captureOrder})
     * @param cause 원본 네트워크·타임아웃 예외
     */
    public PayPalTransportException(String operation, Throwable cause) {
        super(
                operation,
                "PayPal transport error during " + operation + ": "
                        + (cause != null ? cause.getMessage() : "unknown"),
                cause,
                PayPalMasking.MASKER
        );
    }

    /**
     * 지정된 작업명과 원본 예외로부터 {@link PayPalTransportException}을 생성하는 정적 팩토리 메서드입니다.
     *
     * @param operation 수행 중이던 클라이언트 메서드 작업명
     * @param cause 원본 전송 예외
     * @return 마스킹 정책이 적용된 {@link PayPalTransportException}
     */
    public static PayPalTransportException from(String operation, Throwable cause) {
        return new PayPalTransportException(operation, cause);
    }
}
