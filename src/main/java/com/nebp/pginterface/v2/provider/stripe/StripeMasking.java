package com.nebp.pginterface.v2.provider.stripe;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.util.regex.Pattern;

/**
 * 스트라이프(Stripe) API 요청·응답 로그, 오류 본문 및 전송 예외 메시지에서
 * 시크릿·제한 키({@code sk_...}, {@code rk_...}), 인텐트 클라이언트 시크릿({@code pi_..._secret_...},
 * {@code seti_..._secret_...}), 카드 번호({@code number}) 및 계좌 식별 정보({@code routing_number},
 * {@code iban})가 평문으로 노출되지 않도록 차단하는 전용 마스킹 정책 홀더입니다.
 */
public final class StripeMasking {

    private static final Pattern API_SECRET_KEY_PATTERN =
            Pattern.compile("\\b(sk|rk)_(?:test|live)_[A-Za-z0-9]+\\b");

    private static final Pattern CLIENT_SECRET_TOKEN_PATTERN =
            Pattern.compile("\\b(pi|seti)_[A-Za-z0-9]+_secret_[A-Za-z0-9]+\\b");

    /**
     * 코어 표준 마스커에 스트라이프 시크릿 키·클라이언트 시크릿 토큰 패턴 및 카드·계좌 민감 필드를 확장한 불변 마스커입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withUriPattern(API_SECRET_KEY_PATTERN, "$1_[MASKED]")
            .withUriPattern(CLIENT_SECRET_TOKEN_PATTERN, "$1_[MASKED]")
            .withSensitiveFields("number", "routing_number", "iban");

    /**
     * 상수 홀더 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private StripeMasking() {
    }
}
