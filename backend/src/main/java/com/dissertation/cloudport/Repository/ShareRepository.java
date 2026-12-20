package com.dissertation.cloudport.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.dissertation.cloudport.utils.ExceptionHandler;


@Repository
public class ShareRepository {
    private JdbcTemplate dbHandler;

    public ShareRepository(JdbcTemplate dbHandler) {
        this.dbHandler = dbHandler;
    }

    public String getFileIdByName(String name) {
        String sql = """
                SELECT id
                FROM files
                WHERE file_name = ?;
                """;

        try {
            return dbHandler.queryForObject(sql, String.class, name);
        } catch (Exception e) {
            return null;
        }
    }

    public int shareFile(String owner_id, String share_with_id, String file_id) throws ExceptionHandler {
        try {
            String file_share_id = UUID.randomUUID().toString();
            String sql = """
                        INSERT INTO file_shares (id, file_id, owner_id, shared_with_id)
                        VALUES (?,?,?,?);
                    """;
            return dbHandler.update(
                    sql,
                    file_share_id,
                    file_id,
                    owner_id,
                    share_with_id);
        } catch (Exception exception) {
            throw new ExceptionHandler("Already Shared the file");
        }
    }

    public String getFileIdByFileName(String file_name, String owner_id) {
        String sql = """
                SELECT id
                FROM files
                WHERE file_name = ? AND owner_id = ?
                        """;

        return dbHandler.queryForObject(sql, String.class, file_name, owner_id);
    }

    public List<Map<String, String>> getSharedFilesWithMe(String user_id) {
        String sql = """
                SELECT f.file_name, u.email
                FROM files f
                JOIN file_shares fs ON f.id = fs.file_id
                JOIN users u ON f.owner_id = u.id
                WHERE fs.shared_with_id = ?;
                """;

        return dbHandler.query(
                sql,
                (rs, rowNum) -> {
                    Map<String, String> row = new HashMap<>();
                    row.put("file_name", rs.getString("file_name"));
                    row.put("email", rs.getString("email"));
                    return row;
                },
                user_id);
    }

    public boolean isTeamExists(String adminId, String name) {
        String sql = "SELECT COUNT(*) FROM teams WHERE name = ? AND admin_id = ?";
        Integer count = dbHandler.queryForObject(sql, Integer.class, name, adminId);
        return count != null && count > 0;
    }

    public boolean isMember(String id, String team_name) {
        String sql = """
                SELECT COUNT(*)
                FROM team_members tm
                INNER JOIN teams t ON tm.team_id = t.id
                WHERE tm.member_id = ? AND t.name = ?
                """;
        Integer count = dbHandler.queryForObject(sql, Integer.class, id, team_name);
        return count != null && count > 0;
    }

    public int shareFileToTeam(String file_id, String team_id) {
        String team_share_id = UUID.randomUUID().toString();
        String sql = """
                INSERT INTO team_shares (id, team_id, file_id) VALUES (?,?,?);
                """;
        return dbHandler.update(sql, team_share_id, team_id, file_id);
    }

    public String getTeamIdByName(String admin_id, String team_name) {
        String sql = """
                                SELECT DISTINCT t.id
                FROM teams t
                LEFT JOIN team_members tm ON t.id = tm.team_id
                WHERE (t.admin_id = ?
                   OR tm.member_id = ?)
                AND t.name = ?;
                                        """;

        return dbHandler.queryForObject(sql, String.class, admin_id, admin_id, team_name);
    }

    public boolean isTeamShareExists(String file_id, String team_id) {
        String sql = """
                SELECT COUNT(*) FROM team_shares WHERE team_id = ? AND file_id = ?;
                """;
        Integer count = dbHandler.queryForObject(sql, Integer.class, team_id, file_id);
        return count != null && count > 0;
    }
}
