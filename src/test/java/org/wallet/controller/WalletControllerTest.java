package org.wallet.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.wallet.dto.OperationType;
import org.wallet.dto.WalletOperationRequest;
import org.wallet.dto.WalletResponse;
import org.wallet.exception.InsufficientFundsException;
import org.wallet.exception.WalletNotFoundException;
import org.wallet.service.WalletService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WalletController.class)
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WalletService walletService;

    private final UUID testWalletId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    @Test
    void createWallet_ShouldReturnCreated() throws Exception {

        WalletResponse mockResponse = new WalletResponse(
                testWalletId,
                BigDecimal.ZERO,
                LocalDateTime.now()
        );

        when(walletService.createWallet()).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/wallets"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.walletId").value(testWalletId.toString()))
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void getBalance_WhenWalletExists_ShouldReturnBalance() throws Exception {

        WalletResponse mockResponse = new WalletResponse(
                testWalletId,
                new BigDecimal("1500.50"),
                LocalDateTime.now()
        );

        when(walletService.getBalance(testWalletId)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/wallets/{walletId}", testWalletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(testWalletId.toString()))
                .andExpect(jsonPath("$.balance").value(1500.50));
    }

    @Test
    void processOperation_Deposit_ShouldReturnUpdatedBalance() throws Exception {

        WalletOperationRequest request = new WalletOperationRequest(
                testWalletId,
                OperationType.DEPOSIT,
                new BigDecimal("500.00")
        );

        WalletResponse mockResponse = new WalletResponse(
                testWalletId,
                new BigDecimal("1500.00"),
                LocalDateTime.now()
        );

        when(walletService.processOperation(any(WalletOperationRequest.class)))
                .thenReturn(mockResponse);

        String requestJson = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(testWalletId.toString()))
                .andExpect(jsonPath("$.balance").value(1500.00));
    }

    @Test
    void processOperation_WithInvalidJson_ShouldReturnBadRequest() throws Exception {

        String invalidJson = "{ invalid json }";

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("InvalidJson"));
    }

    @Test
    void processOperation_WithMissingRequiredFields_ShouldReturnBadRequest() throws Exception {

        String requestWithoutWalletId = """
            {
                "operationType": "DEPOSIT",
                "amount": 100.00
            }
            """;

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestWithoutWalletId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ValidationError"));
    }

    @Test
    void processOperation_WithInvalidAmount_ShouldReturnBadRequest() throws Exception {
        String requestWithNegativeAmount = """
            {
                "walletId": "123e4567-e89b-12d3-a456-426614174000",
                "operationType": "DEPOSIT",
                "amount": -100.00
            }
            """;

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestWithNegativeAmount))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ValidationError"));
    }

    @Test
    void getBalance_WhenWalletNotFound_ShouldReturnNotFound() throws Exception {

        UUID nonExistentWalletId = UUID.randomUUID();

        when(walletService.getBalance(nonExistentWalletId))
                .thenThrow(new WalletNotFoundException("Wallet not found"));

        mockMvc.perform(get("/api/v1/wallets/{walletId}", nonExistentWalletId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NotFound"));
    }

    @Test
    void processOperation_WhenInsufficientFunds_ShouldReturnBadRequest() throws Exception {

        String withdrawRequest = String.format("""
            {
                "walletId": "%s",
                "operationType": "WITHDRAW",
                "amount": 1000.00
            }
            """, testWalletId);

        when(walletService.processOperation(any(WalletOperationRequest.class)))
                .thenThrow(new InsufficientFundsException("Insufficient funds"));


        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withdrawRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("InsufficientFunds"));
    }

    @Test
    void processOperation_WhenUnexpectedError_ShouldReturnInternalServerError() throws Exception {

        String validRequest = """
            {
                "walletId": "123e4567-e89b-12d3-a456-426614174000",
                "operationType": "DEPOSIT",
                "amount": 100.00
            }
            """;

        when(walletService.processOperation(any(WalletOperationRequest.class)))
                .thenThrow(new RuntimeException("Unexpected error"));

        mockMvc.perform(post("/api/v1/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("InternalError"));
    }
}