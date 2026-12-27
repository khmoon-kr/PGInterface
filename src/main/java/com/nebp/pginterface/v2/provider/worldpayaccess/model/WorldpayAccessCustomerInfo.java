package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * EMV 3DS 무마찰(Frictionless) 인증률 향상 및 사기 탐지에 사용되는 결제 고객 정보
 * ({@code instruction.customer}) 모델 레코드입니다.
 *
 * @param firstName 고객 이름(선택)
 * @param lastName 고객 성(선택)
 * @param email 고객 이메일 주소(EMVCo 권장·필수 조건 항목)
 * @param phoneNumber 고객 전화번호(선택)
 * @param dateOfBirth 고객 생년월일({@code YYYY-MM-DD}, 선택)
 * @param ipAddress 고객 접속 IP 주소(IPv4/IPv6, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessCustomerInfo(
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String dateOfBirth,
        String ipAddress
) {
}
