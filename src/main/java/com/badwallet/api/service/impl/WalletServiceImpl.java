package com.badwallet.api.service.impl;

import com.badwallet.api.dto.WalletDto;
import com.badwallet.api.entity.Wallet;
import com.badwallet.api.entity.WalletEvent;
import com.badwallet.api.repository.WalletEventRepository;
import com.badwallet.api.repository.WalletRepository;
import com.badwallet.api.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private static final String[] SENEGAL_PREFIXES = {
            "+221770000", "+221780000", "+221760000", "+221750000", "+221790000"
    };
    private static final WalletEvent.EventType[] EVENT_TYPES = {
            WalletEvent.EventType.DEPOSIT,
            WalletEvent.EventType.WITHDRAWAL,
            WalletEvent.EventType.TRANSFER_SENT,
            WalletEvent.EventType.TRANSFER_RECEIVED,
            WalletEvent.EventType.PAYMENT
    };

    @Override
    @Async
    @Transactional
    public CompletableFuture<WalletDto.SeedResponse> seedDatabase(int numWallets, int eventsPerWallet) {
        log.info("🌱 Démarrage du seeding: {} portefeuilles, {} événements chacun", numWallets, eventsPerWallet);

        LocalDateTime startedAt = LocalDateTime.now();
        Random random = new Random();
        int walletsCreated = 0;

        List<Wallet> wallets = new ArrayList<>();

        for (int i = 1; i <= numWallets; i++) {
            String phoneNumber = generatePhoneNumber(i);
            String code = String.format("WLT-%07d", i);

            // Éviter les doublons si déjà seedé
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

            // Générer les événements
            List<WalletEvent> events = generateEvents(wallet, eventsPerWallet, random, initialBalance);
            walletEventRepository.saveAll(events);

            wallets.add(wallet);

            if (i % 10 == 0) {
                log.info("✅ {} portefeuilles seedés...", i);
            }
        }

        log.info("🎉 Seeding terminé: {} portefeuilles créés avec {} événements chacun", walletsCreated, eventsPerWallet);

        WalletDto.SeedResponse response = WalletDto.SeedResponse.builder()
                .status("SUCCESS")
                .message(String.format("%d portefeuilles créés avec %d événements chacun", walletsCreated, eventsPerWallet))
                .walletsCreated(walletsCreated)
                .eventsPerWallet(eventsPerWallet)
                .startedAt(startedAt)
                .build();

        return CompletableFuture.completedFuture(response);
    }

    /**
     * Génère un numéro de téléphone sénégalais unique basé sur l'index
     */
    private String generatePhoneNumber(int index) {
        return String.format("+22177%07d", index);
    }

    /**
     * Génère une liste d'événements aléatoires pour un portefeuille
     */
    private List<WalletEvent> generateEvents(Wallet wallet, int count, Random random, BigDecimal currentBalance) {
        List<WalletEvent> events = new ArrayList<>();
        BigDecimal balance = currentBalance;

        for (int j = 0; j < count; j++) {
            WalletEvent.EventType eventType = EVENT_TYPES[random.nextInt(EVENT_TYPES.length)];
            BigDecimal amount = BigDecimal.valueOf(500 + random.nextInt(49501));

            BigDecimal balanceBefore = balance;
            BigDecimal balanceAfter;

            // Calculer le solde après selon le type d'événement
            switch (eventType) {
                case DEPOSIT, TRANSFER_RECEIVED -> balanceAfter = balance.add(amount);
                case WITHDRAWAL, TRANSFER_SENT, PAYMENT -> {
                    // S'assurer qu'on ne descend pas en dessous de 0
                    if (balance.compareTo(amount) < 0) {
                        amount = balance.divide(BigDecimal.valueOf(2));
                    }
                    balanceAfter = balance.subtract(amount);
                }
                default -> balanceAfter = balance;
            }

            balance = balanceAfter;

            WalletEvent event = WalletEvent.builder()
                    .wallet(wallet)
                    .eventType(eventType)
                    .amount(amount)
                    .balanceBefore(balanceBefore)
                    .balanceAfter(balanceAfter)
                    .description(generateDescription(eventType))
                    .reference("EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .build();

            events.add(event);
        }

        // Mettre à jour le solde du wallet avec le dernier solde calculé
        wallet.setBalance(balance);
        walletRepository.save(wallet);

        return events;
    }

    /**
     * Génère une description lisible selon le type d'événement
     */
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
}
