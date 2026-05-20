package com.sportclub.service;

import com.sportclub.model.Member;
import com.sportclub.model.Section;
import com.sportclub.model.Trainer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ValidationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$");

    public String validateRequiredText(String fieldName, String value) {
        if (value == null || value.trim().isEmpty()) {
            return fieldName + " is required.";
        }
        return null;
    }

    public String validatePositiveInteger(String fieldName, Integer value) {
        if (value == null || value <= 0) {
            return fieldName + " must be a positive integer.";
        }
        return null;
    }

    public String validateNonNegativePrice(String fieldName, Double value) {
        if (value == null || value < 0) {
            return fieldName + " must be non-negative.";
        }
        return null;
    }

    public String validateEmailFormat(String email) {
        if (email == null || email.isBlank() || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return "Invalid email format.";
        }
        return null;
    }

    public void validateMember(Member member) {
        List<String> errors = new ArrayList<>();
        addIfError(errors, validateRequiredText("First name", member.getFirstName()));
        addIfError(errors, validateRequiredText("Last name", member.getLastName()));
        addIfError(errors, validateRequiredText("Email", member.getEmail()));
        addIfError(errors, validateEmailFormat(member.getEmail()));
        addIfError(errors, validatePositiveInteger("Age", member.getAge()));
        if (member.getMembershipType() == null) {
            errors.add("Membership type is required.");
        }
        if (member.getSectionId() <= 0) {
            errors.add("Section selection is required.");
        }
        throwIfErrors(errors);
    }

    public void validateTrainer(Trainer trainer) {
        List<String> errors = new ArrayList<>();
        addIfError(errors, validateRequiredText("First name", trainer.getFirstName()));
        addIfError(errors, validateRequiredText("Last name", trainer.getLastName()));
        addIfError(errors, validateRequiredText("Email", trainer.getEmail()));
        addIfError(errors, validateEmailFormat(trainer.getEmail()));
        addIfError(errors, validateRequiredText("Specialization", trainer.getSpecialization()));
        throwIfErrors(errors);
    }

    public void validateSection(Section section) {
        List<String> errors = new ArrayList<>();
        addIfError(errors, validateRequiredText("Name", section.getName()));
        addIfError(errors, validateRequiredText("Sport type", section.getSportType()));
        addIfError(errors, validateNonNegativePrice("Monthly price", section.getMonthlyPrice()));
        if (section.getTrainerId() <= 0) {
            errors.add("Trainer selection is required.");
        }
        throwIfErrors(errors);
    }

    private void addIfError(List<String> errors, String message) {
        if (message != null) {
            errors.add(message);
        }
    }

    private void throwIfErrors(List<String> errors) {
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
    }
}
