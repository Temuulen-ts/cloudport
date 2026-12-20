package com.dissertation.cloudport.Repository;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SearchRepository {
    private JdbcTemplate dbHandler;

    public SearchRepository(JdbcTemplate jbcdJdbcTemplate) {
        this.dbHandler = jbcdJdbcTemplate;
    }

    public List<Map<String, String>> search(String query, String email) {
        String sql = """
                SELECT id, file_name
                FROM files
                WHERE owner_id = (SELECT id FROM users WHERE email = ?)
                AND file_name LIKE ?
                """;

        return dbHandler.query(
                sql,
                (rs, rowNum) -> Map.of(
                        "file_id", rs.getString("id"),
                        "file_name", rs.getString("file_name")),
                email,
                "%" + query + "%");
    }
}