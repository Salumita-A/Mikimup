package com.example.demo.payment;

import org.springframework.stereotype.Component;

@Component
public class CashPayment implements PaymentStrategy {

    @Override
    public String getMethodName() {
        return "CASH";
    }

    @Override
    public String processPayment(double amount) {
        return "PAID_CASH";
    }
}
