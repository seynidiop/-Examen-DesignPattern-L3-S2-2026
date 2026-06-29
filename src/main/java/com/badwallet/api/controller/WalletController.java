package com.badwallet.api.controller;

import com.badwallet.api.dto.TransactionDto;
import com.badwallet.api.dto.WalletDto;
import com.badwallet.api.service.WalletService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import java.util.HashMap;
import java.util.Map;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Controller principal pour la gestion des portefeuilles BadWallet.
 *
 * Feature actuelle : wallet-seeder
 * Endpoint : POST /api/wallets/seed
 */
@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class WalletController {

    private final WalletService walletService;

    /**
     * =====================================================
     * FEATURE: wallet-seeder
     * Endpoint 1.1 : Seeder la base de données (Async)
     * POST /api/wallets/seed?numWallets=10&eventsPerWallet=100
     * =====================================================
     *
     * Génère des données de test : portefeuilles et leurs événements.
     * L'opération est asynchrone : la réponse est immédiate, le seed tourne en arrière-plan.
     *
     * @param numWallets      Nombre de portefeuilles à créer (défaut: 10)
     * @param eventsPerWallet Nombre d'événements par portefeuille (défaut: 100)
     * @return Confirmation immédiate + résultat via CompletableFuture
     */
    @PostMapping("/seed")
    public ResponseEntity<WalletDto.ApiResponse<Map<String, Object>>> seedDatabase(
            @RequestParam(defaultValue = "10") int numWallets,
            @RequestParam(defaultValue = "100") int eventsPerWallet) {

        log.info("📥 Requête de seed reçue: {} portefeuilles, {} événements/portefeuille", numWallets, eventsPerWallet);

        // Validation des paramètres
        if (numWallets <= 0 || numWallets > 1000) {
            return ResponseEntity.badRequest()
                    .body(WalletDto.ApiResponse.error("numWallets doit être entre 1 et 1000"));
        }
        if (eventsPerWallet <= 0 || eventsPerWallet > 10000) {
            return ResponseEntity.badRequest()
                    .body(WalletDto.ApiResponse.error("eventsPerWallet doit être entre 1 et 10000"));
        }

        // Lancement asynchrone du seed
        CompletableFuture<WalletDto.SeedResponse> future = walletService.seedDatabase(numWallets, eventsPerWallet);

        // Réponse immédiate (le seed tourne en arrière-plan)
        Map<String, Object> data = Map.of(
                "status", "ACCEPTED",
                "numWallets", numWallets,
                "eventsPerWallet", eventsPerWallet,
                "message", "Seed démarré en arrière-plan. Consultez les logs pour le suivi."
        );

        return ResponseEntity.accepted()
                .body(WalletDto.ApiResponse.success(
                        "Seed lancé avec succès de manière asynchrone",
                        data
                ));
    }
        @GetMapping
        public ResponseEntity<WalletDto.ApiResponse<Map<String, Object>>> getAllWallets(
                @PageableDefault(page = 0, size = 10, sort = "id") Pageable pageable) {
        
        Page<WalletDto.Response> walletsPage = walletService.getAllWallets(pageable);
        
        // Structure de données regroupant le contenu et les métadonnées de pagination
        Map<String, Object> pageData = new HashMap<>();
        pageData.put("wallets", walletsPage.getContent());
        pageData.put("pagination", Map.of(
                "currentPage", walletsPage.getNumber(),
                "totalItems", walletsPage.getTotalElements(),
                "totalPages", walletsPage.getTotalPages(),
                "pageSize", walletsPage.getSize()
        ));
        
        return ResponseEntity.ok(
                WalletDto.ApiResponse.success("Liste des portefeuilles récupérée avec succès", pageData)
        );
        }

        @PostMapping("/{id}/deposit")
        public ResponseEntity<WalletDto.ApiResponse<TransactionDto.Response>> deposit(
                @PathVariable Long id,
                @Valid @RequestBody TransactionDto.Request request) {
        
        TransactionDto.Response transactionResponse = walletService.deposit(id, request);
        
        return ResponseEntity.ok(
                WalletDto.ApiResponse.success("Dépôt effectué avec succès", transactionResponse)
        );
        }
        @PostMapping("/withdraw")
        public ResponseEntity<WalletDto.ApiResponse<TransactionDto.Response>> withdraw(
                @RequestParam Long walletId,
                @Valid @RequestBody TransactionDto.Request request) {
        
        TransactionDto.Response transactionResponse = walletService.withdraw(walletId, request);
        
        return ResponseEntity.ok(
                WalletDto.ApiResponse.success("Retrait effectué avec succès", transactionResponse)
        );
        }
}
