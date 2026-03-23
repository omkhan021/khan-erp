package com.khantrader.erp.core.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Generic paginated response wrapper for list endpoints.
 *
 * <p>Wraps Spring Data's {@link Page} into a serializable record that can be
 * returned directly from REST controllers. Provides the content list along with
 * pagination metadata.</p>
 *
 * <p>Usage:</p>
 * <pre>{@code
 * Page<InvoiceDto> page = invoiceService.findAll(pageable);
 * return PageResponse.of(page);
 * }</pre>
 *
 * @param <T> the type of elements in the page
 */
public record PageResponse<T>(

        /**
         * The list of items on the current page.
         */
        List<T> content,

        /**
         * Zero-based current page number.
         */
        int page,

        /**
         * Maximum number of items per page.
         */
        int size,

        /**
         * Total number of items across all pages.
         */
        long totalElements,

        /**
         * Total number of pages available.
         */
        int totalPages,

        /**
         * Whether this is the first page.
         */
        boolean first,

        /**
         * Whether this is the last page.
         */
        boolean last

) {
    /**
     * Constructs a {@code PageResponse} from a Spring Data {@link Page} object.
     *
     * @param page the Spring Data page
     * @param <T>  element type
     * @return a populated {@code PageResponse}
     */
    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
