package com.example.demo.transaction;

import com.example.demo.transaction.dto.CheckoutRequest;
import com.example.demo.transaction.dto.CheckoutRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public List<Transaction> getAllTransactions() {
        return transactionService.getAllTransactions();
    }

    @PostMapping("/checkout")
    public Map<String, Object> checkout(@RequestBody CheckoutRequest request) {
        return transactionService.checkout(request);
    }
}
