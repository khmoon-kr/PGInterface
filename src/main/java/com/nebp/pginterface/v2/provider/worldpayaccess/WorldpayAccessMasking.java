package com.nebp.pginterface.v2.provider.worldpayaccess;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.util.regex.Pattern;

/**
 * 월드페이 엑세스(Worldpay Access) API 연동의 HTTP 로깅, 오류 본문 및 전송 예외 전반에 공통 적용할
 * {@link SensitiveDataMasker} 정책을 정의하는 유틸리티 클래스입니다.
 *
 * <p>코어 표준 마스킹 정책에 더해 HATEOAS 암호화 링크 데이터 경로
 * ({@code /api/payments/{linkData}}, {@code /tokens/{tokenData}}, {@code /sessions/{sessionData}})와
 * 3DS·토큰·세션 민감 JSON 필드({@code href}, {@code sessionHref}, {@code tokenId}, {@code jwt},
 * {@code payload}, {@code cryptogram})를 모두 마스킹합니다.
 */
public final class WorldpayAccessMasking {

    /**
     * 월드페이 엑세스 HATEOAS 암호화 경로와 카드·토큰·3DS JWT/Payload 필드를 마스킹하는
     * 공유 {@link SensitiveDataMasker} 인스턴스입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withUriPattern(
                    Pattern.compile("(/api/payments/)([^/?#\"\\s]+)"),
                    "$1[MASKED]"
            )
            .withUriPattern(
                    Pattern.compile("(/tokens/)([^/?#\"\\s]+)"),
                    "$1[MASKED]"
            )
            .withUriPattern(
                    Pattern.compile("(/sessions/)([^/?#\"\\s]+)"),
                    "$1[MASKED]"
            )
            .withSensitiveFields(
                    "href",
                    "sessionHref",
                    "tokenId",
                    "jwt",
                    "payload",
                    "cryptogram"
            );

    /**
     * 상수 제공 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayAccessMasking() {
    }
}
