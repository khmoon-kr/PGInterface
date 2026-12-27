package com.nebp.pginterface.v2.core.exception;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;

/**
 * 외부 REST API 서버와의 네트워크 단절, 연결·응답 타임아웃 등 HTTP 응답을
 * 수신하지 못한 전송 오류 시 민감정보(빌링키 URI 경로 등)가 마스킹된 상태로 발생하는 공통 전송 예외입니다.
 *
 * <p>상위 애플리케이션은 이 예외 수신 시 요청이 외부 서버에 반영되었을 가능성을 고려해
 * 거래 실패로 즉시 확정하지 않고 대사 대상({@code UNKNOWN})으로 처리할 수 있습니다.
 */
public class ExternalTransportException extends RuntimeException {

    private final String operation;

    /**
     * 표준 마스킹 정책({@link SensitiveDataMasker#standard()})으로 예외 메시지와 원인 예외 트리를
     * 검사·정화해 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 클라이언트 작업명(예: {@code confirm}, {@code chargeBilling})
     * @param maskedMessage 마스킹 처리할 오류 메시지
     * @param cause 민감정보 노출 위험이 없는 하위 원인 예외(없거나 민감정보 포함 시 {@code null})
     */
    public ExternalTransportException(String operation, String maskedMessage, Throwable cause) {
        this(operation, maskedMessage, cause, SensitiveDataMasker.standard());
    }

    /**
     * 지정된 {@link SensitiveDataMasker} 정책으로 예외 메시지를 마스킹하고
     * 원인 예외 트리({@code cause}·{@code suppressed})에 민감정보가 있으면 원인을 제거해 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 클라이언트 작업명(예: {@code confirm}, {@code chargeBilling})
     * @param message 마스킹 처리할 원본 또는 사전 마스킹 오류 메시지
     * @param cause 검사할 하위 원인 예외(선택)
     * @param masker 적용할 {@link SensitiveDataMasker} 정책({@code null}이면 {@link SensitiveDataMasker#standard()})
     */
    public ExternalTransportException(
            String operation,
            String message,
            Throwable cause,
            SensitiveDataMasker masker
    ) {
        super(
                effectiveMasker(masker).maskFreeText(message),
                effectiveMasker(masker).sanitizeCause(cause)
        );
        this.operation = operation;
    }

    /**
     * 전송 오류가 발생한 외부 API 호출 작업명을 반환합니다.
     *
     * @return API 작업명 문자열
     */
    public String getOperation() {
        return operation;
    }

    /**
     * 전달된 마스커가 {@code null}인 경우 표준 {@link SensitiveDataMasker#standard()}를 반환합니다.
     *
     * @param masker 검증할 마스커
     * @return 유효한 {@link SensitiveDataMasker}
     */
    private static SensitiveDataMasker effectiveMasker(SensitiveDataMasker masker) {
        return (masker != null) ? masker : SensitiveDataMasker.standard();
    }
}
