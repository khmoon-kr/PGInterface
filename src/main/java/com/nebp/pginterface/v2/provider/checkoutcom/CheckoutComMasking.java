package com.nebp.pginterface.v2.provider.checkoutcom;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;

/**
 * 체크아웃닷컴(Checkout.com) API 로그, 오류 응답 본문 및 전송 예외 메시지에서
 * 카드 번호({@code number}), 일회용·네트워크 토큰({@code token}), 암호화 그램({@code cryptogram}),
 * Flow 세션 제출 데이터({@code session_data}), 세션 시크릿·토큰({@code payment_session_secret},
 * {@code payment_session_token}) 등 민감 필드가 노출되지 않도록 차단하는 전용 마스킹 정책 홀더입니다.
 */
public final class CheckoutComMasking {

    /**
     * 코어 표준 마스커에 체크아웃닷컴 전용 카드·토큰·Flow 세션 민감 필드 규칙을 확장한 불변 마스커입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withSensitiveFields("number", "token", "session_data", "cryptogram");

    /**
     * 상수 홀더 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private CheckoutComMasking() {
    }
}
