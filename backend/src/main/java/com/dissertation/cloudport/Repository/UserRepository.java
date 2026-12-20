package com.dissertation.cloudport.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.dissertation.cloudport.dto.UserDto;
import com.dissertation.cloudport.model.User;

@Repository
public class UserRepository {
    private JdbcTemplate dbHandler;

    private final RowMapper<User> userRowMapper = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getString("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setCreated_at(rs.getTimestamp("created_at").toLocalDateTime());
        user.setPassword_hash(rs.getString("password_hash"));
        user.setStorage_bytes(rs.getLong("storage_bytes"));
        user.setUsed_bytes(rs.getLong("used_bytes"));
        return user;
    };

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.dbHandler = jdbcTemplate;
    }

    public int createUser(User user) {
        String query = "INSERT INTO users (id, username, email, created_at, password_hash) VALUES (?,?,?,?,?)";
        return dbHandler.update(
                query,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getCreated_at(),
                user.getPassword_hash());
    }

    public Optional<User> findById(String id) {
        String sql = "SELECT * FROM users WHERE id = ?";

        try {
            User user = dbHandler.queryForObject(sql, userRowMapper, id);
            return Optional.of(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<UserDto> getAllUsers() {
        String sql = "SELECT username, email FROM users";

        return dbHandler.query(sql, (rs, rowNum) -> {
            UserDto user = new UserDto();
            user.setUsername(rs.getString("username"));
            user.setEmail(rs.getString("email"));
            return user;
        });
    }

    public int updateUser(String id, Map<String, Object> update) {
        StringBuilder sql = new StringBuilder("UPDATE users SET ");
        List<Object> params = new ArrayList<>();

        update.forEach((field, value) -> {
            sql.append(field).append(" = ?, ");
            params.add(value);
        });

        sql.setLength(sql.length() - 2);
        sql.append(" WHERE id = ?");
        params.add(id);

        return dbHandler.update(sql.toString(), params.toArray());
    }

    public int deleteUser(String id) {
        String sql = "DELETE FROM users WHERE id = ?";
        return dbHandler.update(sql, id);
    }

    public boolean existsByEmail(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        Integer count = dbHandler.queryForObject(sql, new Object[] { email }, Integer.class);
        return count != null && count > 0;
    }

    public User findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";

        try {
            return dbHandler.queryForObject(
                    sql,
                    new BeanPropertyRowMapper<>(User.class),
                    email);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    public String getUserIdByEmail(String email) {
        String sql = "SELECT id FROM users WHERE email = ?";
        return dbHandler.queryForObject(sql, String.class, email);
    }

    public int updateUsedStorage(String user_id, Long size_bytes, String operation ) {
        String sql = "UPDATE users SET used_bytes = used_bytes "+operation+" ? WHERE id = ? AND (used_bytes + ?) <= 5368709120; ";
        return dbHandler.update(sql,
                size_bytes,
                user_id,
                size_bytes);
    }

    

}