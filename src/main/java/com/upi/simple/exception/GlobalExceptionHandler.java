package com.upi.simple.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(com.upi.simple.security.JwtUtil.InvalidTokenException.class)
    public ResponseEntity<Object> handleInvalidToken(com.upi.simple.security.JwtUtil.InvalidTokenException ex) {
        return build(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", details);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Object> handleInvalidCredentials(InvalidCredentialsException ex) {
        return build(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage());
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<Object> handleDuplicateEmail(DuplicateEmailException ex) {
        return build(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.FraudSuspectedException.class)
    public ResponseEntity<Object> handleFraudSuspected(com.upi.simple.exception.FraudSuspectedException ex) {
        return build(HttpStatus.FORBIDDEN, "FRAUD_SUSPECTED", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.SelfPaymentException.class)
    public ResponseEntity<Object> handleSelfPayment(com.upi.simple.exception.SelfPaymentException ex) {
        return build(HttpStatus.BAD_REQUEST, "SELF_PAYMENT_NOT_ALLOWED", ex.getMessage());
    }

    @ExceptionHandler(WalletFrozenException.class)
    public ResponseEntity<Object> handleWalletFrozen(WalletFrozenException ex) {
        return build(HttpStatus.FORBIDDEN, "WALLET_FROZEN", ex.getMessage());
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<Object> handleInsufficientBalance(InsufficientBalanceException ex) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_BALANCE", ex.getMessage());
    }

    @ExceptionHandler(LimitExceededException.class)
    public ResponseEntity<Object> handleLimitExceeded(LimitExceededException ex) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "LIMIT_EXCEEDED", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.UserNotFoundException.class)
    public ResponseEntity<Object> handleUserNotFound(com.upi.simple.exception.UserNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(WalletNotFoundException.class)
    public ResponseEntity<Object> handleWalletNotFound(WalletNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "WALLET_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(UpiIdNotFoundException.class)
    public ResponseEntity<Object> handleUpiIdNotFound(UpiIdNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "UPI_ID_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(VpaAlreadyRegisteredException.class)
    public ResponseEntity<Object> handleVpaAlreadyRegistered(VpaAlreadyRegisteredException ex) {
        return build(HttpStatus.CONFLICT, "VPA_ALREADY_REGISTERED", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.AccountBlacklistedException.class)
    public ResponseEntity<Object> handleBlacklisted(com.upi.simple.exception.AccountBlacklistedException ex) {
        return build(HttpStatus.FORBIDDEN, "ACCOUNT_BLACKLISTED", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.InvalidTransactionStateException.class)
    public ResponseEntity<Object> handleInvalidTransactionState(com.upi.simple.exception.InvalidTransactionStateException ex) {
        return build(HttpStatus.CONFLICT, "INVALID_TRANSACTION_STATE", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.IllegalStateTransitionException.class)
    public ResponseEntity<Object> handleIllegalStateTransition(com.upi.simple.exception.IllegalStateTransitionException ex) {
        return build(HttpStatus.CONFLICT, "ILLEGAL_STATE_TRANSITION", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.InvalidStatusFilterException.class)
    public ResponseEntity<Object> handleInvalidStatusFilter(com.upi.simple.exception.InvalidStatusFilterException ex) {
        return build(HttpStatus.BAD_REQUEST, "INVALID_STATUS_FILTER", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.NoSigningKeyException.class)
    public ResponseEntity<Object> handleNoSigningKey(com.upi.simple.exception.NoSigningKeyException ex) {
        return build(HttpStatus.BAD_REQUEST, "NO_SIGNING_KEY", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.SignatureVerificationException.class)
    public ResponseEntity<Object> handleSignatureVerification(com.upi.simple.exception.SignatureVerificationException ex) {
        return build(HttpStatus.FORBIDDEN, "SIGNATURE_VERIFICATION_FAILED", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.DuplicateFavoriteContactException.class)
    public ResponseEntity<Object> handleDuplicateFavorite(com.upi.simple.exception.DuplicateFavoriteContactException ex) {
        return build(HttpStatus.CONFLICT, "DUPLICATE_FAVORITE_CONTACT", ex.getMessage());
    }

    @ExceptionHandler(com.upi.simple.exception.FavoriteContactNotFoundException.class)
    public ResponseEntity<Object> handleFavoriteNotFound(com.upi.simple.exception.FavoriteContactNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "FAVORITE_CONTACT_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<Object> handleTransactionNotFound(TransactionNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "ACCESS_DENIED", ex.getMessage());
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<Object> handleApp(AppException ex) {
        return build(HttpStatus.BAD_REQUEST, "APP_RULE_VIOLATION", ex.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<Object> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return build(HttpStatus.CONFLICT, "CONCURRENT_UPDATE_CONFLICT",
                "This wallet was updated concurrently. Safe to retry.");
    }

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<Object> handleUnreadable(org.springframework.http.converter.HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "Request body is missing or not valid JSON");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneric(Exception ex) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong on our side.");
    }

    private ResponseEntity<Object> build(HttpStatus status, String error, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", error);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
