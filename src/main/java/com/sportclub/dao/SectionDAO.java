package com.sportclub.dao;

import com.sportclub.config.Database;
import com.sportclub.model.Section;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SectionDAO implements GenericDAO<Section> {

    private static final String SELECT_BASE = """
            SELECT s.id, s.name, s.sport_type, s.monthly_price, s.trainer_id,
                   t.first_name || ' ' || t.last_name AS trainer_name
            FROM sections s
            JOIN trainers t ON t.id = s.trainer_id
            """;

    @Override
    public List<Section> findAll() {
        String sql = SELECT_BASE + " ORDER BY s.id";
        List<Section> sections = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                sections.add(mapSection(resultSet));
            }
            return sections;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load sections.", e);
        }
    }

    @Override
    public Optional<Section> findById(int id) {
        String sql = SELECT_BASE + " WHERE s.id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapSection(resultSet));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load section.", e);
        }
    }

    @Override
    public void create(Section entity) {
        String sql = "INSERT INTO sections(name, sport_type, monthly_price, trainer_id) VALUES(?,?,?,?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStatement(statement, entity);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSqlException(e, "Failed to add section.");
        }
    }

    @Override
    public void update(Section entity) {
        String sql = """
                UPDATE sections
                SET name = ?, sport_type = ?, monthly_price = ?, trainer_id = ?
                WHERE id = ?
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStatement(statement, entity);
            statement.setInt(5, entity.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSqlException(e, "Failed to update section.");
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM sections WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (message.contains("foreign key")) {
                throw new IllegalStateException("Cannot delete section because it has members assigned.");
            }
            throw new RuntimeException("Failed to delete section.", e);
        }
    }

    public List<Section> searchAndFilter(String query, Integer trainerId) {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(s.name) LIKE ? OR LOWER(s.sport_type) LIKE ?) ");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }

        if (trainerId != null) {
            sql.append(" AND s.trainer_id = ? ");
            params.add(trainerId);
        }

        sql.append(" ORDER BY s.id");
        List<Section> sections = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    sections.add(mapSection(resultSet));
                }
            }
            return sections;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search sections.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM sections";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count sections.", e);
        }
    }

    private Section mapSection(ResultSet resultSet) throws SQLException {
        return new Section(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getString("sport_type"),
                resultSet.getDouble("monthly_price"),
                resultSet.getInt("trainer_id"),
                resultSet.getString("trainer_name")
        );
    }

    private void fillStatement(PreparedStatement statement, Section section) throws SQLException {
        statement.setString(1, section.getName());
        statement.setString(2, section.getSportType());
        statement.setDouble(3, section.getMonthlyPrice());
        statement.setInt(4, section.getTrainerId());
    }

    private RuntimeException mapSqlException(SQLException e, String defaultMessage) {
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        if (message.contains("foreign key")) {
            return new IllegalArgumentException("Invalid trainer selected for section.");
        }
        if (message.contains("check constraint")) {
            return new IllegalArgumentException("Monthly price must be non-negative.");
        }
        return new RuntimeException(defaultMessage, e);
    }
}
