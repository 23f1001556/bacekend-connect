package com.connect.myapp.domain.Admin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/admin/seed")
public class DataSeederController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/users")
    public String seedUsers(@RequestParam(defaultValue = "1000") int count) {
        long startTime = System.currentTimeMillis();
        
        String sql = "INSERT INTO users (id, first_name, last_name, username, email, college_id, status, role, academic_level, auth_provider, created_at, updated_at, is_professional) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)";

        List<Object[]> batchArgs = new ArrayList<>();
        
        String[] levels = {"FOUNDATION", "DIPLOMA", "DEGREE", "BS_DEGREE"};
        
        for (int i = 0; i < count; i++) {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Object[] args = {
                UUID.randomUUID(),
                "Student",
                "#" + i,
                "user_" + suffix,
                "user_" + suffix + "@study.iitm.ac.in",
                "IITM_" + suffix,
                "ACTIVE",
                "NORMAL_USER",
                levels[i % levels.length],
                "GOOGLE"
            };
            batchArgs.add(args);
            
            // Execute in batches of 1000 for efficiency
            if (batchArgs.size() == 1000) {
                jdbcTemplate.batchUpdate(sql, batchArgs);
                batchArgs.clear();
            }
        }
        
        if (!batchArgs.isEmpty()) {
            jdbcTemplate.batchUpdate(sql, batchArgs);
        }

        long duration = System.currentTimeMillis() - startTime;
        return "Successfully seeded " + count + " users in " + duration + "ms";
    }

    @GetMapping("/cleanup")
    public String cleanup() {
        jdbcTemplate.update("DELETE FROM users WHERE email LIKE '%@study.iitm.ac.in' AND first_name = 'Student'");
        return "Cleanup complete. Dummy users removed.";
    }
}
