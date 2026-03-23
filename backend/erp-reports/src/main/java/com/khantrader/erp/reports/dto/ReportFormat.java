package com.khantrader.erp.reports.dto;

/**
 * Enumeration of supported report output formats for the Khan Trader ERP reporting module.
 *
 * <p>JasperReports is used as the underlying engine. The format determines which
 * JasperReports exporter is used and what MIME type is returned in the HTTP response.</p>
 */
public enum ReportFormat {

    /**
     * Adobe PDF format. Uses {@code JRPdfExporter} from JasperReports.
     * MIME type: {@code application/pdf}
     */
    PDF("application/pdf", ".pdf"),

    /**
     * Microsoft Excel XLSX format. Uses {@code JRXlsxExporter} from JasperReports.
     * MIME type: {@code application/vnd.openxmlformats-officedocument.spreadsheetml.sheet}
     */
    EXCEL("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx");

    /** The MIME content type for HTTP response headers. */
    private final String contentType;

    /** The file extension for the generated report file. */
    private final String fileExtension;

    ReportFormat(String contentType, String fileExtension) {
        this.contentType = contentType;
        this.fileExtension = fileExtension;
    }

    /**
     * Returns the MIME content type for this format.
     *
     * @return MIME type string (e.g., {@code "application/pdf"})
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * Returns the file extension including the leading dot.
     *
     * @return file extension (e.g., {@code ".pdf"} or {@code ".xlsx"})
     */
    public String getFileExtension() {
        return fileExtension;
    }
}
