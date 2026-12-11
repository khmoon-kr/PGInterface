package com.nebp.pginterface.v2.core.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.util.StringUtils;

/**
 * AES-GCM({@code AES/GCM/NoPadding}, 12바이트 IV, 128비트 인증 태그) 알고리즘을 사용해
 * 빌링키를 암복호화하는 {@link BillingKeyCrypto} 기본 구현체입니다.
 *
 * <p>암호문은 {@code Base64(IV[12] || Ciphertext+Tag)} 형식으로 직렬화되며,
 * 암호화 시마다 {@link SecureRandom}으로 새로운 IV를 생성합니다.
 */
public class AesGcmBillingKeyCrypto implements BillingKeyCrypto {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Base64로 인코딩된 AES 대칭 키를 검증하고 암호화기를 초기화합니다.
     *
     * @param base64EncryptionKey 16, 24 또는 32바이트 길이를 갖는 Base64 인코딩 AES 키
     */
    public AesGcmBillingKeyCrypto(String base64EncryptionKey) {
        if (!StringUtils.hasText(base64EncryptionKey)) {
            throw new IllegalStateException(
                    "nebp.pg.v2.security.encryption-key (or nebp.pg.v2.tosspayments.encryption-key) must be configured for billingKey encryption"
            );
        }
        byte[] keyBytes = Base64.getDecoder().decode(base64EncryptionKey);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalArgumentException(
                    "Invalid AES key length (" + keyBytes.length + " bytes); expected 16, 24, or 32 bytes"
            );
        }
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * 평문 빌링키를 랜덤 12바이트 IV와 함께 AES-GCM으로 암호화해 Base64 문자열로 반환합니다.
     *
     * @param plainBillingKey 평문 빌링키
     * @return IV가 선두에 결합된 Base64 인코딩 암호문
     */
    @Override
    public String encrypt(String plainBillingKey) {
        if (!StringUtils.hasText(plainBillingKey)) {
            throw new IllegalArgumentException("plainBillingKey must not be blank");
        }
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plainBillingKey.getBytes(StandardCharsets.UTF_8));

            byte[] combined = ByteBuffer.allocate(iv.length + ciphertext.length)
                    .put(iv)
                    .put(ciphertext)
                    .array();
            return Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to encrypt billingKey", ex);
        }
    }

    /**
     * Base64 인코딩된 AES-GCM 암호문에서 IV와 암호 본문을 분리해 평문 빌링키로 복호화합니다.
     *
     * @param encryptedBillingKey {@link #encrypt(String)}로 생성된 암호화 문자열
     * @return 복호화된 평문 빌링키
     */
    @Override
    public String decrypt(String encryptedBillingKey) {
        if (!StringUtils.hasText(encryptedBillingKey)) {
            throw new IllegalArgumentException("encryptedBillingKey must not be blank");
        }
        try {
            byte[] combined = Base64.getDecoder().decode(encryptedBillingKey);
            if (combined.length <= GCM_IV_LENGTH_BYTES) {
                throw new IllegalArgumentException("Invalid encrypted billingKey payload");
            }
            ByteBuffer buffer = ByteBuffer.wrap(combined);
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] plainBytes = cipher.doFinal(ciphertext);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to decrypt billingKey", ex);
        }
    }
}
