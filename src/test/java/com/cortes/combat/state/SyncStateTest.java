package com.cortes.combat.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The bookkeeping of what the server last sent, now with the off hand in it.
 *
 * <p><b>Two questions and not one.</b> The main's state and the off hand's readiness travel in
 * different messages, and putting them in the same question would send the main's packet every
 * time the second weapon recharged. That is the kind of waste that looks like nothing in a log
 * and shows up as a busy connection.</p>
 */
class SyncStateTest {

    private static SyncState sent(float charge, float cooldown, float specialCharge) {
        return new SyncState(charge, cooldown, 3, 3, true, specialCharge, 0.5F);
    }

    @Test
    @DisplayName("the off hand has its own question, and it is not the main's")
    void theOffhandHasItsOwnQuestion() {
        SyncState state = sent(0.2F, 0.4F, 0.0F);

        assertTrue(state.isOffhandDirty(0.9F, 0.01F),
                "un ratio de offhand distinto es un cambio que hay que mandar");
        assertFalse(state.isOffhandDirty(0.5F, 0.01F),
                "el mismo ratio no se manda otra vez");

        // **La pregunta de la main NO se mueve con la de la offhand.** Ese es el punto del
        // separarlas: si la offhand cambiara y la main no, mandar el paquete de la main seria
        // mandar lo mismo dos veces.
        assertFalse(state.isDirty(0.2F, 0.4F, 3, 3, true, 0.0F, 0.01F),
                "el estado de la main no cambio: no hay que mandarlo de nuevo");
    }

    @Test
    @DisplayName("the epsilon is the same rule as everywhere else")
    void theEpsilonIsTheSameRule() {
        SyncState state = sent(0.2F, 0.4F, 0.0F);
        assertFalse(state.isOffhandDirty(0.505F, 0.01F),
                "un cambio por debajo del epsilon no se ve y no se manda");
        assertTrue(state.isOffhandDirty(0.52F, 0.01F),
                "uno por encima si");
    }

    @Test
    @DisplayName("the first send always happens")
    void theFirstSendAlwaysHappens() {
        assertTrue(SyncState.NEVER.isOffhandDirty(1.0F, 0.01F),
                "el estado que nunca se mando tiene que mandar la primera vez");
    }

    @Test
    @DisplayName("changing the off hand does not touch the rest")
    void theCopyKeepsEverythingElse() {
        SyncState state = sent(0.2F, 0.4F, 0.7F);
        SyncState moved = state.withOffhandCooldown(0.9F);

        assertEquals(0.9F, moved.lastOffhandCooldown(), 1e-6F);
        assertEquals(state.lastCharge(), moved.lastCharge(), 1e-6F);
        assertEquals(state.lastCooldown(), moved.lastCooldown(), 1e-6F);
        assertEquals(state.lastStamina(), moved.lastStamina());
        assertEquals(state.lastGuardMax(), moved.lastGuardMax());
        assertEquals(state.lastGuardHeld(), moved.lastGuardHeld());
        assertEquals(state.lastSpecialCharge(), moved.lastSpecialCharge(), 1e-6F);
    }

    @Test
    @DisplayName("a state built without the off hand does not know it")
    void theOldConstructorMeansUnknown() {
        SyncState old = new SyncState(0.2F, 0.4F, 3, 3, true, 0.0F);
        assertTrue(old.isOffhandDirty(1.0F, 0.01F),
                "sin valor previo, el primer envio tiene que salir");
    }
}
