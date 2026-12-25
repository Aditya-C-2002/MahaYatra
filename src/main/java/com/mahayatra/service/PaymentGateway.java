package com.mahayatra.service;

import java.math.BigDecimal;

/**
 * Payment gateway abstraction allowing seamless switching between a mock dev gateway
 * and real test-mode providers (such as Razorpay) without changing booking logic.
 */
public interface PaymentGateway {

    String gatewayName();

    GatewayResult processPayment(String transactionRef, BigDecimal amount, String simulatedOutcome);

    record GatewayResult(boolean success, String gatewayOrderId, String gatewayPaymentId, String failureReason) {
    }
}
