package com.connect.myapp.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class DatabaseMigrationConfig {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void dropOldConstraints() {
        try {
            // Drop the old enum check constraint that Hibernate might have created
            // and is now outdated because we added new enum values.
            jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS users_academic_level_check");
            System.out.println("Successfully dropped constraint users_academic_level_check");
        } catch (Exception e) {
            System.err.println("Failed to drop constraint: " + e.getMessage());
        }
    }
}
