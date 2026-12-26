package com.mahayatra.service;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpayServiceTest {

    @Test
    void disabledWhenModeIsMockOrKeysBlank() {
        assertFalse(new RazorpayService("mock", "rzp_test_123", "secret").isRazorpayEnabled());
        assertFalse(new RazorpayService("razorpay", "", "secret").isRazorpayEnabled());
        assertFalse(new RazorpayService("razorpay", "rzp_test_123", "").isRazorpayEnabled());
        assertTrue(new RazorpayService("razorpay", "rzp_test_123", "secret").isRazorpayEnabled());
    }

    @Test
    void convertsRupeesToPaiseAndRejectsBelowOneRupee() {
        RazorpayService service = new RazorpayService("razorpay", "rzp_test_123", "secret");
        assertEquals(175000L, service.toPaise(new BigDecimal("1750.00")));
        assertThrows(IllegalArgumentException.class, () -> service.toPaise(new BigDecimal("0.50")));
    }

    @Test
    void verifiesValidHmacSha256SignatureAndRejectsTamperedValues() throws Exception {
        String secret = "test_secret_key_for_unit_test";
        RazorpayService service = new RazorpayService("razorpay", "rzp_test_123", secret);

        String orderId = "order_Test123";
        String paymentId = "pay_Test456";
        String validSignature = hmacHex(orderId + "|" + paymentId, secret);

        assertTrue(service.verifySignature(orderId, paymentId, validSignature));
        assertFalse(service.verifySignature(orderId, "pay_Tampered", validSignature));
        assertFalse(service.verifySignature(orderId, paymentId, "0000invalid"));
        assertFalse(service.verifySignature(orderId, paymentId, ""));
    }

    private String hmacHex(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
