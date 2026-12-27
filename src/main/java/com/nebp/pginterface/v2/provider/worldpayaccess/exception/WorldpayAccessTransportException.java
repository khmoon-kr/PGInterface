package com.nebp.pginterface.v2.provider.worldpayaccess.exception;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking;
import org.springframework.web.client.RestClientException;

/**
 * 월드페이 엑세스(Worldpay Access) API 호출 중 연결·읽기 타임아웃 또는 네트워크 I/O 장애로
 * HTTP 응답을 받지 못했을 때 발생하는 전송 예외입니다.
 *
 * <p>예외 메시지와 원인 예외 트리({@code cause}·{@code suppressed}) 검사 시
 * {@link WorldpayAccessMasking#MASKER}를 적용해 HATEOAS {@code /api/payments/{linkData}} 경로 및
 * 카드·토큰·3DS 민감 데이터가 평문으로 노출되지 않도록 차단합니다.
 */
public class WorldpayAccessTransportException extends ExternalTransportException {

    /**
     * 작업명과 마스킹할 메시지, 검사할 원인 예외를 담아 월드페이 엑세스 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param maskedMessage {@link WorldpayAccessMasking#MASKER}로 마스킹할 예외 메시지
     * @param cause 민감정보 노출 여부가 재귀 검사될 하위 원인 예외(선택)
     */
    public WorldpayAccessTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause, WorldpayAccessMasking.MASKER);
    }

    /**
     * Spring {@link RestClientException}의 메시지에서 민감정보를 마스킹하고 원인 예외 트리의 안전성을
     * {@link WorldpayAccessMasking#MASKER}로 검증해 {@link WorldpayAccessTransportException}을 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param ex 발생한 {@link RestClientException}
     * @return 민감정보가 마스킹된 {@link WorldpayAccessTransportException}
     */
    public static WorldpayAccessTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "WorldpayAccess transport error during " + operation + ": "
                + WorldpayAccessMasking.MASKER.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        return new WorldpayAccessTransportException(operation, message, root);
    }
}
