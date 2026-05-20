package com.sportclub.service;

import com.sportclub.dao.TrainerDAO;
import com.sportclub.model.Trainer;

import java.util.List;

public class TrainerService {
    private final TrainerDAO trainerDAO;
    private final ValidationService validationService;

    public TrainerService() {
        this(new TrainerDAO(), new ValidationService());
    }

    public TrainerService(TrainerDAO trainerDAO, ValidationService validationService) {
        this.trainerDAO = trainerDAO;
        this.validationService = validationService;
    }

    public List<Trainer> getAll() {
        return trainerDAO.findAll();
    }

    public List<Trainer> search(String query) {
        return trainerDAO.search(query);
    }

    public void create(Trainer trainer) {
        validationService.validateTrainer(trainer);
        if (trainerDAO.emailExists(trainer.getEmail().trim(), null)) {
            throw new IllegalArgumentException("Duplicate email: this email is already used by another trainer.");
        }
        trainer.setEmail(trainer.getEmail().trim());
        trainerDAO.create(trainer);
    }

    public void update(Trainer trainer) {
        if (trainer.getId() <= 0) {
            throw new IllegalArgumentException("Select a trainer to update.");
        }
        validationService.validateTrainer(trainer);
        if (trainerDAO.emailExists(trainer.getEmail().trim(), trainer.getId())) {
            throw new IllegalArgumentException("Duplicate email: this email is already used by another trainer.");
        }
        trainer.setEmail(trainer.getEmail().trim());
        trainerDAO.update(trainer);
    }

    public void delete(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Select a trainer to delete.");
        }
        trainerDAO.delete(id);
    }
}
