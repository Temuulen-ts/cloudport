package com.dissertation.cloudport.Repository;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TeamRepository {
    private final JdbcTemplate dbHandler;

    public TeamRepository(JdbcTemplate sJdbcTemplate) {
        this.dbHandler = sJdbcTemplate;
    }

    public int createTeam(String teamName, String adminId) {
        String team_id = UUID.randomUUID().toString();
        String sql = """
                INSERT INTO teams (id, admin_id, `name`)
                VALUES (?,?,?);
                """;
        return dbHandler.update(
                sql,
                team_id,
                adminId,
                teamName);
    }

    public boolean isAlreadyMember(String memberId, String teamId) {
        String sql = """
                SELECT COUNT(*) FROM team_members
                WHERE team_id = ? AND member_id = ?;
                """;
        Integer count = dbHandler.queryForObject(sql, Integer.class, teamId, memberId);
        return count != null && count > 0;
    }

    public int addTeamMember(String teamId, String memberId) {
        String sql = """
                INSERT INTO team_members (team_id, member_id)
                VALUES (?,?);
                """;
        return dbHandler.update(
                sql, teamId, memberId);
    }

    public List<String> getMembers(String teamId) {
        String sql = """
                SELECT
                    u.email
                FROM users u
                INNER JOIN team_members tm ON u.id = tm.member_id
                WHERE tm.team_id = ?
                """;

        return dbHandler.query(sql, (rs, rowNum) -> rs.getString("email"), teamId);
    }

    public int deleteMember(String userId, String teamId) {
        String sql = """
                DELETE FROM team_members
                WHERE team_id = ? AND member_id = ?;
                """;
        return dbHandler.update(sql,
                teamId, userId);
    }

    public List<Map<String, Object>> getUserTeams(String userId) {
        String sql = """


                SELECT
                    t.id,
                    t.name,
                    t.admin_id,
                    t.created_at,
                    'ADMIN' AS role
                FROM teams t
                WHERE t.admin_id = ?

                UNION

                SELECT
                    t.id,
                    t.name,
                    t.admin_id,
                    t.created_at,
                    'MEMBER' AS role
                FROM teams t
                INNER JOIN team_members tm ON t.id = tm.team_id
                WHERE tm.member_id = ?

                ;
                                """;

        return dbHandler.queryForList(sql, userId, userId);
    }

    public int shareFileToTeam(String file_id, String team_id) {
        String sql = """
                INSERT INTO team_shares (team_id, file_id) VALUES (?,?);
                """;
        return dbHandler.update(sql, team_id, file_id);
    }

    public List<Map<String, Object>> getFilesSharedViaTeams(String userId) {
        String sql = """
                    SELECT
                        f.id,
                        f.file_name,
                        f.file_type,
                        f.size_bytes,
                        f.uploaded_at,
                        f.b2_path,
                        t.name AS team_name,
                        ts.team_id
                    FROM files f
                    INNER JOIN team_shares ts ON f.id = ts.file_id
                    INNER JOIN teams t ON ts.team_id = t.id
                    INNER JOIN team_members tm ON t.id = tm.team_id
                    WHERE tm.member_id = ?;
                """;
        return dbHandler.queryForList(sql, userId);
    }

    public void leaveTeamAsMember(String user_id, String team_id) {
        String sql = """
                DELETE FROM team_members WHERE member_id = ? AND team_id = ?;
                """;
        dbHandler.update(sql, user_id, team_id);
    }

    public void leaveTeamAsAdmin(String user_id, String team_id) {
        String sql = """
                DELETE FROM teams WHERE id = ? AND admin_id = ?;
                        """;
        dbHandler.update(sql, team_id, user_id);
    }

    public List<Map<String, Object>> getFiles(String user_id) {
        String sql = """
                                            SELECT
                                f.file_name,
                u.email AS uploader_email,
                                t.name AS team_name
                            FROM team_shares ts
                            INNER JOIN files f ON ts.file_id = f.id
                            INNER JOIN users u ON f.owner_id = u.id
                            INNER JOIN teams t ON ts.team_id = t.id
                            INNER JOIN team_members tm ON t.id = tm.team_id
                            WHERE tm.member_id = ? ;
                                            """;

        return dbHandler.queryForList(sql, user_id);
    }

}
