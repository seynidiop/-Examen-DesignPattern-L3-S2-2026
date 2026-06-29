package com.badwallet.api.exception;

import com.badwallet.api.dto.WalletDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(WalletNotFoundException.class)
    public ResponseEntity<WalletDto.ApiResponse<Void>> handleWalletNotFound(WalletNotFoundException ex) {
        log.error("Portefeuille non trouvé: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(WalletDto.ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<WalletDto.ApiResponse<Void>> handleInsufficientBalance(InsufficientBalanceException ex) {
        log.error("Solde insuffisant: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(WalletDto.ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<WalletDto.ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String msg = String.format("Paramètre invalide '%s': valeur '%s' n'est pas du bon type", ex.getName(), ex.getValue());
        return ResponseEntity.badRequest()
                .body(WalletDto.ApiResponse.error(msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<WalletDto.ApiResponse<Void>> handleGenericException(Exception ex) {
        log.error("Erreur interne: ", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(WalletDto.ApiResponse.error("Erreur interne du serveur: " + ex.getMessage()));
    }
}
