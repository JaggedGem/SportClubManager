package com.sportclub.model;

public enum MembershipType {
    BASIC,
    STANDARD,
    PREMIUM,
    VIP;

    public static MembershipType fromString(String value) {
        return MembershipType.valueOf(value.toUpperCase());
    }
}
