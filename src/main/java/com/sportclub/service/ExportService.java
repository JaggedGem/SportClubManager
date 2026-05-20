package com.sportclub.service;

import com.sportclub.model.Member;
import com.sportclub.model.ReportRow;
import com.sportclub.model.Section;
import com.sportclub.model.Trainer;
import com.sportclub.util.AlertUtil;
import com.sportclub.util.CsvUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class ExportService {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public Path defaultExportPath(String prefix) {
        return Path.of("data", "exports", prefix + "_" + LocalDateTime.now().format(TS_FORMAT) + ".csv");
    }

    public void exportMembers(List<Member> members, Path path) {
        exportRows(path,
                List.of("ID", "First Name", "Last Name", "Email", "Phone", "Age", "Membership Type", "Section"),
                members.stream().map(Member::toCsvRow).collect(Collectors.toList()),
                "Members exported successfully.");
    }

    public void exportTrainers(List<Trainer> trainers, Path path) {
        exportRows(path,
                List.of("ID", "First Name", "Last Name", "Email", "Phone", "Specialization"),
                trainers.stream().map(Trainer::toCsvRow).collect(Collectors.toList()),
                "Trainers exported successfully.");
    }

    public void exportSections(List<Section> sections, Path path) {
        exportRows(path,
                List.of("ID", "Name", "Sport Type", "Monthly Price", "Trainer ID", "Trainer"),
                sections.stream().map(Section::toCsvRow).collect(Collectors.toList()),
                "Sections exported successfully.");
    }

    public void exportReport(List<String> headers, List<ReportRow> rows, Path path) {
        exportRows(path,
                headers,
                rows.stream().map(ReportRow::toCsvRow).collect(Collectors.toList()),
                "Report exported successfully.");
    }

    private void exportRows(Path path, List<String> headers, List<String> rows, String successMessage) {
        try {
            CsvUtil.writeCsv(path, headers, rows);
            AlertUtil.showInfo("Export Complete", successMessage + "\nFile: " + path.toAbsolutePath());
        } catch (IOException e) {
            AlertUtil.showError("Export Failed", "Could not export data.\n" + e.getMessage());
        }
    }
}
