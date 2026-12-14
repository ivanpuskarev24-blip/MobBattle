package ru.mobbattle.battle;

public enum AgeCategory {
    AGE_6(6), AGE_12(12), AGE_16(16), AGE_18(18);

    private final int minimumAge;
    AgeCategory(int minimumAge) { this.minimumAge = minimumAge; }
    public int minimumAge() { return minimumAge; }
    public String label() { return minimumAge + "+"; }

    public static AgeCategory fromMinimumAge(int age) {
        if (age >= 18) return AGE_18;
        if (age >= 16) return AGE_16;
        if (age >= 12) return AGE_12;
        return AGE_6;
    }
}
