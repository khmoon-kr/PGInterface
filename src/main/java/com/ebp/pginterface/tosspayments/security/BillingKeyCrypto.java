package com.ebp.pginterface.tosspayments.security;

public interface BillingKeyCrypto {

    String encrypt(String plainBillingKey);

    String decrypt(String encryptedBillingKey);
}
