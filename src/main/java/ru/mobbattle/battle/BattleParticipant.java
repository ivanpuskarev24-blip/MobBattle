package ru.mobbattle.battle;

import java.util.UUID;

public record BattleParticipant(
        UUID playerId,
        AgeCategory personalCategory,
        boolean acceptedHostCategory,
        boolean eligibleForProgression
) {
    public BattleParticipant withConsent(boolean accepted) {
        return new BattleParticipant(playerId, personalCategory, accepted, eligibleForProgression);
    }
}
