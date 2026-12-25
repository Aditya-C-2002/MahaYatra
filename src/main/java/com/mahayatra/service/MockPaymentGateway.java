package com.mahayatra.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Safe mock payment gateway for local development and demo testing.
 * Never collects or processes real card numbers, CVC, or CVV data.
 */
@Service
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public String gatewayName() {
        return "MOCK";
    }

    @Override
    public GatewayResult processPayment(String transactionRef, BigDecimal amount, String simulatedOutcome) {
        String orderId = "mock_ord_" + UUID.randomUUID().toString().substring(0, 8);
        if ("fail".equalsIgnoreCase(simulatedOutcome)) {
            return new GatewayResult(false, orderId, null, "Simulated payment failure (test mode)");
        }
        String paymentId = "mock_pay_" + UUID.randomUUID().toString().substring(0, 8);
        return new GatewayResult(true, orderId, paymentId, null);
    }
}
