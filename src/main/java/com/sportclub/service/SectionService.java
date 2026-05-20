package com.sportclub.service;

import com.sportclub.dao.SectionDAO;
import com.sportclub.model.Section;

import java.util.List;

public class SectionService {
    private final SectionDAO sectionDAO;
    private final ValidationService validationService;

    public SectionService() {
        this(new SectionDAO(), new ValidationService());
    }

    public SectionService(SectionDAO sectionDAO, ValidationService validationService) {
        this.sectionDAO = sectionDAO;
        this.validationService = validationService;
    }

    public List<Section> getAll() {
        return sectionDAO.findAll();
    }

    public List<Section> searchAndFilter(String query, Integer trainerId) {
        return sectionDAO.searchAndFilter(query, trainerId);
    }

    public void create(Section section) {
        validationService.validateSection(section);
        sectionDAO.create(section);
    }

    public void update(Section section) {
        if (section.getId() <= 0) {
            throw new IllegalArgumentException("Select a section to update.");
        }
        validationService.validateSection(section);
        sectionDAO.update(section);
    }

    public void delete(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Select a section to delete.");
        }
        sectionDAO.delete(id);
    }
}
