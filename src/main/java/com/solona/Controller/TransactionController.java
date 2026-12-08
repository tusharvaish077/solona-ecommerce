package com.solona.Controller;

import com.solona.exception.SellerException;
import com.solona.modal.Seller;
import com.solona.modal.Transaction;
import com.solona.service.SellerService;
import com.solona.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService transactionService;
    private final SellerService sellerService;

    @GetMapping("/seller")
    public ResponseEntity<List<Transaction>> getTransactionBySeller(
            @RequestHeader("X-User-Email") String email
    ) throws Exception {

        // 1. Fetch the seller profile directly using the trusted email header from the Gateway
        Seller seller = sellerService.getSellerProfileByEmail(email);

        // 2. Fetch transactions using the seller object or ID
        List<Transaction> transactions = transactionService.getTransactionBySellerId(seller);

        return ResponseEntity.ok(transactions);
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getAllTransactions() {
        // This endpoint doesn't require authentication/user context, so it remains clean as-is
        List<Transaction> transactions = transactionService.getAllTransaction();
        return ResponseEntity.ok(transactions);
    }
}
