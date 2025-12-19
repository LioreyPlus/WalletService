package org.wallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.wallet.dto.OperationType;
import org.wallet.dto.WalletOperationRequest;
import org.wallet.dto.WalletResponse;
import org.wallet.entity.Wallet;
import org.wallet.exception.InsufficientFundsException;
import org.wallet.exception.WalletNotFoundException;
import org.wallet.mapper.WalletMapper;
import org.wallet.repository.WalletRepository;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletMapper walletMapper;

    private final Map<UUID, Object> lockObjects = new ConcurrentHashMap<>();

    @Transactional
    public WalletResponse processOperation(WalletOperationRequest request) {
        UUID walletId = request.getWalletId();

        Object lock = lockObjects.computeIfAbsent(walletId, id -> new Object());

        log.debug("Acquiring lock for wallet: {}", walletId);

        synchronized (lock) {
            try {
                log.debug("Lock acquired for wallet: {}", walletId);
                return processOperationInternal(request);
            } finally {
                log.debug("Lock released for wallet: {}", walletId);

            }
        }
    }


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected WalletResponse processOperationInternal(WalletOperationRequest request) {
        log.info("Processing operation for wallet: {}, type: {}, amount: {}",
                request.getWalletId(), request.getOperationType(), request.getAmount());


        Wallet wallet = walletRepository.findById(request.getWalletId())
                .orElseThrow(() -> new WalletNotFoundException(
                        "Wallet not found: " + request.getWalletId()));

        BigDecimal amount = request.getAmount();
        BigDecimal currentBalance = wallet.getBalance();

        if (request.getOperationType() == OperationType.WITHDRAW) {
            if (currentBalance.compareTo(amount) < 0) {
                throw new InsufficientFundsException(
                        String.format("Insufficient funds. Balance: %.2f, Required: %.2f",
                                currentBalance, amount));
            }
            wallet.setBalance(currentBalance.subtract(amount));
            log.info("Withdrawn {} from wallet {}. New balance: {}",
                    amount, wallet.getId(), wallet.getBalance());
        } else {
            wallet.setBalance(currentBalance.add(amount));
            log.info("Deposited {} to wallet {}. New balance: {}",
                    amount, wallet.getId(), wallet.getBalance());
        }

        Wallet updatedWallet = walletRepository.save(wallet);
        return walletMapper.toResponse(updatedWallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getBalance(UUID walletId) {
        Object lock = lockObjects.computeIfAbsent(walletId, id -> new Object());

        synchronized (lock) {
            Wallet wallet = walletRepository.findById(walletId)
                    .orElseThrow(() -> new WalletNotFoundException(
                            "Wallet not found: " + walletId));
            return walletMapper.toResponse(wallet);
        }
    }

    public WalletResponse createWallet() {
        log.info("Creating new wallet");

        Wallet wallet = new Wallet();
        wallet.setBalance(BigDecimal.ZERO);

        Wallet savedWallet = walletRepository.save(wallet);

        log.info("Created new wallet with ID: {}", savedWallet.getId());
        return walletMapper.toResponse(savedWallet);
    }

    public int getActiveLocksCount() {
        return lockObjects.size();
    }
}