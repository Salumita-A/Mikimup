package com.example.demo.transaction;

import com.example.demo.payment.Payment;
import com.example.demo.payment.PaymentRepository;
import com.example.demo.payment.PaymentStrategy;
import com.example.demo.product.Product;
import com.example.demo.product.ProductRepository;
import com.example.demo.transaction.dto.CheckoutRequest;
import com.example.demo.transaction.dto.CheckoutRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final TransactionDetailRepository detailRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final Map<String, PaymentStrategy> paymentStrategies;

    public TransactionService(
            TransactionRepository transactionRepository,
            TransactionDetailRepository detailRepository,
            ProductRepository productRepository,
            PaymentRepository paymentRepository,
            List<PaymentStrategy> strategies) {
        this.transactionRepository = transactionRepository;
        this.detailRepository = detailRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;

        this.paymentStrategies = new HashMap<>();
        for (PaymentStrategy strategy : strategies) {
            this.paymentStrategies.put(strategy.getMethodName().toUpperCase(), strategy);
        }
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    @Transactional
    public Map<String, Object> checkout(CheckoutRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Keranjang belanja tidak boleh kosong.");
        }

        double totalAmount = 0.0;

        // 1. Hitung total dari harga asli di database
        for (CheckoutRequest.ItemRequest item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Produk tidak ditemukan: " + item.getProductId()));
            totalAmount += product.getPrice() * item.getQuantity();
        }

        // 2. Simpan header transaksi
        Transaction transaction = transactionRepository.save(new Transaction(totalAmount));

        // 3. Simpan detail tiap item
        for (CheckoutRequest.ItemRequest item : request.getItems()) {
            Product product = productRepository.findById(item.getProductId()).orElseThrow();
            double subtotal = product.getPrice() * item.getQuantity();
            detailRepository.save(new TransactionDetail(
                    transaction.getId(),
                    product.getId(),
                    item.getQuantity(),
                    subtotal
            ));
        }

        // 4. Proses pembayaran menggunakan Strategy Pattern
        String method = request.getPaymentMethod().toUpperCase();
        PaymentStrategy strategy = paymentStrategies.get(method);
        if (strategy == null) {
            throw new IllegalArgumentException("Metode pembayaran tidak valid: " + method);
        }
        String status = strategy.processPayment(totalAmount);

        Payment payment = paymentRepository.save(new Payment(
                transaction.getId(),
                method,
                totalAmount,
                status
        ));

        // 5. Kembalikan ringkasan hasil checkout
        Map<String, Object> response = new HashMap<>();
        response.put("transactionId", transaction.getId());
        response.put("totalAmount", totalAmount);
        response.put("paymentMethod", payment.getMethod());
        response.put("paymentStatus", payment.getStatus());
        response.put("createdAt", transaction.getCreatedAt());
        return response;
    }
}
