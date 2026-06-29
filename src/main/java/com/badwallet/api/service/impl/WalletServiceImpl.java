package com.badwallet.api.service.impl;

import com.badwallet.api.dto.WalletDto;
import com.badwallet.api.entity.Wallet;
import com.badwallet.api.entity.WalletEvent;
import com.badwallet.api.exception.InsufficientBalanceException;
import com.badwallet.api.exception.WalletAlreadyExistsException;
import com.badwallet.api.repository.WalletEventRepository;
import com.badwallet.api.repository.WalletRepository;
import com.badwallet.api.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.badwallet.api.dto.TransactionDto;
import com.badwallet.api.entity.Wallet;
import com.badwallet.api.entity.WalletEvent;
import com.badwallet.api.exception.WalletNotFoundException; // Ton exception personnalisée
import com.badwallet.api.repository.WalletEventRepository;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j


public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final WalletEventRepository walletEventRepository;

    private static final String[] CURRENCIES = {"XOF", "EUR", "USD"};
    private static final WalletEvent.EventType[] EVENT_TYPES = {
            WalletEvent.EventType.DEPOSIT,
            WalletEvent.EventType.WITHDRAWAL,
            WalletEvent.EventType.TRANSFER_SENT,
            WalletEvent.EventType.TRANSFER_RECEIVED,
            WalletEvent.EventType.PAYMENT
    };

    // ============================================================
    // FEATURE: wallet-seeder
    // POST /api/wallets/seed
    // ============================================================
    @Override
    @Async
    @Transactional
    public CompletableFuture<WalletDto.SeedResponse> seedDatabase(int numWallets, int eventsPerWallet) {
        log.info("🌱 Démarrage du seeding: {} portefeuilles, {} événements chacun", numWallets, eventsPerWallet);

        LocalDateTime startedAt = LocalDateTime.now();
        Random random = new Random();
        int walletsCreated = 0;

        for (int i = 1; i <= numWallets; i++) {
            String phoneNumber = String.format("+22177%07d", i);
            String code = String.format("WLT-%07d", i);

            if (walletRepository.existsByPhoneNumber(phoneNumber) || walletRepository.existsByCode(code)) {
                log.warn("⚠️ Portefeuille {} déjà existant, on saute.", code);
                continue;
            }

            BigDecimal initialBalance = BigDecimal.valueOf(10000 + random.nextInt(490001));

            Wallet wallet = Wallet.builder()
                    .phoneNumber(phoneNumber)
                    .email("client" + i + "@badwallet.sn")
                    .balance(initialBalance)
                    .code(code)
                    .currency(CURRENCIES[random.nextInt(CURRENCIES.length)])
                    .build();

            wallet = walletRepository.save(wallet);
            walletsCreated++;

            List<WalletEvent> events = generateEvents(wallet, eventsPerWallet, random, initialBalance);
            walletEventRepository.saveAll(events);

            if (i % 10 == 0) log.info("✅ {} portefeuilles seedés...", i);
        }

        log.info("🎉 Seeding terminé: {} portefeuilles créés", walletsCreated);

        return CompletableFuture.completedFuture(WalletDto.SeedResponse.builder()
                .status("SUCCESS")
                .message(walletsCreated + " portefeuilles créés avec " + eventsPerWallet + " événements chacun")
                .walletsCreated(walletsCreated)
                .eventsPerWallet(eventsPerWallet)
                .startedAt(startedAt)
                .build());
    }

    // ============================================================
    // FEATURE: wallet-creation
    // POST /api/wallets
    // ============================================================
    @Override
    @Transactional
    public WalletDto.Response createWallet(WalletDto.CreateRequest request) {
        log.info("💳 Création d'un portefeuille pour: {}", request.getPhoneNumber());

        // Vérification d'unicité du numéro de téléphone
        if (walletRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new WalletAlreadyExistsException(
                    "Un portefeuille existe déjà avec le numéro: " + request.getPhoneNumber()
            );
        }

        // Vérification d'unicité du code
        if (walletRepository.existsByCode(request.getCode())) {
            throw new WalletAlreadyExistsException(
                    "Un portefeuille existe déjà avec le code: " + request.getCode()
            );
        }

        // Construction et persistance du portefeuille
        Wallet wallet = Wallet.builder()
                .phoneNumber(request.getPhoneNumber())
                .email(request.getEmail())
                .balance(request.getInitialBalance())
                .code(request.getCode())
                .currency(request.getCurrency().toUpperCase())
                .build();

        wallet = walletRepository.save(wallet);

        // Enregistrement de l'événement de création (dépôt initial)
        if (request.getInitialBalance().compareTo(BigDecimal.ZERO) > 0) {
            WalletEvent event = WalletEvent.builder()
                    .wallet(wallet)
                    .eventType(WalletEvent.EventType.DEPOSIT)
                    .amount(request.getInitialBalance())
                    .balanceBefore(BigDecimal.ZERO)
                    .balanceAfter(request.getInitialBalance())
                    .description("Dépôt initial à la création du portefeuille")
                    .reference("EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .build();

            walletEventRepository.save(event);
        }

        log.info("✅ Portefeuille créé avec succès: {} ({})", wallet.getCode(), wallet.getPhoneNumber());

        return toResponse(wallet);
    }

    // ============================================================
    // MÉTHODES UTILITAIRES PRIVÉES
    // ============================================================

    private WalletDto.Response toResponse(Wallet wallet) {
        return WalletDto.Response.builder()
                .id(wallet.getId())
                .phoneNumber(wallet.getPhoneNumber())
                .email(wallet.getEmail())
                .balance(wallet.getBalance())
                .code(wallet.getCode())
                .currency(wallet.getCurrency())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }

    private List<WalletEvent> generateEvents(Wallet wallet, int count, Random random, BigDecimal currentBalance) {
        List<WalletEvent> events = new ArrayList<>();
        BigDecimal balance = currentBalance;

        for (int j = 0; j < count; j++) {
            WalletEvent.EventType eventType = EVENT_TYPES[random.nextInt(EVENT_TYPES.length)];
            BigDecimal amount = BigDecimal.valueOf(500 + random.nextInt(49501));
            BigDecimal balanceBefore = balance;
            BigDecimal balanceAfter;

            switch (eventType) {
                case DEPOSIT, TRANSFER_RECEIVED -> balanceAfter = balance.add(amount);
                case WITHDRAWAL, TRANSFER_SENT, PAYMENT -> {
                    if (balance.compareTo(amount) < 0) amount = balance.divide(BigDecimal.valueOf(2));
                    balanceAfter = balance.subtract(amount);
                }
                default -> balanceAfter = balance;
            }

            balance = balanceAfter;

            events.add(WalletEvent.builder()
                    .wallet(wallet)
                    .eventType(eventType)
                    .amount(amount)
                    .balanceBefore(balanceBefore)
                    .balanceAfter(balanceAfter)
                    .description(generateDescription(eventType))
                    .reference("EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .build());
        }

        wallet.setBalance(balance);
        walletRepository.save(wallet);

        return events;
    }

    private String generateDescription(WalletEvent.EventType eventType) {
        return switch (eventType) {
            case DEPOSIT -> "Dépôt via carte bancaire";
            case WITHDRAWAL -> "Retrait en espèces";
            case TRANSFER_SENT -> "Virement sortant";
            case TRANSFER_RECEIVED -> "Virement reçu";
            case PAYMENT -> "Paiement de facture";
            case SEED -> "Événement de seed initial";
        };
    }
    @Override
    @Transactional(readOnly = true)
    public Page<WalletDto.Response> getAllWallets(Pageable pageable) {
        Page<Wallet> walletPage = walletRepository.findAll(pageable);
        
        return walletPage.map(wallet -> WalletDto.Response.builder()
                .id(wallet.getId())
                .phoneNumber(wallet.getPhoneNumber())
                .email(wallet.getEmail())
                .balance(wallet.getBalance())
                .code(wallet.getCode())
                .currency(wallet.getCurrency())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build());
    }

        @Override
@Transactional
public TransactionDto.Response deposit(Long walletId, TransactionDto.Request request) {
    // 1. Récupérer le portefeuille ou lever une exception
    Wallet wallet = walletRepository.findById(walletId)
            .orElseThrow(() -> new WalletNotFoundException("Portefeuille introuvable avec l'ID: " + walletId));

    BigDecimal balanceBefore = wallet.getBalance();
    BigDecimal depositAmount = request.getAmount();
    BigDecimal balanceAfter = balanceBefore.add(depositAmount);

    // 2. Mettre à jour le solde du portefeuille
    wallet.setBalance(balanceAfter);
    walletRepository.save(wallet);

    // 3. Générer la référence unique et enregistrer l'événement (Event Sourcing)
    String reference = "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    
    WalletEvent event = WalletEvent.builder()
            .wallet(wallet)
            .eventType(WalletEvent.EventType.DEPOSIT) // Ajuste selon ton Enum
            .amount(depositAmount)
            .balanceBefore(balanceBefore)
            .balanceAfter(balanceAfter)
            .description(request.getDescription() != null ? request.getDescription() : "Dépôt sur le compte")
            .reference(reference)
            .createdAt(LocalDateTime.now())
            .build();

    walletEventRepository.save(event);

    // 4. Retourner le DTO de réponse
    return TransactionDto.Response.builder()
            .reference(reference)
            .walletId(wallet.getId())
            .phoneNumber(wallet.getPhoneNumber())
            .type("DEPOSIT")
            .amount(depositAmount)
            .balanceBefore(balanceBefore)
            .balanceAfter(balanceAfter)
            .description(event.getDescription())
            .timestamp(event.getCreatedAt())
            .build();
    }
    @Override
    @Transactional
    public TransactionDto.Response withdraw(Long walletId, TransactionDto.Request request) {
        // 1. Récupérer le portefeuille
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("Portefeuille introuvable avec l'ID: " + walletId));

        BigDecimal balanceBefore = wallet.getBalance();
        BigDecimal withdrawAmount = request.getAmount();

        // 2. Règle métier : Vérification du solde suffisant
        if (balanceBefore.compareTo(withdrawAmount) < 0) {
            throw new InsufficientBalanceException("Solde insuffisant pour effectuer ce retrait. Solde actuel: " + balanceBefore + " XOF");
        }
        BigDecimal balanceAfter = balanceBefore.subtract(withdrawAmount);

    // 3. Mettre à jour le portefeuille
    wallet.setBalance(balanceAfter);
    walletRepository.save(wallet);

    // 4. Enregistrer l'événement de retrait (Event Sourcing)
    String reference = "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    
    WalletEvent event = WalletEvent.builder()
            .wallet(wallet)
            .eventType(WalletEvent.EventType.WITHDRAWAL) // Ton Enum mis à jour
            .amount(withdrawAmount)
            .balanceBefore(balanceBefore)
            .balanceAfter(balanceAfter)
            .description(request.getDescription() != null ? request.getDescription() : "Retrait d'argent")
            .reference(reference)
            .createdAt(LocalDateTime.now())
            .build();

        walletEventRepository.save(event);
        return TransactionDto.Response.builder()
                .reference(reference)
                .walletId(wallet.getId())
                .phoneNumber(wallet.getPhoneNumber())
                .type("WITHDRAWAL")
                .amount(withdrawAmount)
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .description(event.getDescription())
                .timestamp(event.getCreatedAt())
                .build();
    }
}
