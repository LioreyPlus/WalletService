package org.wallet.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.wallet.dto.WalletOperationRequest;
import org.wallet.dto.WalletResponse;
import org.wallet.service.WalletService;
import jakarta.validation.Valid;

import java.util.UUID;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping("/wallet")
    public ResponseEntity<WalletResponse> processOperation(
            @Valid @RequestBody WalletOperationRequest request) {

        log.info("Received wallet operation request: walletId={}, operationType={}, amount={}",
                request.getWalletId(), request.getOperationType(), request.getAmount());

        try {
            WalletResponse response = walletService.processOperation(request);

            log.info("Wallet operation completed successfully: {}", response);
            return ResponseEntity.ok(response);

        } catch (Exception e) {

            log.error("Error processing wallet operation: {}", e.getMessage());
            throw e;
        }
    }

    @GetMapping("/wallets/{walletId}")
    public ResponseEntity<WalletResponse> getBalance(
            @PathVariable UUID walletId) {

        log.info("Received balance request for wallet: {}", walletId);

        try {
            WalletResponse response = walletService.getBalance(walletId);

            log.debug("Balance retrieved successfully for wallet: {}", walletId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error retrieving balance for wallet {}: {}", walletId, e.getMessage());
            throw e;
        }
    }

    @PostMapping("/wallets")
    public ResponseEntity<WalletResponse> createWallet() {

        log.info("Received create wallet request");

        try {
            WalletResponse response = walletService.createWallet();

            log.info("Wallet created successfully: {}", response.getWalletId());
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (Exception e) {
            log.error("Error creating wallet: {}", e.getMessage());
            throw e;
        }
    }

    @GetMapping("/wallets/debug/locks-count")
    public ResponseEntity<Integer> getLocksCount() {
        log.debug("Debug endpoint called: locks-count");
        return ResponseEntity.ok(0); // Заглушка
    }
}