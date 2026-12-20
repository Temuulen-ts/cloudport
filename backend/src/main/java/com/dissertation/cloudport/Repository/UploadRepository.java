package com.dissertation.cloudport.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.dissertation.cloudport.model.UploadCompleteRequest;
import java.util.UUID;

@Repository
public class UploadRepository {
    private JdbcTemplate dbHandler;

    public UploadRepository(JdbcTemplate jdbcTemplate) {
        this.dbHandler = jdbcTemplate;
    }

    public boolean isFileExists(String owner_id, String file_name) {
        String query = """
                SELECT COUNT(*) FROM files
                WHERE file_name = ? and owner_id = ?;
                            """;
        Integer count = dbHandler.queryForObject(query, Integer.class, file_name, owner_id);
        return count != null && count > 0;
    }

    public int insertIntoFile(UploadCompleteRequest req, String owner_id, LocalDateTime upLocalDateTime) {
        String file_id = UUID.randomUUID().toString();
        String query = """
                INSERT INTO files (id ,owner_id, file_name, file_type, uploaded_at, size_bytes, b2_path)
                VALUES (?,?,?,?,?,?,?);
                """;

        return dbHandler.update(
                query,
                file_id,
                owner_id,
                req.getFileName(),
                req.getType(),
                upLocalDateTime,
                req.getSize(),
                req.getKey());
    }

    public List<Map<String, String>> getUploads(String id) {
        String sql = """
                    SELECT id, file_name
                    FROM files
                    WHERE owner_id = ?
                """;

        return dbHandler.query(
                sql,
                (rs, rowNum) -> Map.of(
                        "file_id", rs.getString("id"),
                        "file_name", rs.getString("file_name")),
                id);
    }

    public Map<String, Object> getFileById(String file_id) {
        String sql = """
                SELECT owner_id, size_bytes, b2_path FROM files WHERE id = ?;
                """;
        return dbHandler.queryForMap(sql, file_id);
    }

    public int deleteById(String file_id) {
        String sql = """
                DELETE FROM files where id = ?;
                """;
        return dbHandler.update(sql, file_id);

    }

}
