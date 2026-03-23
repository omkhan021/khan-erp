package com.khantrader.erp.core.exception;

/**
 * Exception thrown when a requested entity cannot be found in the database.
 *
 * <p>This exception maps to HTTP 404 Not Found via
 * {@link ErrorCode#ENTITY_NOT_FOUND}.</p>
 *
 * <p>Typical usage:</p>
 * <pre>{@code
 * CompanyEntity company = companyRepository.findById(id)
 *     .orElseThrow(() -> new EntityNotFoundException("Company", id));
 * }</pre>
 */
public class EntityNotFoundException extends ErpException {

    /**
     * Constructs an exception for a named entity type and its identifier.
     *
     * @param entityName the simple class name or human-readable entity type (e.g., "Company")
     * @param id         the identifier that was not found
     */
    public EntityNotFoundException(String entityName, Object id) {
        super(ErrorCode.ENTITY_NOT_FOUND,
                String.format("%s with id '%s' was not found", entityName, id));
    }

    /**
     * Constructs an exception with a fully custom message.
     *
     * @param message human-readable description of what was not found
     */
    public EntityNotFoundException(String message) {
        super(ErrorCode.ENTITY_NOT_FOUND, message);
    }

    /**
     * Constructs an exception for a named entity type, field, and value.
     *
     * @param entityName  the entity type name
     * @param fieldName   the field used in the lookup
     * @param fieldValue  the field value that was not found
     */
    public EntityNotFoundException(String entityName, String fieldName, Object fieldValue) {
        super(ErrorCode.ENTITY_NOT_FOUND,
                String.format("%s with %s '%s' was not found", entityName, fieldName, fieldValue));
    }
}
