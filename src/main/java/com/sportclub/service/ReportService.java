package com.sportclub.service;

import com.sportclub.config.Database;
import com.sportclub.dao.MemberDAO;
import com.sportclub.dao.SectionDAO;
import com.sportclub.dao.TrainerDAO;
import com.sportclub.model.Member;
import com.sportclub.model.Person;
import com.sportclub.model.ReportRow;
import com.sportclub.model.Trainer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReportService {

    public enum ReportType {
        MEMBERS_BY_SECTION("Members by Section"),
        INCOME_BY_SECTION("Income by Section"),
        TRAINERS_WORKLOAD("Trainers Workload"),
        MEMBERSHIP_DISTRIBUTION("Membership Type Distribution");

        private final String label;

        ReportType(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public record ReportData(List<String> columns, List<ReportRow> rows) {
    }

    private final MemberDAO memberDAO = new MemberDAO();
    private final TrainerDAO trainerDAO = new TrainerDAO();
    private final SectionDAO sectionDAO = new SectionDAO();

    public ReportData generateReport(ReportType type) {
        return switch (type) {
            case MEMBERS_BY_SECTION -> membersBySection();
            case INCOME_BY_SECTION -> incomeBySection();
            case TRAINERS_WORKLOAD -> trainersWorkload();
            case MEMBERSHIP_DISTRIBUTION -> membershipDistribution();
        };
    }

    public int getTotalMembers() {
        return memberDAO.countAll();
    }

    public int getTotalTrainers() {
        return trainerDAO.countAll();
    }

    public int getTotalSections() {
        return sectionDAO.countAll();
    }

    public double getEstimatedMonthlyIncome() {
        String sql = """
                SELECT COALESCE(SUM(s.monthly_price * IFNULL(m.cnt, 0)), 0) AS income
                FROM sections s
                LEFT JOIN (
                    SELECT section_id, COUNT(*) AS cnt
                    FROM members
                    GROUP BY section_id
                ) m ON m.section_id = s.id
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getDouble("income") : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to calculate monthly income.", e);
        }
    }

    public List<String> demonstratePolymorphism() {
        List<String> result = new ArrayList<>();
        List<Member> members = memberDAO.findAll();
        List<Trainer> trainers = trainerDAO.findAll();
        if (!members.isEmpty() && !trainers.isEmpty()) {
            List<Person> people = new ArrayList<>();
            people.add(members.get(0));
            people.add(trainers.get(0));
            for (Person p : people) {
                result.add(p.getDisplayInfo());
            }
        }
        return result;
    }

    private ReportData membersBySection() {
        String sql = """
                SELECT s.name AS section, s.sport_type, COUNT(m.id) AS member_count,
                       t.first_name || ' ' || t.last_name AS trainer
                FROM sections s
                JOIN trainers t ON t.id = s.trainer_id
                LEFT JOIN members m ON m.section_id = s.id
                GROUP BY s.id, s.name, s.sport_type, trainer
                ORDER BY s.name
                """;
        List<ReportRow> rows = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                rows.add(new ReportRow()
                        .addValue("Section", resultSet.getString("section"))
                        .addValue("Sport Type", resultSet.getString("sport_type"))
                        .addValue("Number of Members", String.valueOf(resultSet.getInt("member_count")))
                        .addValue("Trainer", resultSet.getString("trainer")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to generate Members by Section report.", e);
        }
        return new ReportData(List.of("Section", "Sport Type", "Number of Members", "Trainer"), rows);
    }

    private ReportData incomeBySection() {
        String sql = """
                SELECT s.name AS section, s.monthly_price, COUNT(m.id) AS member_count,
                       (s.monthly_price * COUNT(m.id)) AS income
                FROM sections s
                LEFT JOIN members m ON m.section_id = s.id
                GROUP BY s.id, s.name, s.monthly_price
                ORDER BY income DESC
                """;
        List<ReportRow> rows = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                rows.add(new ReportRow()
                        .addValue("Section", resultSet.getString("section"))
                        .addValue("Monthly Price", String.format("%.2f", resultSet.getDouble("monthly_price")))
                        .addValue("Number of Members", String.valueOf(resultSet.getInt("member_count")))
                        .addValue("Estimated Monthly Income", String.format("%.2f", resultSet.getDouble("income"))));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to generate Income by Section report.", e);
        }
        return new ReportData(List.of("Section", "Monthly Price", "Number of Members", "Estimated Monthly Income"), rows);
    }

    private ReportData trainersWorkload() {
        String sql = """
                SELECT t.first_name || ' ' || t.last_name AS trainer, t.specialization,
                       COUNT(DISTINCT s.id) AS sections_count,
                       COUNT(m.id) AS members_count
                FROM trainers t
                LEFT JOIN sections s ON s.trainer_id = t.id
                LEFT JOIN members m ON m.section_id = s.id
                GROUP BY t.id, trainer, t.specialization
                ORDER BY members_count DESC
                """;
        List<ReportRow> rows = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                rows.add(new ReportRow()
                        .addValue("Trainer", resultSet.getString("trainer"))
                        .addValue("Specialization", resultSet.getString("specialization"))
                        .addValue("Number of Sections", String.valueOf(resultSet.getInt("sections_count")))
                        .addValue("Number of Members", String.valueOf(resultSet.getInt("members_count"))));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to generate Trainers Workload report.", e);
        }
        return new ReportData(List.of("Trainer", "Specialization", "Number of Sections", "Number of Members"), rows);
    }

    private ReportData membershipDistribution() {
        String sql = """
                SELECT membership_type, COUNT(*) AS members_count
                FROM members
                GROUP BY membership_type
                ORDER BY members_count DESC
                """;
        List<ReportRow> rows = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                rows.add(new ReportRow()
                        .addValue("Membership Type", resultSet.getString("membership_type"))
                        .addValue("Number of Members", String.valueOf(resultSet.getInt("members_count"))));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to generate Membership Distribution report.", e);
        }
        return new ReportData(List.of("Membership Type", "Number of Members"), rows);
    }
}
