package com.badwallet.api.service;

import com.badwallet.api.dto.WalletDto;

import java.util.concurrent.CompletableFuture;
import com.badwallet.api.dto.WalletDto;
import com.badwallet.api.dto.TransactionDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WalletService {

    /**
     * Seeder la base de données avec des portefeuilles de test (Async)
     * Feature: wallet-seeder
     * Endpoint: POST /api/wallets/seed
     */
    CompletableFuture<WalletDto.SeedResponse> seedDatabase(int numWallets, int eventsPerWallet);

    /**
     * Créer un nouveau portefeuille
     * Feature: wallet-creation
     * Endpoint: POST /api/wallets
     *
     * @param request les données du portefeuille à créer
     * @return le portefeuille créé
     */
    WalletDto.Response createWallet(WalletDto.CreateRequest request);
    Page<WalletDto.Response> getAllWallets(Pageable pageable);
    TransactionDto.Response deposit(Long walletId, TransactionDto.Request request);
    TransactionDto.Response withdraw(Long walletId, TransactionDto.Request request);
}
