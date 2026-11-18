package com.cortes.combat.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The values last pushed to a client, kept only to avoid resending an unchanged HUD state.
 *
 * <p>This started as a {@code static Map} keyed by UUID and immediately caused a crash: the
 * first tick of a joining player looked up a value that was not there yet and unboxed a null.
 * A leak waiting to happen as well. It lives in an attachment now because that is what
 * attachments are for: defined lifecycle, no cleanup handler, no null on the first tick.</p>
 *
 * <p>Not a gameplay value. Nothing reads this to decide damage or cooldown.</p>
 */
public record SyncState(float lastCharge, float lastCooldown, int lastStamina, int lastGuardMax,
                        boolean lastGuardHeld, float lastSpecialCharge,
                        float lastOffhandCooldown) {

    public static final SyncState NEVER = new SyncState(-1.0F, -1.0F, -1, 0, false, -1.0F, -1.0F);
    public static final Codec<SyncState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("last_charge").forGetter(SyncState::lastCharge),
            Codec.FLOAT.fieldOf("last_cooldown").forGetter(SyncState::lastCooldown),
            Codec.INT.fieldOf("last_stamina").forGetter(SyncState::lastStamina),
            Codec.INT.optionalFieldOf("last_guard_max", 0).forGetter(SyncState::lastGuardMax),
            Codec.BOOL.optionalFieldOf("last_guard_held", false).forGetter(SyncState::lastGuardHeld),
            Codec.FLOAT.optionalFieldOf("last_special_charge", -1.0F)
                    .forGetter(SyncState::lastSpecialCharge),
            Codec.FLOAT.optionalFieldOf("last_offhand_cooldown", -1.0F)
                    .forGetter(SyncState::lastOffhandCooldown)
    ).apply(instance, SyncState::new));

    /**
     * The constructor without the off hand, kept so the callers that build a sync state by hand
     * keep compiling.
     *
     * <p><b>Un estado de sync sin offhand es "no lo se".</b> El valor por defecto es -1, que
     * es lo que hace que el primer envio salga (un valor de -1 esta lejos de cualquier ratio).</p>
     */
    public SyncState(float lastCharge, float lastCooldown, int lastStamina, int lastGuardMax,
                     boolean lastGuardHeld, float lastSpecialCharge) {
        this(lastCharge, lastCooldown, lastStamina, lastGuardMax, lastGuardHeld, lastSpecialCharge,
                -1.0F);
    }

    public boolean isDirty(float charge, float cooldown, int stamina, int guardMax,
                            boolean guardHeld, float specialCharge, float epsilon) {
        if (lastCharge < 0.0F) {
            return true;
        }
        return Math.abs(charge - lastCharge) >= epsilon
                || Math.abs(cooldown - lastCooldown) >= epsilon
                || stamina != lastStamina
                || guardMax != lastGuardMax
                || guardHeld != lastGuardHeld
                || Math.abs(specialCharge - lastSpecialCharge) >= epsilon;
    }

    /**
     * Whether the off hand's readiness moved enough to be worth a packet.
     *
     * <p><b>Una pregunta aparte, y no una mas dentro de {@link #isDirty}.</b> El estado de la
     * main y el de la offhand van en mensajes distintos, y metidos en la misma pregunta
     * cada cambio del cooldown de la offhand volveria a mandar el paquete de la main con los
     * mismos numeros: el doble de paquetes para decir lo mismo.</p>
     */
    public boolean isOffhandDirty(float offhandCooldown, float epsilon) {
        return Math.abs(offhandCooldown - lastOffhandCooldown) >= epsilon;
    }

    /** This state with a new off hand value, and everything else untouched. */
    public SyncState withOffhandCooldown(float offhandCooldown) {
        return new SyncState(lastCharge, lastCooldown, lastStamina, lastGuardMax, lastGuardHeld,
                lastSpecialCharge, offhandCooldown);
    }
}
