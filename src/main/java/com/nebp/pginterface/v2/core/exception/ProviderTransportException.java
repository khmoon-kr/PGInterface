package com.nebp.pginterface.v2.core.exception;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;

/**
 * 외부 공급사({@code v2.provider.*}) 서버와의 네트워크 단절, 연결·응답 타임아웃 등 HTTP 응답을
 * 수신하지 못한 전송 오류 시 민감정보(빌링키 URI 경로 등)가 마스킹된 상태로 발생하는 공통 전송 예외입니다.
 *
 * <p>상위 애플리케이션은 이 예외 수신 시 요청이 공급사 서버에 반영되었을 가능성을 고려해
 * 거래 실패로 즉시 확정하지 않고 대사 대상({@code UNKNOWN})으로 처리할 수 있습니다.
 */
public class ProviderTransportException extends RuntimeException {

    private final String operation;

    /**
     * 전송 오류가 발생한 API 작업명과 마스킹된 예외 메시지·원인 예외를 담아 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 클라이언트 작업명(예: {@code confirm}, {@code chargeBilling})
     * @param maskedMessage 마스킹 처리할 오류 메시지
     * @param cause 민감정보 노출 위험이 없는 하위 원인 예외(없거나 민감정보 포함 시 {@code null})
     */
    public ProviderTransportException(String operation, String maskedMessage, Throwable cause) {
        super(SensitiveDataMasker.maskFreeText(maskedMessage), cause);
        this.operation = operation;
    }

    /**
     * 전송 오류가 발생한 클라이언트 API 작업명을 반환합니다.
     *
     * @return API 작업명 문자열
     */
    public String getOperation() {
        return operation;
    }
}
