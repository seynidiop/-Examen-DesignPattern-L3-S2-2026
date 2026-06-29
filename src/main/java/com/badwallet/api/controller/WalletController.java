package com.badwallet.api.controller;

import com.badwallet.api.dto.WalletDto;
import com.badwallet.api.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class WalletController {

    private final WalletService walletService;

    // ============================================================
    // FEATURE: wallet-seeder
    // POST /api/wallets/seed?numWallets=10&eventsPerWallet=100
    // ============================================================
    @PostMapping("/seed")
    public ResponseEntity<WalletDto.ApiResponse<Map<String, Object>>> seedDatabase(
            @RequestParam(defaultValue = "10") int numWallets,
            @RequestParam(defaultValue = "100") int eventsPerWallet) {

        log.info("📥 Requête seed: {} portefeuilles, {} events", numWallets, eventsPerWallet);

        if (numWallets <= 0 || numWallets > 1000)
            return ResponseEntity.badRequest()
                    .body(WalletDto.ApiResponse.error("numWallets doit être entre 1 et 1000"));
        if (eventsPerWallet <= 0 || eventsPerWallet > 10000)
            return ResponseEntity.badRequest()
                    .body(WalletDto.ApiResponse.error("eventsPerWallet doit être entre 1 et 10000"));

        CompletableFuture<WalletDto.SeedResponse> future = walletService.seedDatabase(numWallets, eventsPerWallet);

        Map<String, Object> data = Map.of(
                "status", "ACCEPTED",
                "numWallets", numWallets,
                "eventsPerWallet", eventsPerWallet,
                "message", "Seed démarré en arrière-plan. Consultez les logs pour le suivi."
        );

        return ResponseEntity.accepted()
                .body(WalletDto.ApiResponse.success("Seed lancé avec succès de manière asynchrone", data));
    }

    // ============================================================
    // FEATURE: wallet-creation
    // POST /api/wallets
    // ============================================================
    /**
     * Créer un nouveau portefeuille.
     *
     * Body JSON attendu :
     * {
     *   "phoneNumber": "+221779998877",
     *   "email": "testclient@gmail.com",
     *   "initialBalance": 25000,
     *   "code": "WLT-TEST001",
     *   "currency": "XOF"
     * }
     *
     * @param request corps de la requête validé via @Valid
     * @return HTTP 201 CREATED + le portefeuille créé
     */
    @PostMapping
    public ResponseEntity<WalletDto.ApiResponse<WalletDto.Response>> createWallet(
            @Valid @RequestBody WalletDto.CreateRequest request) {

        log.info("📥 Création portefeuille: {}", request.getPhoneNumber());

        WalletDto.Response created = walletService.createWallet(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(WalletDto.ApiResponse.success("Portefeuille créé avec succès", created));
    }
}
