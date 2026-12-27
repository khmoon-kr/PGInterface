package com.nebp.pginterface.v2.provider.worldpaywpg.exception;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.WorldpayWpgMasking;
import org.springframework.web.client.RestClientException;

/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML API 호출 중 타임아웃·네트워크 I/O 장애 또는
 * 비정상 XML 스트림 손상으로 응답을 처리하지 못했을 때 발생하는 전송 예외입니다.
 *
 * <p>예외 메시지와 원인 예외 트리({@code cause}·{@code suppressed}) 검사 시
 * {@link WorldpayWpgMasking#MASKER}를 적용하여 카드·토큰·3DS XML 태그가 평문 노출되지 않도록 차단합니다.
 */
public class WorldpayWpgTransportException extends ExternalTransportException {

    /**
     * 작업명과 마스킹할 메시지, 검사할 원인 예외를 담아 월드페이 WPG 전송 예외를 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param maskedMessage {@link WorldpayWpgMasking#MASKER}로 마스킹할 예외 메시지
     * @param cause 민감정보 노출 여부가 재귀 검사될 하위 원인 예외(선택)
     */
    public WorldpayWpgTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause, WorldpayWpgMasking.MASKER);
    }

    /**
     * Spring {@link RestClientException}의 메시지에서 민감정보를 마스킹하고 원인 예외 트리의 안전성을
     * {@link WorldpayWpgMasking#MASKER}로 검증해 {@link WorldpayWpgTransportException}을 생성합니다.
     *
     * @param operation 오류가 발생한 API 작업명
     * @param ex 발생한 {@link RestClientException}
     * @return 민감정보가 마스킹된 {@link WorldpayWpgTransportException}
     */
    public static WorldpayWpgTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "WorldpayWpg transport error during " + operation + ": "
                + WorldpayWpgMasking.MASKER.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        return new WorldpayWpgTransportException(operation, message, root);
    }
}
