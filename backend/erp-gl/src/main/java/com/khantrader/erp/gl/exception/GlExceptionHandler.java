package com.khantrader.erp.gl.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.stream.Collectors;

/**
 * Translates GL module exceptions into RFC 7807 {@link ProblemDetail} responses.
 */
@RestControllerAdvice(basePackages = "com.khantrader.erp.gl")
@Slf4j
public class GlExceptionHandler {

    @ExceptionHandler(GlResourceNotFoundException.class)
    public ProblemDetail handleNotFound(GlResourceNotFoundException ex) {
        log.warn("GL resource not found: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setType(URI.create("https://khantrader.com/errors/gl/not-found"));
        return pd;
    }

    @ExceptionHandler(AccountCodeDuplicateException.class)
    public ProblemDetail handleDuplicate(AccountCodeDuplicateException ex) {
        log.warn("Duplicate account code: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setType(URI.create("https://khantrader.com/errors/gl/duplicate-account-code"));
        return pd;
    }

    @ExceptionHandler(JournalNotBalancedException.class)
    public ProblemDetail handleUnbalanced(JournalNotBalancedException ex) {
        log.warn("Unbalanced journal: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        pd.setType(URI.create("https://khantrader.com/errors/gl/journal-not-balanced"));
        return pd;
    }

    @ExceptionHandler(FiscalPeriodClosedException.class)
    public ProblemDetail handlePeriodClosed(FiscalPeriodClosedException ex) {
        log.warn("Fiscal period closed: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        pd.setType(URI.create("https://khantrader.com/errors/gl/fiscal-period-closed"));
        return pd;
    }

    @ExceptionHandler(InvalidJournalStatusException.class)
    public ProblemDetail handleInvalidStatus(InvalidJournalStatusException ex) {
        log.warn("Invalid journal status transition: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setType(URI.create("https://khantrader.com/errors/gl/invalid-journal-status"));
        return pd;
    }

    @ExceptionHandler(GlException.class)
    public ProblemDetail handleGenericGlException(GlException ex) {
        log.error("GL module error: {}", ex.getMessage(), ex);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setType(URI.create("https://khantrader.com/errors/gl/general"));
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("GL validation failed: {}", detail);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        pd.setType(URI.create("https://khantrader.com/errors/gl/validation"));
        return pd;
    }
}
