package com.nebp.pginterface.v2.provider.worldpaywpg;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;

/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML API 연동의 HTTP 헤더·XML 본문 로깅,
 * 오류 메시지 및 전송 예외 전반에 공통 적용할 {@link SensitiveDataMasker} 정책을 정의하는 유틸리티 클래스입니다.
 *
 * <p>코어 표준 마스킹 정책({@code Authorization}, {@code Cookie}, {@code Set-Cookie} 헤더 및
 * {@code <cardNumber>}, {@code <cvc>} 등 기본 태그)에 더해 WPG 전용 민감 XML 태그
 * ({@code <paymentTokenID>}, {@code <encryptedData>}, {@code <payload>}, {@code <paRequest>},
 * {@code <paResponse>}, {@code <cavv>})를 모두 {@code [MASKED]}로 치환합니다.
 */
public final class WorldpayWpgMasking {

    /**
     * WPG 카드·토큰·CSE 암호문·3DS 페이로드 XML 태그 및 쿠키·인증 헤더를 마스킹하는
     * 공유 {@link SensitiveDataMasker} 인스턴스입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withSensitiveFields(
                    "paymentTokenID",
                    "encryptedData",
                    "payload",
                    "paRequest",
                    "paResponse",
                    "cavv"
            );

    /**
     * 상수 제공 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgMasking() {
    }
}
