package com.nebp.pginterface.v2.provider.stripe.client;

import com.nebp.pginterface.v2.provider.stripe.model.StripeAddressInfo;
import com.nebp.pginterface.v2.provider.stripe.model.StripeAutomaticPaymentMethodsOption;
import com.nebp.pginterface.v2.provider.stripe.model.StripeCardPaymentMethodOption;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

/**
 * 스트라이프(Stripe) REST API의 중첩 브래킷({@code parent[child]=value}, {@code list[0]=value})
 * {@code application/x-www-form-urlencoded} 요청 본문을 안전하게 조립하는 패키지 내부 빌더 클래스입니다.
 */
final class StripeFormParams {

    private final MultiValueMap<String, String> params = new LinkedMultiValueMap<>();

    /**
     * 비어 있는 스트라이프 Form 파라미터 빌더를 생성합니다.
     */
    StripeFormParams() {
    }

    /**
     * 문자열 값이 비어 있지 않은 경우에만 지정된 키로 파라미터를 추가합니다.
     *
     * @param key 폼 파라미터 키
     * @param value 추가할 문자열 값({@code null} 또는 공백 시 생략)
     * @return 현재 빌더
     */
    StripeFormParams putString(String key, String value) {
        if (StringUtils.hasText(value)) {
            params.add(key, value);
        }
        return this;
    }

    /**
     * 정수({@link Long}) 값이 {@code null}이 아닌 경우 문자열로 변환해 파라미터를 추가합니다.
     *
     * @param key 폼 파라미터 키
     * @param value 추가할 정수 값({@code null} 시 생략)
     * @return 현재 빌더
     */
    StripeFormParams putLong(String key, Long value) {
        if (value != null) {
            params.add(key, Long.toString(value));
        }
        return this;
    }

    /**
     * 불리언({@link Boolean}) 값이 {@code null}이 아닌 경우 소문자 {@code true}/{@code false}로 추가합니다.
     *
     * @param key 폼 파라미터 키
     * @param value 추가할 불리언 값({@code null} 시 생략)
     * @return 현재 빌더
     */
    StripeFormParams putBoolean(String key, Boolean value) {
        if (value != null) {
            params.add(key, Boolean.toString(value));
        }
        return this;
    }

    /**
     * 문자열 리스트를 스트라이프 인덱스 브래킷 표기({@code prefix[0]=v0}, {@code prefix[1]=v1})로 추가합니다.
     *
     * @param prefix 배열 필드명(예: {@code payment_method_types})
     * @param values 문자열 목록({@code null} 또는 빈 리스트면 생략)
     * @return 현재 빌더
     */
    StripeFormParams putIndexedList(String prefix, List<String> values) {
        if (values == null || values.isEmpty()) {
            return this;
        }
        int index = 0;
        for (String item : values) {
            if (StringUtils.hasText(item)) {
                params.add(prefix + "[" + index + "]", item);
                index++;
            }
        }
        return this;
    }

    /**
     * 메타데이터 맵을 결정적 키 순서의 {@code metadata[key]=value} 브래킷 파라미터로 추가합니다.
     *
     * @param metadata 메타데이터 맵({@code null} 또는 빈 맵이면 생략)
     * @return 현재 빌더
     */
    StripeFormParams putMetadata(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return this;
        }
        for (Map.Entry<String, String> entry : new TreeMap<>(metadata).entrySet()) {
            String key = entry.getKey();
            if (!StringUtils.hasText(key) || key.indexOf('[') >= 0 || key.indexOf(']') >= 0) {
                throw new IllegalArgumentException("Invalid Stripe metadata key: " + key);
            }
            if (entry.getValue() != null) {
                params.add("metadata[" + key + "]", entry.getValue());
            }
        }
        return this;
    }

    /**
     * {@link StripeAutomaticPaymentMethodsOption}을 {@code automatic_payment_methods[...]} 브래킷 필드로 추가합니다.
     *
     * @param option 자동 결제수단 옵션({@code null}이면 생략)
     * @return 현재 빌더
     */
    StripeFormParams putAutomaticPaymentMethods(StripeAutomaticPaymentMethodsOption option) {
        if (option == null) {
            return this;
        }
        putBoolean("automatic_payment_methods[enabled]", option.enabled());
        putString("automatic_payment_methods[allow_redirects]", option.allowRedirects());
        return this;
    }

    /**
     * {@link StripeCardPaymentMethodOption}을 {@code payment_method_options[card][...]} 브래킷 필드로 추가합니다.
     *
     * @param option 카드 결제수단 옵션({@code null}이면 생략)
     * @return 현재 빌더
     */
    StripeFormParams putCardOptions(StripeCardPaymentMethodOption option) {
        if (option == null) {
            return this;
        }
        putString("payment_method_options[card][request_three_d_secure]", option.requestThreeDSecure());
        putString("payment_method_options[card][setup_future_usage]", option.setupFutureUsage());
        putString("payment_method_options[card][capture_method]", option.captureMethod());
        return this;
    }

    /**
     * {@link StripeAddressInfo}를 지정한 접두사의 {@code prefix[field]} 브래킷 주소 필드로 추가합니다.
     *
     * @param prefix 상위 필드명(예: {@code address})
     * @param address 주소 정보({@code null}이면 생략)
     * @return 현재 빌더
     */
    StripeFormParams putAddress(String prefix, StripeAddressInfo address) {
        if (address == null) {
            return this;
        }
        putString(prefix + "[city]", address.city());
        putString(prefix + "[country]", address.country());
        putString(prefix + "[line1]", address.line1());
        putString(prefix + "[line2]", address.line2());
        putString(prefix + "[postal_code]", address.postalCode());
        putString(prefix + "[state]", address.state());
        return this;
    }

    /**
     * 조립된 {@link MultiValueMap} 인스턴스를 반환합니다.
     *
     * @return {@code FormHttpMessageConverter} 직렬화용 {@link MultiValueMap}
     */
    MultiValueMap<String, String> build() {
        return params;
    }
}
