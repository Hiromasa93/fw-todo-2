package com.example.todoapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
@EnableAsync
public class TodoappApplication {

	@Bean
	ApplicationRunner ensureDeletedAtColumn(JdbcTemplate jdbcTemplate) {
		return args -> {
			Integer enabledColumnCount = jdbcTemplate.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
							+ "AND TABLE_NAME = 'users' AND COLUMN_NAME = 'enabled'", Integer.class);
			if (enabledColumnCount != null && enabledColumnCount == 0) {
				jdbcTemplate.execute("ALTER TABLE users ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE");
			}
			Integer ownerColumnCount = jdbcTemplate.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
							+ "AND TABLE_NAME = 'todos' AND COLUMN_NAME = 'owner_id'", Integer.class);
			if (ownerColumnCount != null && ownerColumnCount == 0) {
				jdbcTemplate.execute("ALTER TABLE todos ADD COLUMN owner_id BIGINT NULL");
				jdbcTemplate.execute("UPDATE todos SET owner_id = (SELECT id FROM users ORDER BY id LIMIT 1) WHERE owner_id IS NULL");
			}
			Integer columnCount = jdbcTemplate.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
							+ "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' "
							+ "AND COLUMN_NAME = 'deleted_at'",
					Integer.class);
			if (columnCount != null && columnCount == 0) {
				jdbcTemplate.execute("ALTER TABLE todos ADD COLUMN deleted_at DATETIME NULL");
			}
			Integer pinnedColumnCount = jdbcTemplate.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
							+ "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' "
							+ "AND COLUMN_NAME = 'pinned'",
					Integer.class);
			if (pinnedColumnCount != null && pinnedColumnCount == 0) {
				jdbcTemplate.execute("ALTER TABLE todos ADD COLUMN pinned BOOLEAN NOT NULL DEFAULT FALSE");
			}
			Integer completedAtColumnCount = jdbcTemplate.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
							+ "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' "
							+ "AND COLUMN_NAME = 'completed_at'",
					Integer.class);
			if (completedAtColumnCount != null && completedAtColumnCount == 0) {
				jdbcTemplate.execute("ALTER TABLE todos ADD COLUMN completed_at DATETIME NULL");
				jdbcTemplate.update("UPDATE todos SET completed_at = ? "
						+ "WHERE id = 1 AND completed = true AND completed_at IS NULL", "2026-04-05 00:00:00");
			}
		};
	}

	public static void main(String[] args) {
		SpringApplication.run(TodoappApplication.class, args);
	}

}
