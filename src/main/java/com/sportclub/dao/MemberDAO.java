package com.sportclub.dao;

import com.sportclub.config.Database;
import com.sportclub.model.Member;
import com.sportclub.model.MembershipType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MemberDAO implements GenericDAO<Member> {

    private static final String SELECT_BASE = """
            SELECT m.id, m.first_name, m.last_name, m.email, m.phone, m.age, m.membership_type, m.section_id,
                   s.name AS section_name
            FROM members m
            JOIN sections s ON s.id = m.section_id
            """;

    @Override
    public List<Member> findAll() {
        String sql = SELECT_BASE + " ORDER BY m.id";
        List<Member> members = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                members.add(mapMember(resultSet));
            }
            return members;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load members.", e);
        }
    }

    @Override
    public Optional<Member> findById(int id) {
        String sql = SELECT_BASE + " WHERE m.id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapMember(resultSet));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load member.", e);
        }
    }

    @Override
    public void create(Member entity) {
        String sql = """
                INSERT INTO members(first_name, last_name, email, phone, age, membership_type, section_id)
                VALUES(?,?,?,?,?,?,?)
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStatement(statement, entity);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSqlException(e, "Failed to add member.");
        }
    }

    @Override
    public void update(Member entity) {
        String sql = """
                UPDATE members
                SET first_name = ?, last_name = ?, email = ?, phone = ?, age = ?, membership_type = ?, section_id = ?
                WHERE id = ?
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStatement(statement, entity);
            statement.setInt(8, entity.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSqlException(e, "Failed to update member.");
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM members WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete member.", e);
        }
    }

    public List<Member> searchAndFilter(String query, Integer sectionId, MembershipType membershipType) {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append("""
                    AND (
                        LOWER(m.first_name) LIKE ? OR
                        LOWER(m.last_name) LIKE ? OR
                        LOWER(m.email) LIKE ?
                    )
                    """);
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }

        if (sectionId != null) {
            sql.append(" AND m.section_id = ? ");
            params.add(sectionId);
        }

        if (membershipType != null) {
            sql.append(" AND m.membership_type = ? ");
            params.add(membershipType.name());
        }

        sql.append(" ORDER BY m.id ");
        List<Member> result = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(mapMember(resultSet));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search members.", e);
        }
    }

    public boolean emailExists(String email, Integer excludeId) {
        String sql = "SELECT COUNT(*) FROM members WHERE email = ? " + (excludeId != null ? " AND id <> ? " : "");
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            if (excludeId != null) {
                statement.setInt(2, excludeId);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to validate member email.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM members";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count members.", e);
        }
    }

    private Member mapMember(ResultSet resultSet) throws SQLException {
        return new Member(
                resultSet.getInt("id"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getInt("age"),
                MembershipType.fromString(resultSet.getString("membership_type")),
                resultSet.getInt("section_id"),
                resultSet.getString("section_name")
        );
    }

    private void fillStatement(PreparedStatement statement, Member member) throws SQLException {
        statement.setString(1, member.getFirstName());
        statement.setString(2, member.getLastName());
        statement.setString(3, member.getEmail());
        statement.setString(4, member.getPhone());
        statement.setInt(5, member.getAge());
        statement.setString(6, member.getMembershipType().name());
        statement.setInt(7, member.getSectionId());
    }

    private RuntimeException mapSqlException(SQLException e, String defaultMessage) {
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        if (message.contains("unique") && message.contains("email")) {
            return new IllegalArgumentException("Duplicate email detected for members.");
        }
        if (message.contains("foreign key")) {
            return new IllegalArgumentException("Invalid section selected for this member.");
        }
        return new RuntimeException(defaultMessage, e);
    }
}
