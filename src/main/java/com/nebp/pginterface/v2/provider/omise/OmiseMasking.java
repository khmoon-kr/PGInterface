package com.nebp.pginterface.v2.provider.omise;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.util.regex.Pattern;

/**
 * 오미세(Omise) API 요청·응답 로그, 오류 본문 및 전송 예외 메시지에서
 * 시크릿 키({@code skey_...}), 일회용 카드 토큰({@code tokn_...}), 카드 번호({@code number}) 및
 * 보안 코드({@code security_code})가 평문으로 노출되지 않도록 차단하는 전용 마스킹 정책 홀더입니다.
 */
public final class OmiseMasking {

    private static final Pattern SECRET_KEY_PATTERN =
            Pattern.compile("\\bskey_(?:test|live)_[A-Za-z0-9]+\\b");

    private static final Pattern CARD_TOKEN_PATTERN =
            Pattern.compile("\\btokn_(?:test|live)_[A-Za-z0-9]+\\b");

    /**
     * 코어 표준 마스커에 오미세 시크릿 키·일회용 카드 토큰 패턴 및 카드 민감 필드를 확장한 불변 마스커입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withUriPattern(SECRET_KEY_PATTERN, "skey_[MASKED]")
            .withUriPattern(CARD_TOKEN_PATTERN, "tokn_[MASKED]")
            .withSensitiveFields("card", "number", "security_code");

    /**
     * 상수 홀더 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private OmiseMasking() {
    }
}
