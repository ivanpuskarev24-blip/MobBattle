package ru.mobbattle.battle;

/** Host age setting is authoritative for a battle; lower personal settings require explicit consent. */
public final class AgeConsentRules {
    private AgeConsentRules() {}

    public static boolean requiresConsent(AgeCategory personal, AgeCategory host) {
        return personal.minimumAge() < host.minimumAge();
    }

    public static boolean canJoin(AgeCategory personal, AgeCategory host, boolean accepted) {
        return !requiresConsent(personal, host) || accepted;
    }
}
