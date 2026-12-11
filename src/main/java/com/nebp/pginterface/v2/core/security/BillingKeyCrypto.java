package com.nebp.pginterface.v2.core.security;

/**
 * 평문 빌링키를 저장소 보관용 암호문으로 변환하거나 결제 실행 시 복호화하기 위한 암호화 포트입니다.
 *
 * <p>KMS 또는 사내 암호화 모듈을 사용할 경우 이 인터페이스를 구현한 Bean을 등록하여
 * 기본 {@link AesGcmBillingKeyCrypto}를 대체할 수 있습니다.
 */
public interface BillingKeyCrypto {

    /**
     * 평문 빌링키를 암호화해 저장 가능한 문자열로 반환합니다.
     *
     * @param plainBillingKey 암호화할 평문 빌링키
     * @return 암호화된 빌링키 문자열
     */
    String encrypt(String plainBillingKey);

    /**
     * 저장소에 보관된 암호화 빌링키를 원문 빌링키로 복호화합니다.
     *
     * @param encryptedBillingKey 암호화된 빌링키 문자열
     * @return 복호화된 평문 빌링키
     */
    String decrypt(String encryptedBillingKey);
}
