package com.sportclub.model;

public class Member extends Person implements Exportable {
    private int age;
    private MembershipType membershipType;
    private int sectionId;
    private String sectionName;

    public Member() {
    }

    public Member(int id, String firstName, String lastName, String email, String phone,
                  int age, MembershipType membershipType, int sectionId, String sectionName) {
        super(id, firstName, lastName, email, phone);
        this.age = age;
        this.membershipType = membershipType;
        this.sectionId = sectionId;
        this.sectionName = sectionName;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public MembershipType getMembershipType() {
        return membershipType;
    }

    public void setMembershipType(MembershipType membershipType) {
        this.membershipType = membershipType;
    }

    public int getSectionId() {
        return sectionId;
    }

    public void setSectionId(int sectionId) {
        this.sectionId = sectionId;
    }

    public String getSectionName() {
        return sectionName;
    }

    public void setSectionName(String sectionName) {
        this.sectionName = sectionName;
    }

    @Override
    public String getDisplayInfo() {
        return "Member: " + getFullName() + " | " + membershipType + " | " + sectionName;
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                String.valueOf(getId()),
                csv(getFirstName()),
                csv(getLastName()),
                csv(getEmail()),
                csv(getPhone()),
                String.valueOf(age),
                membershipType.name(),
                csv(sectionName));
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
