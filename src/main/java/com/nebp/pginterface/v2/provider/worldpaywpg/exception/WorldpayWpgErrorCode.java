package com.nebp.pginterface.v2.provider.worldpaywpg.exception;

import java.util.Arrays;
import java.util.Optional;

/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML 응답의 {@code <error code="...">} 속성으로
 * 반환되는 표준 에러 코드를 정의하는 열거형입니다.
 */
public enum WorldpayWpgErrorCode {
    /** 내부 시스템 일반 오류({@code code="1"}) */
    INTERNAL_ERROR("1"),
    /** DTD 위반 또는 XML 구문 파싱·필수 항목 누락 오류({@code code="2"}) */
    PARSE_ERROR("2"),
    /** 허용된 트랜잭션 개수 초과 또는 무효({@code code="3"}) */
    INVALID_NUMBER_OF_TRANSACTIONS("3"),
    /** 인증 계정과 {@code merchantCode} 불일치 또는 미등록 발신 IP 보안 위반({@code code="4"}) */
    SECURITY_VIOLATION("4"),
    /** 유효하지 않은 주문 정보 또는 조회 대상 주문 미존재({@code code="5"}) */
    INVALID_ORDER_DETAILS("5"),
    /** 유효하지 않은 배치 요청 정보({@code code="6"}) */
    INVALID_BATCH_DETAILS("6"),
    /** 유효하지 않은 카드·토큰 결제 세부 정보({@code code="7"}) */
    INVALID_PAYMENT_DETAILS("7"),
    /** 서비스 일시 불가 또는 중복 제한({@code code="8"}) */
    SERVICE_UNAVAILABLE("8"),
    /** 동일 {@code Idempotency-Key}의 이전 요청이 아직 처리 중임({@code code="9"}) */
    IDEMPOTENT_REQUEST_IN_PROGRESS("9"),
    /** 3DS Flex 등 요청 기능이 가맹점에 활성화되지 않음({@code code="13"}) */
    MERCHANT_NOT_SETUP("13"),
    /** HTTP Basic 인증 자격 증명 실패({@code code="401"}) */
    AUTHENTICATION_ERROR("401");

    private final String code;

    /**
     * 공식 WPG {@code <error code="...">} 문자열을 매핑해 열거 상수를 초기화합니다.
     *
     * @param code WPG 에러 코드 문자열
     */
    WorldpayWpgErrorCode(String code) {
        this.code = code;
    }

    /**
     * WPG XML {@code <error code="...">} 원문 코드 값을 반환합니다.
     *
     * @return WPG 에러 코드 문자열
     */
    public String code() {
        return code;
    }

    /**
     * 원시 에러 코드 문자열에 대응하는 {@link WorldpayWpgErrorCode} 상수를 조회합니다.
     *
     * @param code WPG 에러 코드 문자열
     * @return 매칭되는 {@link WorldpayWpgErrorCode}의 {@link Optional}, 미정의 코드이면 빈 {@link Optional}
     */
    public static Optional<WorldpayWpgErrorCode> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(value -> value.code.equals(code))
                .findFirst();
    }
}
