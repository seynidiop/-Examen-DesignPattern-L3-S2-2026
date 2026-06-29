# BadWallet API 🏦

Projet d'examen Design Pattern - L3 S2 2026

## Stack technique
- **Java 21** + **Spring Boot 3.2**
- **Spring Data JPA** + **H2** (dev) / **PostgreSQL** (prod)
- **Maven**

## Démarrage rapide

```bash
mvn spring-boot:run
```

L'API démarre sur **http://localhost:8080**

---

## Stratégie Git (Feature Branching)

```
main
 └── develop
      ├── feature/wallet-seeder        ✅ (actuel)
      ├── feature/wallet-creation
      ├── feature/wallet-listing
      ├── feature/wallet-consultation
      ├── feature/transaction-deposit
      ├── feature/transaction-withdraw
      ├── feature/transaction-transfer
      ├── feature/payment-services
      ├── feature/transaction-history
      └── feature/proxy-factures
```

---

## Endpoints

### 1. Seed (feature/wallet-seeder)
```
POST /api/wallets/seed?numWallets=10&eventsPerWallet=100
```
Génère des données de test de manière **asynchrone**.

---

## Fichier de test (REST Client VS Code)
Voir `badwallet.http` à la racine du projet.
