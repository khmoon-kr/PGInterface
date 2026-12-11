package com.nebp.pginterface.v2.core.domain;

/**
 * PG 결제 실행·취소·대사 작업의 최종 상태 분류를 정의하는 열거형입니다.
 */
public enum PaymentResultStatus {
    /** 결제가 최종 승인({@code DONE}) 완료된 상태 */
    APPROVED,
    /** 결제 승인 없이 결제수단(빌링키) 등록만 완료된 상태 */
    METHOD_REGISTERED,
    /** 결제 금액 전액 취소가 완료된 상태 */
    CANCELED,
    /** 결제 금액 일부 취소가 완료된 상태 */
    PARTIAL_CANCELED,
    /** 타임아웃·{@code 5xx} 등으로 성공/실패를 확정할 수 없어 대사가 필요한 상태 */
    UNKNOWN,
    /** 주문 번호 기준 대사 조회 시 PG에 거래 이력이 존재하지 않는 상태 */
    NOT_FOUND
}
