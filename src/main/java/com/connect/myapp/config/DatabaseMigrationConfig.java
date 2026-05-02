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
    public void runMigrations() {
        // 1. Drop old academic level check
        try {
            jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS users_academic_level_check");
            System.out.println("Successfully dropped constraint users_academic_level_check");
        } catch (Exception e) {
            System.err.println("Failed to drop academic level constraint: " + e.getMessage());
        }

        // 2. Fix Resource Votes Foreign Key (CASCADE)
        try {
            // Drop the specific constraint reported by the user
            jdbcTemplate.execute("ALTER TABLE resource_votes DROP CONSTRAINT IF EXISTS fkgrevq8nuvsawe4kxaf11pd3f3");
            // Add a clean one with CASCADE
            jdbcTemplate.execute("ALTER TABLE resource_votes ADD CONSTRAINT fk_resource_votes_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
            System.out.println("Successfully updated resource_votes foreign key to CASCADE");
        } catch (Exception e) {
            System.err.println("Note: resource_votes FK update skipped (likely already fixed or constraint name differs): " + e.getMessage());
        }

        // 3. Fix Announcement Likes (CASCADE)
        try {
            jdbcTemplate.execute("ALTER TABLE announcement_likes DROP CONSTRAINT IF EXISTS fk_ann_likes_user");
            jdbcTemplate.execute("ALTER TABLE announcement_likes ADD CONSTRAINT fk_ann_likes_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
        } catch (Exception e) {}

        // 4. Fix Announcement Comments (CASCADE)
        try {
            jdbcTemplate.execute("ALTER TABLE announcement_comments DROP CONSTRAINT IF EXISTS fk_ann_comments_user");
            jdbcTemplate.execute("ALTER TABLE announcement_comments ADD CONSTRAINT fk_ann_comments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
        } catch (Exception e) {}

        // 5. Fix User Subjects (CASCADE)
        try {
            jdbcTemplate.execute("ALTER TABLE user_subject DROP CONSTRAINT IF EXISTS fk_user_subject_user");
            jdbcTemplate.execute("ALTER TABLE user_subject ADD CONSTRAINT fk_user_subject_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
        } catch (Exception e) {}

        // 6. Fix Social Links (CASCADE)
        try {
            // Drop the specific constraint reported by the user
            jdbcTemplate.execute("ALTER TABLE social_link DROP CONSTRAINT IF EXISTS fk8cuvatbyvlegnbrdgq7ss9veg");
            jdbcTemplate.execute("ALTER TABLE social_link ADD CONSTRAINT fk_social_link_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
        } catch (Exception e) {}

        // 7. Fix Projects (CASCADE)
        try {
            jdbcTemplate.execute("ALTER TABLE project DROP CONSTRAINT IF EXISTS fk_project_user");
            jdbcTemplate.execute("ALTER TABLE project ADD CONSTRAINT fk_project_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
        } catch (Exception e) {}

        // 8. Fix User Skills (CASCADE)
        try {
            jdbcTemplate.execute("ALTER TABLE user_skill DROP CONSTRAINT IF EXISTS fk_user_skill_user");
            jdbcTemplate.execute("ALTER TABLE user_skill ADD CONSTRAINT fk_user_skill_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");
        } catch (Exception e) {}
    }
}
