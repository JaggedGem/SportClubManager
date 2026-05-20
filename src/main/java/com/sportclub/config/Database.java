package com.sportclub.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class Database {

    private static final String DB_PATH = "data/sportclub.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_PATH;

    private Database() {
    }

    public static void initialize() {
        try {
            Files.createDirectories(Path.of("data"));
            try (Connection connection = getConnection()) {
                createTables(connection);
                seedDataIfEmpty(connection);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize database: " + e.getMessage(), e);
        }
    }

    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(DB_URL);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    private static void createTables(Connection connection) throws SQLException {
        String createTrainers = """
                CREATE TABLE IF NOT EXISTS trainers (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    first_name TEXT NOT NULL,
                    last_name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE,
                    phone TEXT,
                    specialization TEXT NOT NULL
                )
                """;

        String createSections = """
                CREATE TABLE IF NOT EXISTS sections (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    sport_type TEXT NOT NULL,
                    monthly_price REAL NOT NULL CHECK(monthly_price >= 0),
                    trainer_id INTEGER NOT NULL,
                    FOREIGN KEY (trainer_id) REFERENCES trainers(id) ON DELETE RESTRICT
                )
                """;

        String createMembers = """
                CREATE TABLE IF NOT EXISTS members (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    first_name TEXT NOT NULL,
                    last_name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE,
                    phone TEXT,
                    age INTEGER NOT NULL CHECK(age > 0),
                    membership_type TEXT NOT NULL,
                    section_id INTEGER NOT NULL,
                    FOREIGN KEY (section_id) REFERENCES sections(id) ON DELETE RESTRICT
                )
                """;

        try (Statement statement = connection.createStatement()) {
            statement.execute(createTrainers);
            statement.execute(createSections);
            statement.execute(createMembers);
        }
    }

    private static void seedDataIfEmpty(Connection connection) throws SQLException {
        if (tableHasRows(connection, "trainers")) {
            return;
        }

        connection.setAutoCommit(false);
        try {
            List<Integer> trainerIds = insertSeedTrainers(connection);
            List<Integer> sectionIds = insertSeedSections(connection, trainerIds);
            insertSeedMembers(connection, sectionIds);
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static boolean tableHasRows(Connection connection, String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() && resultSet.getInt(1) > 0;
        }
    }

    private static List<Integer> insertSeedTrainers(Connection connection) throws SQLException {
        String sql = """
                INSERT INTO trainers(first_name, last_name, email, phone, specialization)
                VALUES(?,?,?,?,?)
                """;

        String[][] trainers = {
                {"Andrei", "Ionescu", "andrei.ionescu@sportclub.com", "+40-721-100-101", "Strength & Conditioning"},
                {"Maria", "Popa", "maria.popa@sportclub.com", "+40-722-200-202", "Swimming"},
                {"Victor", "Dumitru", "victor.dumitru@sportclub.com", "+40-723-300-303", "Boxing"},
                {"Elena", "Stan", "elena.stan@sportclub.com", "+40-724-400-404", "Yoga"},
                {"Radu", "Georgescu", "radu.georgescu@sportclub.com", "+40-725-500-505", "Tennis"}
        };

        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (String[] t : trainers) {
                statement.setString(1, t[0]);
                statement.setString(2, t[1]);
                statement.setString(3, t[2]);
                statement.setString(4, t[3]);
                statement.setString(5, t[4]);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        ids.add(keys.getInt(1));
                    }
                }
            }
        }
        return ids;
    }

    private static List<Integer> insertSeedSections(Connection connection, List<Integer> trainerIds) throws SQLException {
        String sql = """
                INSERT INTO sections(name, sport_type, monthly_price, trainer_id)
                VALUES(?,?,?,?)
                """;

        Object[][] sections = {
                {"Power Lab", "Fitness", 220.0, trainerIds.get(0)},
                {"Blue Waves", "Swimming", 260.0, trainerIds.get(1)},
                {"Ring Masters", "Boxing", 240.0, trainerIds.get(2)},
                {"Zen Flow", "Yoga", 180.0, trainerIds.get(3)},
                {"Ace Court", "Tennis", 300.0, trainerIds.get(4)}
        };

        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (Object[] s : sections) {
                statement.setString(1, (String) s[0]);
                statement.setString(2, (String) s[1]);
                statement.setDouble(3, (Double) s[2]);
                statement.setInt(4, (Integer) s[3]);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        ids.add(keys.getInt(1));
                    }
                }
            }
        }
        return ids;
    }

    private static void insertSeedMembers(Connection connection, List<Integer> sectionIds) throws SQLException {
        String sql = """
                INSERT INTO members(first_name, last_name, email, phone, age, membership_type, section_id)
                VALUES(?,?,?,?,?,?,?)
                """;

        Object[][] members = {
                {"Alex", "Marin", "alex.marin@sportclub.com", "+40-731-111-111", 22, "STANDARD", sectionIds.get(0)},
                {"Bianca", "Rusu", "bianca.rusu@sportclub.com", "+40-731-111-112", 19, "BASIC", sectionIds.get(0)},
                {"Cristian", "Neagu", "cristian.neagu@sportclub.com", "+40-731-111-113", 28, "PREMIUM", sectionIds.get(0)},
                {"Denisa", "Matei", "denisa.matei@sportclub.com", "+40-731-111-114", 24, "STANDARD", sectionIds.get(1)},
                {"Emil", "Preda", "emil.preda@sportclub.com", "+40-731-111-115", 31, "VIP", sectionIds.get(1)},
                {"Flavia", "Ilie", "flavia.ilie@sportclub.com", "+40-731-111-116", 27, "PREMIUM", sectionIds.get(1)},
                {"George", "Nistor", "george.nistor@sportclub.com", "+40-731-111-117", 25, "STANDARD", sectionIds.get(2)},
                {"Horia", "Mocanu", "horia.mocanu@sportclub.com", "+40-731-111-118", 33, "VIP", sectionIds.get(2)},
                {"Ioana", "Munteanu", "ioana.munteanu@sportclub.com", "+40-731-111-119", 21, "BASIC", sectionIds.get(2)},
                {"Jasmina", "Voicu", "jasmina.voicu@sportclub.com", "+40-731-111-120", 30, "PREMIUM", sectionIds.get(3)},
                {"Karla", "Mihai", "karla.mihai@sportclub.com", "+40-731-111-121", 29, "STANDARD", sectionIds.get(3)},
                {"Luca", "Toma", "luca.toma@sportclub.com", "+40-731-111-122", 18, "BASIC", sectionIds.get(3)},
                {"Mara", "Petrescu", "mara.petrescu@sportclub.com", "+40-731-111-123", 26, "PREMIUM", sectionIds.get(4)},
                {"Nicu", "Serban", "nicu.serban@sportclub.com", "+40-731-111-124", 35, "VIP", sectionIds.get(4)},
                {"Oana", "Dobre", "oana.dobre@sportclub.com", "+40-731-111-125", 23, "STANDARD", sectionIds.get(4)}
        };

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object[] m : members) {
                statement.setString(1, (String) m[0]);
                statement.setString(2, (String) m[1]);
                statement.setString(3, (String) m[2]);
                statement.setString(4, (String) m[3]);
                statement.setInt(5, (Integer) m[4]);
                statement.setString(6, (String) m[5]);
                statement.setInt(7, (Integer) m[6]);
                statement.executeUpdate();
            }
        }
    }
}
