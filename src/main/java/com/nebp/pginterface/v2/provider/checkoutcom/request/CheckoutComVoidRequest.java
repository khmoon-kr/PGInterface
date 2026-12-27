package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) 미매입 승인 취소(Void) 요청 API({@code POST /payments/{id}/voids})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>{@code amount}를 생략({@code null})하면 잔여 미매입 승인 금액 전액을 취소하며, 잔여 승인 잔액보다
 * 작은 {@code amount}를 지정하면 부분 승인 취소(Partial Void)로 처리됩니다.
 *
 * @param amount 부분 승인 취소 금액({@code null}이면 잔여 승인 금액 전액 취소)
 * @param reference 가맹점 취소 참조 번호(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComVoidRequest(
        Long amount,
        String reference,
        Map<String, Object> metadata
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public CheckoutComVoidRequest {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 잔여 승인 금액 전액을 취소하는 {@link CheckoutComVoidRequest}를 생성합니다.
     *
     * @param reference 가맹점 취소 참조 번호(선택)
     * @return 전액 승인 취소 요청 인스턴스
     */
    public static CheckoutComVoidRequest full(String reference) {
        return new CheckoutComVoidRequest(null, reference, null);
    }

    /**
     * 지정된 부분 금액만큼 미매입 승인 잔액을 해제하는 부분 취소 요청을 생성합니다.
     *
     * @param amount 부분 승인 취소 금액
     * @param reference 가맹점 취소 참조 번호(선택)
     * @return 부분 승인 취소 요청 인스턴스
     */
    public static CheckoutComVoidRequest partial(Long amount, String reference) {
        return new CheckoutComVoidRequest(amount, reference, null);
    }
}
