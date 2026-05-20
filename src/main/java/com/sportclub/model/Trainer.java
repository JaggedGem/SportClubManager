package com.sportclub.model;

public class Trainer extends Person implements Exportable {
    private String specialization;

    public Trainer() {
    }

    public Trainer(int id, String firstName, String lastName, String email, String phone, String specialization) {
        super(id, firstName, lastName, email, phone);
        this.specialization = specialization;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    @Override
    public String getDisplayInfo() {
        return "Trainer: " + getFullName() + " | " + specialization;
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                String.valueOf(getId()),
                csv(getFirstName()),
                csv(getLastName()),
                csv(getEmail()),
                csv(getPhone()),
                csv(specialization));
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Override
    public String toString() {
        return getFullName();
    }
}
