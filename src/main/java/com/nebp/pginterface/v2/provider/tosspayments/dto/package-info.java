/**
 * 토스페이먼츠 REST API 요청·응답 JSON 직렬화 및 역직렬화를 위한 불변 {@code record} DTO
 * 패키지입니다.
 *
 * <p>모든 DTO는 {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 선언하여
 * API 응답 필드 추가에 따른 역직렬화 깨짐을 방지합니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.dto;
