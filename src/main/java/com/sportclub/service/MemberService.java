package com.sportclub.service;

import com.sportclub.dao.MemberDAO;
import com.sportclub.model.Member;
import com.sportclub.model.MembershipType;

import java.util.List;

public class MemberService {
    private final MemberDAO memberDAO;
    private final ValidationService validationService;

    public MemberService() {
        this(new MemberDAO(), new ValidationService());
    }

    public MemberService(MemberDAO memberDAO, ValidationService validationService) {
        this.memberDAO = memberDAO;
        this.validationService = validationService;
    }

    public List<Member> getAll() {
        return memberDAO.findAll();
    }

    public List<Member> searchAndFilter(String query, Integer sectionId, MembershipType membershipType) {
        return memberDAO.searchAndFilter(query, sectionId, membershipType);
    }

    public void create(Member member) {
        validationService.validateMember(member);
        if (memberDAO.emailExists(member.getEmail().trim(), null)) {
            throw new IllegalArgumentException("Duplicate email: this email is already used by another member.");
        }
        member.setEmail(member.getEmail().trim());
        memberDAO.create(member);
    }

    public void update(Member member) {
        if (member.getId() <= 0) {
            throw new IllegalArgumentException("Select a member to update.");
        }
        validationService.validateMember(member);
        if (memberDAO.emailExists(member.getEmail().trim(), member.getId())) {
            throw new IllegalArgumentException("Duplicate email: this email is already used by another member.");
        }
        member.setEmail(member.getEmail().trim());
        memberDAO.update(member);
    }

    public void delete(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Select a member to delete.");
        }
        memberDAO.delete(id);
    }
}
