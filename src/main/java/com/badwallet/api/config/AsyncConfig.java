package com.badwallet.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Configuration pour activer le support asynchrone (@Async).
 * Utilisé notamment pour le seed asynchrone de la base de données.
 */
@Configuration
@EnableAsync
public class AsyncConfig {
    // Spring Boot gère automatiquement le thread pool par défaut.
    // Pour configurer un pool personnalisé, on peut ajouter un TaskExecutor ici.
}
