package com.example.demo.payment;

import org.springframework.stereotype.Component;

@Component
public class QrisPayment implements PaymentStrategy {

    @Override
    public String getMethodName() {
        return "QRIS";
    }

    @Override
    public String processPayment(double amount) {
        return "PAID_QRIS";
    }
}
