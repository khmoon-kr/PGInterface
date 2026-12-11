package com.nebp.pginterface.v2.core.exception;

/**
 * {@link PgBusinessException} 발생 시 호출 서비스가 수행해야 할 권장 후속 조치를 정의하는 열거형입니다.
 */
public enum PaymentErrorAction {
    /** 별도의 자동 후속 조치 없이 오류를 기록·전파하는 기본 동작 */
    NONE,
    /** 동일 주문 번호로 PG 거래 조회를 수행해 멱등 처리할 것을 권장 */
    IDEMPOTENT_LOOKUP,
    /** 일시적 장애로 판단되므로 백오프 기반 재시도 여부를 평가할 것을 권장 */
    EVALUATE_RETRY,
    /** 세션 만료나 거절로 인해 처음부터 새로운 결제 플로우를 다시 시작할 것을 권장 */
    REINITIATE_PAYMENT,
    /** 빌링키 무효·삭제 오류로 저장 결제수단을 비활성화하고 재등록을 유도할 것을 권장 */
    DEACTIVATE_PAYMENT_METHOD,
    /** API 자동 취소가 불가능한 상태이므로 관리자 수동 환불 절차로 전환할 것을 권장 */
    FALLBACK_MANUAL_REFUND
}
