package com.nebp.pginterface.v2.provider.checkoutcom.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComLinkInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) Flow 결제 세션 생성 API({@code POST /payment-sessions})의
 * 응답 본문을 표현하는 불변 레코드입니다.
 *
 * <p>클라이언트 Flow SDK 마운트용 인증 토큰인 {@code paymentSessionSecret}과
 * {@code paymentSessionToken}이 애플리케이션 로그에 평문 노출되지 않도록
 * {@link #toString()}에서 {@code [MASKED]}로 출력합니다.
 *
 * @param id 생성된 결제 세션 식별자(예: {@code ps_...})
 * @param paymentSessionSecret 세션 시크릿(예: {@code pss_...}, {@link #toString()}에서 마스킹)
 * @param paymentSessionToken Base64 인코딩된 Flow 세션 토큰({@link #toString()}에서 마스킹)
 * @param links HAL 리소스 링크 맵(예: {@code self})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CheckoutComSessionResponse(
        String id,
        @JsonProperty("payment_session_secret") String paymentSessionSecret,
        @JsonProperty("payment_session_token") String paymentSessionToken,
        @JsonProperty("_links") @JsonAlias("links") Map<String, CheckoutComLinkInfo> links
) {

    /**
     * 링크 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public CheckoutComSessionResponse {
        links = (links != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(links)) : null;
    }

    /**
     * 로그나 디버그 출력 시 세션 시크릿 및 세션 토큰 평문이 노출되지 않도록 마스킹합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComSessionResponse[id=" + id
                + ", paymentSessionSecret=" + (paymentSessionSecret != null ? "[MASKED]" : "null")
                + ", paymentSessionToken=" + (paymentSessionToken != null ? "[MASKED]" : "null")
                + ", links=" + links + "]";
    }
}
