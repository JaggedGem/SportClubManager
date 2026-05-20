package com.sportclub.model;

public class Section implements Exportable {
    private int id;
    private String name;
    private String sportType;
    private double monthlyPrice;
    private int trainerId;
    private String trainerName;

    public Section() {
    }

    public Section(int id, String name, String sportType, double monthlyPrice, int trainerId, String trainerName) {
        this.id = id;
        this.name = name;
        this.sportType = sportType;
        this.monthlyPrice = monthlyPrice;
        this.trainerId = trainerId;
        this.trainerName = trainerName;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSportType() {
        return sportType;
    }

    public void setSportType(String sportType) {
        this.sportType = sportType;
    }

    public double getMonthlyPrice() {
        return monthlyPrice;
    }

    public void setMonthlyPrice(double monthlyPrice) {
        this.monthlyPrice = monthlyPrice;
    }

    public int getTrainerId() {
        return trainerId;
    }

    public void setTrainerId(int trainerId) {
        this.trainerId = trainerId;
    }

    public String getTrainerName() {
        return trainerName;
    }

    public void setTrainerName(String trainerName) {
        this.trainerName = trainerName;
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                String.valueOf(id),
                csv(name),
                csv(sportType),
                String.valueOf(monthlyPrice),
                String.valueOf(trainerId),
                csv(trainerName));
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Override
    public String toString() {
        return name;
    }
}
