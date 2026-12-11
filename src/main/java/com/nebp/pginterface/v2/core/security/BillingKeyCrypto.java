package com.nebp.pginterface.v2.core.security;

public interface BillingKeyCrypto {

    String encrypt(String plainBillingKey);

    String decrypt(String encryptedBillingKey);
}
