package com.khantrader.erp.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 documentation configuration for the Khan Trader ERP API.
 *
 * <p>Configures the Swagger UI and OpenAPI specification metadata including:</p>
 * <ul>
 *   <li>API title, description, version, and contact information</li>
 *   <li>JWT Bearer token security scheme for protected endpoints</li>
 *   <li>Server URLs for development and production environments</li>
 * </ul>
 *
 * <p>The Swagger UI is accessible at {@code /swagger-ui.html} and the raw OpenAPI
 * JSON spec at {@code /v3/api-docs}.</p>
 *
 * <p>To authenticate in Swagger UI:</p>
 * <ol>
 *   <li>Call {@code POST /api/v1/auth/login} to obtain a token.</li>
 *   <li>Click the "Authorize" button and enter {@code Bearer <your-token>}.</li>
 * </ol>
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Khan Trader ERP API",
                version = "1.0.0",
                description = """
                        Enterprise Resource Planning System for Khan Trader.

                        This API provides endpoints for all ERP modules:
                        - **Auth**: Authentication, authorisation, and user management
                        - **GL**: General Ledger, Chart of Accounts, Journal Entries
                        - **AP**: Accounts Payable, Vendor Invoices, Payments
                        - **AR**: Accounts Receivable, Customer Invoices, Receipts
                        - **FA**: Fixed Assets, Depreciation, Disposals
                        - **MM**: Materials Management, Inventory, Stock Movements
                        - **Procurement**: Purchase Orders, RFQs, Goods Receipt
                        - **Sales**: Sales Orders, Quotations, Deliveries
                        - **Manufacturing**: BOM, Work Orders, Production
                        - **HR**: Employees, Payroll, Leave Management
                        - **Training**: Training Programs, Enrollments, Certifications
                        - **Reports**: PDF and Excel report generation

                        **Authentication**: Use JWT Bearer tokens. Obtain tokens from `POST /api/v1/auth/login`.
                        """,
                contact = @Contact(
                        name = "Khan Trader IT Department",
                        email = "it@khantrader.com"
                ),
                license = @License(
                        name = "Proprietary",
                        url = "https://www.khantrader.com"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Local Development Server"),
                @Server(url = "https://erp.khantrader.com", description = "Production Server")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        description = "JWT Bearer Token authentication. Obtain a token from POST /api/v1/auth/login.",
        scheme = "bearer",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}
