package com.cortes.combat.boss;

import java.util.UUID;

/**
 * Una entrada de la tabla de amenaza: <b>quien, cuanto y desde cuando</b>. (o_o)
 *
 * <p><b>Sin tipos de Minecraft.</b> {@code UUID}, el enum de clase, enteros y dobles: la tabla se
 * prueba en JVM pelada y el puente solo la alimenta con entidades reales. Inmutable a proposito;
 * cada cambio devuelve una entrada nueva. (o_o)</p>
 *
 * <p>{@code lastDamage} es el tick del ultimo golpe (cero: nunca pego) y {@code lastSeen} el ultimo
 * tick en que el escaneo lo encontro. {@code visible} es linea de vista, no "esta en rango": un
 * candidato tapado por una pared sigue en la tabla, pero puntua menos. (o_o)</p>
 */
public record ThreatEntry(
        UUID id,
        ThreatKind kind,
        UUID owner,
        int threat,
        long lastDamage,
        long lastSeen,
        double distance,
        boolean visible) {

    /** El techo de una entrada: <b>evita que un bucle de dano infle la tabla</b>. (o_o) */
    public static final int MAX_THREAT = 500;

    /** La amenaza resultante de sumar, con piso en cero y techo. (o_o) */
    public ThreatEntry withThreat(int value) {
        return new ThreatEntry(id, kind, owner, Math.max(0, Math.min(MAX_THREAT, value)),
                lastDamage, lastSeen, distance, visible);
    }

    /** Sumar amenaza sin marcar golpe: ruido, presencia o reparto del dueno. (o_o) */
    public ThreatEntry withGain(int amount, long now) {
        return new ThreatEntry(id, kind, owner,
                Math.max(0, Math.min(MAX_THREAT, threat + Math.max(0, amount))), lastDamage, now,
                distance, visible);
    }

    /** Un golpe: sube la amenaza y deja la marca para el bonus de "me acaba de pegar". (o_o) */
    public ThreatEntry withDamage(int amount, long now) {
        return new ThreatEntry(id, kind, owner,
                Math.max(0, Math.min(MAX_THREAT, threat + Math.max(0, amount))), now, now,
                distance, visible);
    }

    /** El escaneo lo encontro: distancia y linea de vista nuevas; la amenaza no se toca. (o_o) */
    public ThreatEntry withRange(double blocks, boolean lineOfSight, long now) {
        return new ThreatEntry(id, kind, owner, threat, lastDamage, now, Math.max(0.0D, blocks),
                lineOfSight);
    }
}
