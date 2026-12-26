package com.blissapex.hrsp.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Set;

/**
 * Ensures existing MySQL deployments widen PII columns to VARCHAR(255) before
 * AES-256-GCM encrypted values are written, since Hibernate ddl-auto=update
 * does not always widen existing VARCHAR column lengths.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class SensitiveColumnMigrationRunner implements CommandLineRunner {

    private static final Set<String> TARGET_COLUMNS = Set.of(
            "national_id",
            "bank_account_number",
            "ifsc_code"
    );

    private final DataSource dataSource;

    @Override
    public void run(String... args) {
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase().contains("mysql")) {
                return;
            }
            String sql = """
                    SELECT COLUMN_NAME, CHARACTER_MAXIMUM_LENGTH
                    FROM INFORMATION_SCHEMA.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'employees'
                      AND COLUMN_NAME IN ('national_id', 'bank_account_number', 'ifsc_code')
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String columnName = rs.getString("COLUMN_NAME");
                    long maxLen = rs.getLong("CHARACTER_MAXIMUM_LENGTH");
                    if (TARGET_COLUMNS.contains(columnName) && maxLen > 0 && maxLen < 255) {
                        try (Statement alter = conn.createStatement()) {
                            alter.execute("ALTER TABLE employees MODIFY COLUMN " + columnName + " VARCHAR(255) NULL");
                            log.info("Widened employees.{} from VARCHAR({}) to VARCHAR(255) for encrypted PII storage",
                                    columnName, maxLen);
                        }
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("Skipped PII column length check: {}", ex.getMessage());
        }
    }
}
