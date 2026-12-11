package com.nebp.pginterface.v2.core.domain;

/**
 * 결제 결과의 원장·PG 간 거래 대사 확정 상태를 나타내는 열거형입니다.
 */
public enum ReconcileState {
    /** 승인, 등록, 취소 또는 미존재가 명확히 확정되어 추가 대사가 필요 없는 상태 */
    CONFIRMED,
    /** 네트워크 오류·{@code 5xx} 응답으로 인해 주문 조회 기반 거래 대사가 필요한 상태 */
    PENDING_RECONCILE
}
