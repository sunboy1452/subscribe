package com.yueguanji.backend.auth;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(-1)
public class AdminSessionSchemaMigration implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminSessionSchemaMigration.class);
    private final DataSource dataSource;

    public AdminSessionSchemaMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            Set<String> legacyForeignKeys = new LinkedHashSet<>();
            try (ResultSet keys = connection.getMetaData().getImportedKeys(connection.getCatalog(), null, "admin_sessions")) {
                while (keys.next()) {
                    if ("admin_accounts".equalsIgnoreCase(keys.getString("PKTABLE_NAME"))) {
                        legacyForeignKeys.add(keys.getString("FK_NAME"));
                    }
                }
            }
            if (legacyForeignKeys.isEmpty()) return;
            try (Statement statement = connection.createStatement()) {
                for (String key : legacyForeignKeys) {
                    if (key == null || key.isBlank()) continue;
                    String escapedKey = key.replace("`", "``");
                    statement.execute("ALTER TABLE `admin_sessions` DROP FOREIGN KEY `" + escapedKey + "`");
                }
            }
            log.info("Updated legacy admin session references to use employee user IDs.");
        }
    }
}
