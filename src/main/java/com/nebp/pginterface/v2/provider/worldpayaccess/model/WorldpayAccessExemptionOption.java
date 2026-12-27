package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * PSD2 SCA(강력한 고객 인증) 면제 적용 요청 및 응답 정보를 표현하는 {@code exemption} 모델 레코드입니다.
 *
 * @param type 면제 유형(예: {@code "lowValue"}, {@code "lowRisk"})
 * @param mode 면제 적용 모드(선택, 예: {@code "always"})
 * @param capability 면제 적용 범위(선택, 예: {@code "authorizationOnly"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessExemptionOption(
        String type,
        String mode,
        String capability
) {
}
