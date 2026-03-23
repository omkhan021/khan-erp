package com.khantrader.erp.reports.service;

import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.reports.dto.ReportFormat;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.*;

/**
 * Service responsible for generating ERP reports in PDF and Excel formats using JasperReports.
 *
 * <p>Report templates ({@code .jasper} compiled files) are loaded from the classpath
 * under {@code /reports/}. Each report is identified by its name, and the compiled
 * template file is expected at {@code /reports/<reportName>.jasper}.</p>
 *
 * <p>Report parameters are passed directly to JasperFillManager. If the parameter map
 * contains a {@code "dataSource"} key with a {@code Collection} value, it is wrapped
 * in a {@link JRBeanCollectionDataSource}. If the map contains a {@code "rows"} key
 * with a {@code Collection<Map>} value, a {@link JRMapCollectionDataSource} is used.
 * Otherwise, an empty data source is used (suitable for reports that query their own
 * data via a JDBC connection or subreports).</p>
 *
 * <p>Thread safety: JasperReports fill and export operations are thread-safe when
 * using separate {@link JasperPrint} instances per call. This service creates a new
 * {@code JasperPrint} on each invocation, making it safe for concurrent use.</p>
 */
@Slf4j
@Service
public class ReportService {

    /** Classpath prefix where compiled JasperReports templates are stored. */
    private static final String REPORTS_CLASSPATH_PREFIX = "reports/";

    /** Extension for compiled JasperReports template files. */
    private static final String JASPER_EXTENSION = ".jasper";

    /**
     * Generates a report in the specified format and returns its content as a byte array.
     *
     * <p>The method:</p>
     * <ol>
     *   <li>Loads the compiled {@code .jasper} template from the classpath.</li>
     *   <li>Builds a {@link JRDataSource} from the parameters.</li>
     *   <li>Fills the report using {@link JasperFillManager}.</li>
     *   <li>Exports to the requested format using the appropriate JasperReports exporter.</li>
     * </ol>
     *
     * @param reportName the name of the report (without path or extension),
     *                   e.g., {@code "trial_balance"} maps to {@code /reports/trial_balance.jasper}
     * @param params     a map of report parameters passed to JasperFillManager;
     *                   may include a {@code "dataSource"} or {@code "rows"} key for data
     * @param format     the desired output format ({@link ReportFormat#PDF} or {@link ReportFormat#EXCEL})
     * @return the rendered report content as a byte array
     * @throws ErpException with {@link ErrorCode#REPORT_GENERATION_ERROR} if the template
     *                      is not found or report generation fails for any reason
     */
    public byte[] generateReport(String reportName, Map<String, Object> params, ReportFormat format) {
        log.info("Generating report '{}' in {} format", reportName, format);

        String templatePath = REPORTS_CLASSPATH_PREFIX + reportName + JASPER_EXTENSION;

        try (InputStream templateStream = loadTemplate(templatePath)) {

            JasperReport jasperReport = (JasperReport) JRLoader.loadObject(templateStream);
            JRDataSource dataSource = buildDataSource(params);
            Map<String, Object> reportParams = prepareParameters(params);

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport, reportParams, dataSource);

            byte[] output = exportReport(jasperPrint, format);
            log.info("Report '{}' generated successfully: {} bytes", reportName, output.length);
            return output;

        } catch (ErpException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to generate report '{}': {}", reportName, e.getMessage(), e);
            throw new ErpException(ErrorCode.REPORT_GENERATION_ERROR,
                    "Failed to generate report '" + reportName + "': " + e.getMessage(), e);
        }
    }

    /**
     * Exports a filled {@link JasperPrint} to the specified format.
     *
     * @param jasperPrint the filled report object
     * @param format      the target output format
     * @return the exported content as a byte array
     * @throws JRException if the export fails
     */
    private byte[] exportReport(JasperPrint jasperPrint, ReportFormat format) throws JRException {
        return switch (format) {
            case PDF -> exportToPdf(jasperPrint);
            case EXCEL -> exportToExcel(jasperPrint);
        };
    }

    /**
     * Exports the filled report to PDF using {@link JRPdfExporter}.
     *
     * @param jasperPrint the filled report
     * @return PDF content as bytes
     * @throws JRException if PDF export fails
     */
    private byte[] exportToPdf(JasperPrint jasperPrint) throws JRException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        JRPdfExporter exporter = new JRPdfExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));

        SimplePdfExporterConfiguration configuration = new SimplePdfExporterConfiguration();
        configuration.setCompressed(true);
        configuration.setMetadataCreator("Khan Trader ERP");
        exporter.setConfiguration(configuration);

        exporter.exportReport();
        return outputStream.toByteArray();
    }

    /**
     * Exports the filled report to Excel XLSX format using {@link JRXlsxExporter}.
     *
     * @param jasperPrint the filled report
     * @return XLSX content as bytes
     * @throws JRException if Excel export fails
     */
    private byte[] exportToExcel(JasperPrint jasperPrint) throws JRException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        JRXlsxExporter exporter = new JRXlsxExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));

        SimpleXlsxReportConfiguration reportConfig = new SimpleXlsxReportConfiguration();
        reportConfig.setOnePagePerSheet(false);
        reportConfig.setRemoveEmptySpaceBetweenRows(true);
        reportConfig.setRemoveEmptySpaceBetweenColumns(true);
        reportConfig.setWhitePageBackground(false);
        reportConfig.setDetectCellType(true);
        exporter.setConfiguration(reportConfig);

        exporter.exportReport();
        return outputStream.toByteArray();
    }

    /**
     * Loads the JasperReports template from the classpath.
     *
     * @param templatePath the classpath path to the {@code .jasper} file
     * @return an open {@link InputStream} for the template
     * @throws ErpException if the template resource cannot be found
     */
    private InputStream loadTemplate(String templatePath) {
        try {
            ClassPathResource resource = new ClassPathResource(templatePath);
            if (!resource.exists()) {
                throw new ErpException(ErrorCode.REPORT_GENERATION_ERROR,
                        "Report template not found on classpath: " + templatePath);
            }
            return resource.getInputStream();
        } catch (ErpException e) {
            throw e;
        } catch (Exception e) {
            throw new ErpException(ErrorCode.REPORT_GENERATION_ERROR,
                    "Failed to load report template '" + templatePath + "': " + e.getMessage(), e);
        }
    }

    /**
     * Builds a {@link JRDataSource} from the report parameters map.
     *
     * <p>Priority:</p>
     * <ol>
     *   <li>If {@code params} contains key {@code "dataSource"} with a {@link Collection},
     *       wraps it in a {@link JRBeanCollectionDataSource}.</li>
     *   <li>If {@code params} contains key {@code "rows"} with a {@code Collection<Map>},
     *       wraps it in a {@link JRMapCollectionDataSource}.</li>
     *   <li>Otherwise returns an {@link JREmptyDataSource} (no data rows).</li>
     * </ol>
     *
     * @param params the report parameters map
     * @return the appropriate JasperReports data source
     */
    @SuppressWarnings("unchecked")
    private JRDataSource buildDataSource(Map<String, Object> params) {
        if (params == null) {
            return new JREmptyDataSource();
        }

        Object dataSourceObj = params.get("dataSource");
        if (dataSourceObj instanceof Collection<?> beanCollection) {
            return new JRBeanCollectionDataSource(beanCollection);
        }

        Object rowsObj = params.get("rows");
        if (rowsObj instanceof Collection<?> rowCollection) {
            Collection<Map<String, ?>> rows = (Collection<Map<String, ?>>) rowCollection;
            return new JRMapCollectionDataSource(rows);
        }

        return new JREmptyDataSource();
    }

    /**
     * Prepares the parameter map for JasperFillManager by removing the special
     * {@code "dataSource"} and {@code "rows"} keys (those are handled separately
     * as the data source, not as report parameters).
     *
     * @param params the original parameter map from the caller
     * @return a clean parameter map suitable for JasperFillManager
     */
    private Map<String, Object> prepareParameters(Map<String, Object> params) {
        if (params == null) {
            return new HashMap<>();
        }
        Map<String, Object> reportParams = new HashMap<>(params);
        reportParams.remove("dataSource");
        reportParams.remove("rows");
        return reportParams;
    }
}
