package com.cortes.combat.item.tooltip;

import com.cortes.combat.attack.DamageResolver;
import com.cortes.combat.attack.WarhammerTuning;
import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.ConeSize;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponKinds;
import com.cortes.combat.item.WeaponTables;
import com.cortes.combat.particle.SlashTiming;
import com.cortes.combat.state.StreakState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the tooltip says what the game does.
 *
 * <p><b>These tests are the reason the tooltip is a pure class.</b> Every one of them is a
 * question that could only otherwise be answered by launching the game and looking at the screen:
 * does a block get a tooltip, does the sabre's charged line count both cuts, does a weapon that
 * cannot charge advertise a charge. The moment the numbers were written next to the event handler
 * all three of those became "ask a playtester", and a playtester reports symptoms rather than
 * numbers.</p>
 */
class WeaponTooltipTest {

/** The sabre's real charge profile, which is the one that lands two hits. */
    private static final ChargeProfile SABRE_CHARGE = WeaponTables.charge(WeaponProfile.SABRE);

private static List<TooltipLine> linesFor(WeaponProfile profile, float attackDamage,
                                             int intervalTicks, int maxDamage) {
        return linesFor(profile, attackDamage, intervalTicks, maxDamage,
                WarhammerTuning.DEFAULT);
    }

/** The same, with the warhammer's own numbers in hand. */
    private static List<TooltipLine> linesFor(WeaponProfile profile, float attackDamage,
                                             int intervalTicks, int maxDamage,
                                             WarhammerTuning tuning) {
        return WeaponTooltip.linesFor(profile, attackDamage, intervalTicks,
                WeaponTables.reach(profile), WeaponTables.charge(profile),
                WeaponTables.special(profile), WeaponTables.knockback(profile),
                WeaponTables.maxTargets(profile), maxDamage, maxDamage,
                !WeaponTables.shotReach(profile).isNone(), WeaponKinds.fights(profile),
                EnchantmentNumbers.base(), tuning);
    }

/**
     * A weapon that cannot charge does not get a charged line.
     *
     * <p>The ropera and the dagger are the two in the set where this matters most: they are the
     * fast weapons a player reaches for first, and a "daño cargado" line next to their damage
     * would be promising a bonus the table says cannot happen.</p>
     */
    @Test
    @DisplayName("a weapon that cannot charge never claims a charged damage")
    void nonChargingWeaponsHaveNoChargedLine() {
        for (WeaponProfile profile : new WeaponProfile[]{
                WeaponProfile.ROPERA, WeaponProfile.DAGGER, WeaponProfile.ARCABUZ}) {
            assertFalse(WeaponTables.charge(profile).canCharge(),
                    profile + " is supposed to be a non-charging weapon; if this fails the tooltip "
                            + "test below is asserting the wrong thing");
            for (TooltipLine line : linesFor(profile, 6.0F, 10, 250)) {
                assertFalse(line.key().endsWith("charged_damage"),
                        profile + " cannot charge and its tooltip says it can");
            }
        }
    }

/** El segundo argumento del renglón del sable: la ventana es el primero, el cooldown el otro. */
    private static String cooldownArg(List<TooltipLine> lines) {
        return lineFor(lines, "tooltip.cortescombat.mechanic.sabre").args().get(1);
    }

/**
     * **El tope del martillo aparece en el tooltip.**
     *
     * <p>Un martillo con tope de veinte que dice "45 de dano" en el tooltip es el bug exacto que
     * esta clase existe para evitar: un numero que el jugador lee y el juego no produce. El
     * tooltip imprime lo que la formula imprime, y la formula ahora conoce el tope.</p>
     *
     * <p>Y el tope es <b>solo del martillo</b>: una espada con el mismo tope hypothetical
     * seguiria dando lo que siempre dio, porque el tope es una decision sobre esa arma.</p>
     */
    @Test
    @DisplayName("el tope del martillo se ve en el tooltip, y solo en el martillo")
    void theCapShowsInTheTooltip() {
        // Un tope de cinco sobre un martillo de siete base: el tope muerde, porque si no el
        // test de arriba probaria que el tooltip dice lo mismo con y sin tope.
        WarhammerTuning capped = new WarhammerTuning(5.0F, 1.0F);
        float damage = 7.0F;

        String hammerCharged = argumentOf(
                linesFor(WeaponProfile.WARHAMMER, damage, 19, 250, capped),
                "tooltip.cortescombat.charged_damage");
        float expected = WeaponTooltip.damageFor(WeaponProfile.WARHAMMER,
                WeaponTables.charge(WeaponProfile.WARHAMMER), damage,
                DamageResolver.FULL_CHARGE, capped);

        assertEquals(WeaponTooltip.decimal(expected), hammerCharged,
                "el renglon tiene que decir lo que el golpe hace, con el tope puesto");

        assertTrue(expected < WeaponTooltip.damageFor(WeaponProfile.WARHAMMER,
                        WeaponTables.charge(WeaponProfile.WARHAMMER), damage,
                        DamageResolver.FULL_CHARGE),
                "**y el tope tiene que recortar de verdad**, o el test de arriba no probaria nada");

        assertEquals("5.0", hammerCharged,
                "y el numero es el tope: siete de base con la carga del martillo dan 11.2, y el "
                        + "tope los deja en 5");

        // Y una espada no cambia: el tope es del martillo, no del juego.
        assertEquals(WeaponTooltip.decimal(
                        WeaponTooltip.damageFor(WeaponProfile.SWORD,
                                WeaponTables.charge(WeaponProfile.SWORD), damage, 0.0F)),
                argumentOf(linesFor(WeaponProfile.SWORD, damage, 10, 250, capped),
                        "tooltip.cortescombat.damage"),
                "el tope es una decision sobre el martillo: una espada con el mismo tope hypothetical "
                        + "sigue dando lo que siempre dio");
    }

/**
     * The size is a whole key, never a key plus an argument.
     *
     * <p>A {@code %s} argument is rendered literally, so "Tamaño: %s" with {@code very_small} as
     * its argument would put the English identifier on screen. The band has to be the key.</p>
     */
    @Test
    @DisplayName("the cone size is its own key and carries no argument")
    void theConeSizeIsAWholeKey() {
        TooltipLine size = lineFor(WeaponProfile.SABRE, "tooltip.cortescombat.size.maximum");

        assertEquals(List.of(), size.args(),
                "the band went in as an argument, which would render as the literal \"maximum\"");

        // And every profile in the table resolves to a key that is one of the six.
        for (WeaponProfile profile : WeaponProfile.values()) {
            // **And not a tool that does not fight.** The pickaxe has a reach row but no size
            // line any more: a non-fighting tool stops at its category, so there is no band to
            // resolve. Skipping it here is the test following the same rule the code does.
            if (profile == WeaponProfile.NONE || !WeaponKinds.fights(profile)) {
                continue;
            }
            ConeSize band = ConeSize.forAngle(
                    WeaponTables.reach(profile).horizontalAngle());
            assertTrue(lineFor(profile, "tooltip.cortescombat.size." + band.id()).key()
                            .equals("tooltip.cortescombat.size." + band.id()),
                    profile + " produced no size line for its band " + band.id());
        }
    }

/**
     * Every number is one decimal, and none of them is an exponent.
     *
     * <p>Directly the bug this guards: the arithmetic runs on floats, and a value like
     * {@code 6.949999809265137} is what {@code String.valueOf} prints. A damage number with
     * fifteen decimals is not a number a player can read and not one the project can defend.</p>
     */
    @Test
    @DisplayName("no number carries more than one decimal or an exponent")
    void numbersAreReadable() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            for (float damage : new float[]{0.0F, 1.0F, 4.5F, 6.9499998F, 7.0F, 12.75F}) {
                for (TooltipLine line : linesFor(profile, damage, 8, 250)) {
                    for (String argument : line.args()) {
                        // No letter at all: every argument in this tooltip is a number, so an "E"
                        // is Java's exponent notation and "NaN" or "INF" leaked through.
                        assertFalse(containsLetter(argument),
                                profile + " printed \"" + argument + "\", which is not a number");
                        int dot = argument.indexOf('.');
                        assertEquals(-1, argument.indexOf('.', dot + 1),
                                profile + " printed " + argument + ", which has more than one "
                                        + "decimal point");
                        // Zero decimals is legal and is what durability is: an integer argument
                        // has no point at all, and counting the characters after one that is not
                        // there is how this test failed the first time with "3 decimals" on "250".
                        int decimals = dot < 0 ? 0 : argument.length() - dot - 1;
                        assertTrue(decimals <= 1,
                                profile + " printed " + argument + ", which has " + decimals
                                        + " decimals");
                    }
                }
            }
        }
    }

// ------------------------------------------------------------------ helpers --

    /**
     * Whether a printed argument contains any letter at all.
     *
     * <p>Every argument this tooltip emits is a number, so a letter can only be Java's exponent
     * marker, a {@code NaN}, or an {@code INF} from the formatter's escape hatch. Written by hand
     * rather than with a regex because the assertion reads better as "is not a number" than as a
     * character class, and because {@code String.matches} recompiles the pattern on every call in
     * a loop that walks every profile.</p>
     */
    private static boolean containsLetter(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isLetter(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

private static TooltipLine lineFor(WeaponProfile profile, String key) {
        for (TooltipLine line : linesFor(profile, 6.0F, 10, 250)) {
            if (line.key().equals(key)) {
                return line;
            }
        }
        throw new AssertionError("no line with key " + key + " for " + profile);
    }

private static String argumentOf(List<TooltipLine> lines, String key) {
        return lineFor(lines, key).args().get(0);
    }

private static TooltipLine lineFor(List<TooltipLine> lines, String key) {
        for (TooltipLine line : lines) {
            if (line.key().equals(key)) {
                return line;
            }
        }
        throw new AssertionError("no line with key " + key + ", got " + lines);
    }
}
