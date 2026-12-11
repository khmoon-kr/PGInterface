package com.nebp.pginterface.v2.core.support;

import org.springframework.util.StringUtils;

/**
 * HTTP URI 경로 세그먼트에 삽입되는 외부 식별자({@code paymentKey}, {@code billingKey}, {@code orderId} 등)가
 * 경로 탐색({@code ..}), 구분자({@code /}, {@code \}), 공백 또는 제어 문자를 포함하지 않도록
 * 요청 전송 전에 검증하는 공통 유틸리티 클래스입니다.
 */
public final class PathSegmentValidator {

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private PathSegmentValidator() {
    }

    /**
     * 경로 변수 값이 비어 있지 않고 슬래시({@code /}, {@code \}), 경로 탐색({@code ..}),
     * 공백 및 ISO 제어 문자를 포함하지 않는 안전한 단일 세그먼트인지 검증한 뒤 값을 그대로 반환합니다.
     *
     * @param value 검증할 경로 세그먼트 값
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 검증을 통과한 원본 경로 세그먼트 문자열
     * @throws IllegalArgumentException 값이 비어 있거나 허용되지 않은 경로 문자를 포함한 경우
     */
    public static String requireSafe(String value, String fieldName) {
        if (!StringUtils.hasText(value)
                || value.contains("/")
                || value.contains("\\")
                || value.contains("..")
                || containsWhitespaceOrControl(value)) {
            throw new IllegalArgumentException(fieldName + " contains invalid path characters or is blank");
        }
        return value;
    }

    /**
     * 문자열 내에 공백 문자 또는 ISO 제어 문자가 포함되어 있는지 검사합니다.
     *
     * @param value 검사할 문자열
     * @return 공백 또는 제어 문자가 하나라도 포함되어 있으면 {@code true}
     */
    private static boolean containsWhitespaceOrControl(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                return true;
            }
        }
        return false;
    }
}
