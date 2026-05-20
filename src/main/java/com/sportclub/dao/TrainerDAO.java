package com.sportclub.dao;

import com.sportclub.config.Database;
import com.sportclub.model.Trainer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TrainerDAO implements GenericDAO<Trainer> {

    @Override
    public List<Trainer> findAll() {
        String sql = "SELECT id, first_name, last_name, email, phone, specialization FROM trainers ORDER BY id";
        List<Trainer> trainers = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                trainers.add(mapTrainer(resultSet));
            }
            return trainers;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load trainers.", e);
        }
    }

    @Override
    public Optional<Trainer> findById(int id) {
        String sql = "SELECT id, first_name, last_name, email, phone, specialization FROM trainers WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapTrainer(resultSet));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load trainer.", e);
        }
    }

    @Override
    public void create(Trainer entity) {
        String sql = """
                INSERT INTO trainers(first_name, last_name, email, phone, specialization)
                VALUES(?,?,?,?,?)
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStatement(statement, entity);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSqlException(e, "Failed to add trainer.");
        }
    }

    @Override
    public void update(Trainer entity) {
        String sql = """
                UPDATE trainers
                SET first_name = ?, last_name = ?, email = ?, phone = ?, specialization = ?
                WHERE id = ?
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillStatement(statement, entity);
            statement.setInt(6, entity.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw mapSqlException(e, "Failed to update trainer.");
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM trainers WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (message.contains("foreign key")) {
                throw new IllegalStateException("Cannot delete trainer because it is assigned to one or more sections.");
            }
            throw new RuntimeException("Failed to delete trainer.", e);
        }
    }

    public List<Trainer> search(String query) {
        String sql = """
                SELECT id, first_name, last_name, email, phone, specialization
                FROM trainers
                WHERE (? = '' OR LOWER(first_name) LIKE ? OR LOWER(last_name) LIKE ? OR LOWER(email) LIKE ? OR LOWER(specialization) LIKE ?)
                ORDER BY id
                """;
        String search = query == null ? "" : query.trim().toLowerCase();
        String like = "%" + search + "%";
        List<Trainer> result = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, search);
            statement.setString(2, like);
            statement.setString(3, like);
            statement.setString(4, like);
            statement.setString(5, like);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(mapTrainer(resultSet));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search trainers.", e);
        }
    }

    public boolean emailExists(String email, Integer excludeId) {
        String sql = "SELECT COUNT(*) FROM trainers WHERE email = ? " + (excludeId != null ? "AND id <> ? " : "");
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
            throw new RuntimeException("Failed to validate trainer email.", e);
        }
    }

    public int countAll() {
        String sql = "SELECT COUNT(*) FROM trainers";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count trainers.", e);
        }
    }

    private Trainer mapTrainer(ResultSet resultSet) throws SQLException {
        return new Trainer(
                resultSet.getInt("id"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getString("specialization")
        );
    }

    private void fillStatement(PreparedStatement statement, Trainer trainer) throws SQLException {
        statement.setString(1, trainer.getFirstName());
        statement.setString(2, trainer.getLastName());
        statement.setString(3, trainer.getEmail());
        statement.setString(4, trainer.getPhone());
        statement.setString(5, trainer.getSpecialization());
    }

    private RuntimeException mapSqlException(SQLException e, String defaultMessage) {
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        if (message.contains("unique") && message.contains("email")) {
            return new IllegalArgumentException("Duplicate email detected for trainers.");
        }
        return new RuntimeException(defaultMessage, e);
    }
}
