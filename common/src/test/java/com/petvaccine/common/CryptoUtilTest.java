package com.petvaccine.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

class CryptoUtilTest {

    private final CryptoUtil crypto = new CryptoUtil("unit-test-data-secret");

    @Test
    void encryptThenDecryptTextRoundTrips() {
        String plain = "13812342186";
        Assertions.assertEquals(plain, crypto.decryptText(crypto.encryptText(plain)));
    }

    @Test
    void cipherTextDiffersFromPlainAndIVIsRandom() {
        String plain = "宠物档案：奶糖，柯基，犬";
        String first = crypto.encryptText(plain);
        String second = crypto.encryptText(plain);
        Assertions.assertNotEquals(first, second);
        Assertions.assertNotEquals(plain, first);
        Assertions.assertEquals(plain, crypto.decryptText(first));
        Assertions.assertEquals(plain, crypto.decryptText(second));
    }

    @Test
    void tamperedCipherTextIsRejectedByGcmTag() {
        byte[] cipher = crypto.encrypt("archive".getBytes(StandardCharsets.UTF_8));
        cipher[cipher.length - 1] ^= 0x01;
        Assertions.assertThrows(BizException.class, () -> crypto.decrypt(cipher));
    }

    @Test
    void otherSecretCannotDecrypt() {
        String cipher = crypto.encryptText("sensitive");
        Assertions.assertThrows(BizException.class,
                () -> new CryptoUtil("different-secret").decryptText(cipher));
    }

    @Test
    void nullAndShortInputAreHandled() {
        Assertions.assertNull(crypto.encryptText(null));
        Assertions.assertNull(crypto.decryptText(null));
        Assertions.assertThrows(BizException.class, () -> crypto.decrypt(new byte[]{1, 2, 3}));
    }

    @Test
    void maskPhoneKeepsFirstThreeAndLastFour() {
        Assertions.assertEquals("138****2186", CryptoUtil.maskPhone("13812342186"));
        Assertions.assertEquals("12345", CryptoUtil.maskPhone("12345"));
        Assertions.assertNull(CryptoUtil.maskPhone(null));
    }
}
