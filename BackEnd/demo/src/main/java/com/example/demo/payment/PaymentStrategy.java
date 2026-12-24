package com.example.demo.payment;

public interface PaymentStrategy {

    String getMethodName();

    String processPayment(double amount);
}
