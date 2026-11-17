package com.cortes.combat.balance;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The balance catalog, written as a weapon pack.
 *
 * <p><b>Pure.</b> It builds text and reads no file and touches no Minecraft type, so a test can
 * render the YAML and read it back with the real loader: the file the mod writes is a file the
 * mod reads.</p>
 *
 * <p><b>The units are the ones the player reads.</b> Damage is in points, the same number the
 * tooltip shows and the same number the hit deals; attack speed is in attacks per second, the
 * same unit vanilla uses; reach is in blocks and the cone in degrees.</p>
 *
 * <p><b>One file per group.</b> The groups are the families, so a player who wants to rebalance
 * the roperas opens one file and nothing else.</p>
 */
public final class BalanceYaml {

    private BalanceYaml() {
    }

    /**
     * The header every generated file carries.
     *
     * <p><b>It says what the file is and that the mod wrote it</b>, because a file the user did
     * not write is one they will not edit: the first version of this exporter wrote a file with
     * no explanation and it read like a leftover.</p>
     *
     * <p><b>The marker is in a comment on purpose.</b> The loader only reads the keys it
     * knows, so anything else in the document would be a warning in the log of every player who
     * edits their balance. A comment is invisible to the parser and visible to the exporter.</p>
     *
     * <p><b>The marker is a fingerprint of the numbers, not a version number.</b> It is computed
     * over the balance and nothing else, so it does not change when the release does. That is
     * what lets the exporter tell the two cases apart -- "the player edited this" and "the
     * balance moved" -- which look identical if all you have is the file. A version number
     * would say "this is from 1.7.0" and nothing about whether 1.7.1 moved the numbers.</p>
     */
    public static String header(String group, String balanceHash) {
        return """
                # Cortes Combat -- balance of the %s.
                # This file was written by the mod. Edit it and run /cc reload to apply.
                # The numbers below are the ones the game uses right now.
                # balance_hash: %s
                # When the balance changes, this file is written again and the one you had is
                # kept next to it as .bak -- your edits are never lost silently.
                version: 1

                """.formatted(group, balanceHash);
    }

    /**
     * The numbers of one group, without the header.
     *
     * <p>This is what the hash is computed over: the numbers and nothing else, so a change of
     * wording in the header does not make every player's file look stale.</p>
     */
    public static String body(List<BalanceEntry> entries) {
        StringBuilder sb = new StringBuilder("weapons:\n");
        for (BalanceEntry entry : entries) {
            appendEntry(sb, entry);
        }
        return sb.toString();
    }

    /** The whole document for one group: header plus the entries. */
    public static String document(String group, List<BalanceEntry> entries) {
        String body = body(entries);
        return header(group, hash(body)) + body;
    }

    /**
     * The fingerprint of a balance.
     *
     * <p>Short, because it is read by a human who wants to know whether his file is current,
     * and stable, because it is the same function on both sides.</p>
     */
    public static String hash(String body) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                sb.append(String.format(Locale.ROOT, "%02x", bytes[i]));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            // SHA-256 is required of every JVM. If it is missing, the machine is broken in a way
            // this mod cannot fix, and the honest thing is to say so rather than to pretend the
            // balance is unchanged.
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /** The whole catalog, one document per group. */
    public static Map<String, String> documents(Map<String, List<BalanceEntry>> groups) {
        Map<String, String> out = new java.util.LinkedHashMap<>();
        groups.forEach((group, entries) -> out.put(group, document(group, entries)));
        return out;
    }

    private static void appendEntry(StringBuilder sb, BalanceEntry entry) {
        sb.append("  - match: { id: \"").append(entry.itemId()).append("\" }\n");
        sb.append("    profile: ").append(entry.profile().id()).append("\n");
        sb.append("    stats:\n");
        sb.append("      damage_points: ").append(num(entry.damagePoints())).append("\n");
        sb.append("      attack_speed: ").append(num(entry.attackSpeed())).append("\n");
        appendCharge(sb, entry.charge());
        appendKnockback(sb, entry.knockback());
        ReachProfile reach = entry.reach();
        if (reach != null) {
            sb.append("    reach: { distance: ").append(num(reach.distance())).append(" }\n");
            sb.append("    cone: { horizontal: ").append(num(reach.horizontalAngle()))
                    .append(", vertical: ").append(num(reach.verticalAngle())).append(" }\n");
        }
        ReachProfile shot = entry.shot();
        if (shot != null && shot.distance() > 0.0F) {
            sb.append("    shot: { distance: ").append(num(shot.distance()))
                    .append(", horizontal: ").append(num(shot.horizontalAngle()))
                    .append(", vertical: ").append(num(shot.verticalAngle())).append(" }\n");
        }
        SpecialType special = entry.special();
        if (special != null && special != SpecialType.NONE) {
            sb.append("    special: ").append(special.id()).append("\n");
        }
    }

    private static void appendCharge(StringBuilder sb, ChargeProfile charge) {
        if (charge == null) {
            return;
        }
        if (!charge.canCharge()) {
            sb.append("      charge: { can_charge: false }\n");
            return;
        }
        sb.append("      charge: { can_charge: true, bonus: ")
                .append(num(charge.bonus()))
                .append(", full_charge_ticks: ")
                .append(charge.fullChargeTicks())
                .append(" }\n");
    }

    private static void appendKnockback(StringBuilder sb, KnockbackProfile knockback) {
        if (knockback == null) {
            return;
        }
        sb.append("      knockback: { horizontal: ").append(num(knockback.horizontal()))
                .append(", vertical: ").append(num(knockback.vertical())).append(" }\n");
    }

    /**
     * A number as YAML wants it: no trailing zeros, no exponent, and never a comma.
     *
     * <p><b>The locale is pinned.</b> A machine whose locale writes 3,6 instead of 3.6 produces
     * a file the parser reads as two numbers, and the balance silently becomes two balances.</p>
     */
    public static String num(float value) {
        if (!Float.isFinite(value)) {
            return "0";
        }
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        String text = String.format(Locale.ROOT, "%.4f", value);
        text = text.replaceAll("0+$", "");
        text = text.replaceAll("\\.$", "");
        return text;
    }
}
