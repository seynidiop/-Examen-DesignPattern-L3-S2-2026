package com.badwallet.api.service;

import com.badwallet.api.dto.WalletDto;

import java.util.concurrent.CompletableFuture;

public interface WalletService {

    /**
     * Seeder la base de données avec des portefeuilles de test (Async)
     * Feature: wallet-seeder
     * Endpoint: POST /api/wallets/seed
     *
     * @param numWallets      nombre de portefeuilles à créer
     * @param eventsPerWallet nombre d'événements par portefeuille
     * @return CompletableFuture avec le résultat du seed
     */
    CompletableFuture<WalletDto.SeedResponse> seedDatabase(int numWallets, int eventsPerWallet);
}
