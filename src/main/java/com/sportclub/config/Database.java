package com.sportclub.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

public final class Database {

    private static final String DB_PATH = "data/sportclub.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_PATH;
    private static final String LEGACY_SEED_MARKER_EMAIL = "andrei.ionescu@sportclub.com";

    private static final String[][] DEFAULT_IDENTITIES = {
            {"Achiruș", "Constantin", "Nicolae"},
            {"Batițchi", "Nicolae", "Denis"},
            {"Beșliu", "Dan", "Mihail"},
            {"Bragari", "Eduard", "Viorel"},
            {"Caraman", "Pavel", "Stanislav"},
            {"Ciutac", "Adriana", "Andrei"},
            {"Cîrlan", "Ion", "Vitalie"},
            {"Comanac", "Patricia", "Tudor"},
            {"Corciu", "Alexandru", "Grigore"},
            {"Crețu", "Sergiu", "Serghei"},
            {"Găină", "Vladislav", "Liviu"},
            {"Gojan", "Marin", "Oleg"},
            {"Grigoriță", "Salomeia", "Ruslan"},
            {"Istrati", "Oxana", "Sergiu"},
            {"Jumiga", "Virineea", "Victor"},
            {"Macari", "Nicolae", ""},
            {"Medinschi", "Vladislav", "Vasile"},
            {"Miron", "Dragoș", "Vasile"},
            {"Mironova", "Ecaterina", "Andrei"},
            {"Munteanu", "Alexandrina", ""},
            {"Nedelco", "Maxim", "Igor"},
            {"Nicolai", "Petru", "Andrei"},
            {"Nitrean", "Remos", "Iaroslav"},
            {"Orlețchi", "Bogdan", "Victor"},
            {"Pascaru", "Gabriel", ""},
            {"Poclitar", "Artemie", "Ivan"},
            {"Postoroncă", "Sergiu", "Ion"},
            {"Prijilevschi", "Daniel", "Alexandru"},
            {"Roman", "Mădălina", "Viorel"},
            {"Sava", "Damian", "Vitalie"},
            {"Stepan", "Gabriela", "Gheorghe"},
            {"Stici", "Denis", "Ion"},
            {"Tilipeț", "Dumitru", "Vladimir"}
    };

    private static final String[] TRAINER_SPECIALIZATIONS = {
            "Strength & Conditioning",
            "Swimming",
            "Boxing",
            "Yoga",
            "Tennis"
    };

    private static final String[] MEMBERSHIP_ROTATION = {
            "STANDARD",
            "BASIC",
            "PREMIUM",
            "VIP"
    };

    private Database() {
    }

    public static void initialize() {
        try {
            Files.createDirectories(Path.of("data"));
            try (Connection connection = getConnection()) {
                createTables(connection);
                migrateLegacySeedDataIfNeeded(connection);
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

    private static void migrateLegacySeedDataIfNeeded(Connection connection) throws SQLException {
        if (!shouldMigrateLegacySeedData(connection)) {
            return;
        }

        connection.setAutoCommit(false);
        try {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM members");
                statement.executeUpdate("DELETE FROM sections");
                statement.executeUpdate("DELETE FROM trainers");
            }
            insertSeedData(connection);
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static boolean shouldMigrateLegacySeedData(Connection connection) throws SQLException {
        if (countRows(connection, "trainers") != 5 || countRows(connection, "members") != 15 || countRows(connection, "sections") != 5) {
            return false;
        }

        String sql = "SELECT 1 FROM trainers WHERE email = ? LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, LEGACY_SEED_MARKER_EMAIL);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private static void seedDataIfEmpty(Connection connection) throws SQLException {
        if (tableHasRows(connection, "trainers")) {
            return;
        }

        connection.setAutoCommit(false);
        try {
            insertSeedData(connection);
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static boolean tableHasRows(Connection connection, String tableName) throws SQLException {
        return countRows(connection, tableName) > 0;
    }

    private static int countRows(Connection connection, String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    private static void insertSeedData(Connection connection) throws SQLException {
        List<Integer> trainerIds = insertSeedTrainers(connection);
        List<Integer> sectionIds = insertSeedSections(connection, trainerIds);
        insertSeedMembers(connection, sectionIds);
    }

    private static List<Integer> insertSeedTrainers(Connection connection) throws SQLException {
        String sql = """
                INSERT INTO trainers(first_name, last_name, email, phone, specialization)
                VALUES(?,?,?,?,?)
                """;

        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < TRAINER_SPECIALIZATIONS.length; i++) {
                String[] identity = DEFAULT_IDENTITIES[i];
                String firstName = buildFirstName(identity[1], identity[2]);
                String lastName = identity[0];

                statement.setString(1, firstName);
                statement.setString(2, lastName);
                statement.setString(3, buildEmail(firstName, lastName, "trainer", i + 1));
                statement.setString(4, buildMoldovaPhone(68, 100_101 + (i * 101)));
                statement.setString(5, TRAINER_SPECIALIZATIONS[i]);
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

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            int memberIndex = 0;
            for (int i = TRAINER_SPECIALIZATIONS.length; i < DEFAULT_IDENTITIES.length; i++) {
                String[] identity = DEFAULT_IDENTITIES[i];
                String firstName = buildFirstName(identity[1], identity[2]);
                String lastName = identity[0];

                statement.setString(1, firstName);
                statement.setString(2, lastName);
                statement.setString(3, buildEmail(firstName, lastName, "member", memberIndex + 1));
                statement.setString(4, buildMoldovaPhone(memberIndex % 2 == 0 ? 69 : 67, 200_001 + memberIndex));
                statement.setInt(5, 18 + (memberIndex % 17));
                statement.setString(6, MEMBERSHIP_ROTATION[memberIndex % MEMBERSHIP_ROTATION.length]);
                statement.setInt(7, sectionIds.get(memberIndex % sectionIds.size()));
                statement.executeUpdate();

                memberIndex++;
            }
        }
    }

    private static String buildFirstName(String givenName, String middleName) {
        if (middleName == null || middleName.isBlank()) {
            return givenName;
        }
        return givenName + " " + middleName;
    }

    private static String buildEmail(String firstName, String lastName, String fallbackPrefix, int index) {
        String firstSlug = toAsciiSlug(firstName);
        String lastSlug = toAsciiSlug(lastName);
        String localPart = (firstSlug + "." + lastSlug)
                .replaceAll("\\.{2,}", ".")
                .replaceAll("^\\.+|\\.+$", "");

        if (localPart.isBlank()) {
            localPart = fallbackPrefix + index;
        }

        return localPart + "@sportclub.md";
    }

    private static String buildMoldovaPhone(int prefix, int localNumber) {
        String local = String.format("%06d", localNumber % 1_000_000);
        return String.format("+373-%02d-%s-%s", prefix, local.substring(0, 3), local.substring(3));
    }

    private static String toAsciiSlug(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase();

        return normalized
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("^\\.+|\\.+$", "");
    }
}
