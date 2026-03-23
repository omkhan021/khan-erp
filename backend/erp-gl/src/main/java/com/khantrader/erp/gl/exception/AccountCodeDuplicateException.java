package com.khantrader.erp.gl.exception;

/**
 * Thrown when an account code already exists for the same company.
 */
public class AccountCodeDuplicateException extends GlException {

    public AccountCodeDuplicateException(String accountCode, Long companyId) {
        super(String.format(
                "Account code '%s' already exists for company %d.", accountCode, companyId));
    }
}
