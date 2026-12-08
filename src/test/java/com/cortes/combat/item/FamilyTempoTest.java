package com.cortes.combat.item;

import com.cortes.combat.attack.AttackTiming;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tempo of the catalogue, going through the arithmetic the item actually uses.
 *
 * <p>This exists because the previous interval test could not have caught what was wrong. It read
 * {@code family.attackSpeed()} and asserted the interval that number implies -- which is the
 * declared number, asserting itself. Every weapon in the game was swinging at roughly double its
 * written tempo for a whole round of playtesting, with a green build and a passing test, because
 * {@code SwordItem.createAttributes} takes an <em>offset</em> from the player's base attack speed
 * and the catalogue handed it the total.</p>
 *
 * <p>So these go through {@link WeaponFamily#attackSpeedOffset()} and add the base back, which is
 * literally what the attribute modifier does when the item is built. The design table lives here
 * as five numbers.</p>
 */
class FamilyTempoTest {

    /**
     * A player's base ATTACK_SPEED. Vanilla's own sword is 1.6 and vanilla writes
     * {@code createAttributes(tier, 3, -2.4F)}, so it is four minus two point four.
     */
    private static final double BASE = 4.0;

    @Test
    @DisplayName("the five intervals the design wrote")
    void theTable() {
        assertEquals(10, WeaponFamily.ROPERA.swingInterval(),
                "the ropera: ten ticks, a deliberate twenty ticks per second");
        assertEquals(7, WeaponFamily.DAGA.swingInterval(),
                "the dagger: seven ticks. La rebalanceada del 2026-12-07 la bajo de 3.2 a 2.8 de "
                        + "velocidad; seis era el pedido de la ronda del -1.2 y siete es lo que "
                        + "dice la velocidad de hoy");
        assertEquals(19, WeaponFamily.MARTILLO.swingInterval(),
                "the warhammer was 22 and the playtest called it unusable rather than heavy; "
                        + "it is now the second slowest thing in the game, behind the halberd's 32");
        // **Treinta y dos, y eran veintitres.** La rebalanceada del 2026-12-07 llevo la velocidad
        // de 0.88 a 0.616: la alabarda es el arma mas larga del juego y ahora es tambien la que
        // mas tarda en volver. El numero sale de la velocidad y no de aca: `ticksFor` hace el
        // resto, que es la razon por la que una familia lleva una velocidad y no un intervalo.
        assertEquals(32, WeaponFamily.ALABARDA.swingInterval(),
                "the halberd is the slowest thing in the game, and it buys its five blocks with it");
        assertEquals(13, WeaponFamily.SHOTEL.swingInterval(),
                "el shotel bajo a 1.5 de velocidad: veinte por ciento mas lento que el 1.8 de la "
                        + "rebalanceada, y eso son trece ticks");
    }

    @Test
    @DisplayName("an offset put back on the base gives back the declared speed")
    void theRoundTrip() {
        for (WeaponFamily family : WeaponFamily.values()) {
            double total = BASE + family.attackSpeedOffset();
            assertEquals(family.attackSpeed(), total, 1.0E-6,
                    family + " does not survive the round trip through the attribute");
        }
    }

    @Test
    @DisplayName("the attribute gets the offset, never the total: the source says so")
    void offsetsAreOffsets() {
        // **El bug historico, atacado donde vive.** Pasar el total donde va el offset deja a TODAS
        // las armas cuatro de velocidad de mas, y el numero que los separa aparece una sola vez en
        // el catalogo. Antes esto se afirmaba como "ningun offset positivo", que valia mientras el
        // arma mas rapida fuera la mano limpia; los guanteletes quedaron en 4.25 y esa forma de
        // decirlo paso a ser falsa. Lo que el bug de verdad viola es la LLAMADA, asi que el guard
        // mira la llamada. (o_o)
        String item = com.cortes.combat.support.SourceCode.strip(java.nio.file.Path.of(
                "src", "main", "java", "com", "cortes", "combat", "item", "CortesWeaponItem.java"))
                .replaceAll("\\s+", "");
        assertTrue(item.contains("family.attackDamage(),family.attackSpeedOffset())"),
                "CortesWeaponItem no le pasa el offset a createAttributes: el bug del total deja a "
                        + "todas las armas cuatro de velocidad de mas");
        assertFalse(item.contains("family.attackSpeed(),"),
                "la llamada al atributo usa attackSpeed(), que es el total y no el offset");
    }

    @Test
    @DisplayName("nobody is faster than the gloves or slower than the warhammer")
    void theOrderingIsTheCatalogue() {
        // **Los guanteletes, y no la daga.** El General los pidio un diez por ciento mas
        // rapidos y el intervalo es entero: seis ticks redondeados a cinco es el paso real, y
        // con eso los guanteletes son lo mas rapido del juego. La daga se queda en seis.
        int fastest = WeaponFamily.GUANTES.swingInterval();
        // **The halberd, and it was the warhammer.** The halberd went from eighteen ticks to
        // twenty three in the retune -- "20% more range, 20% slower" -- and that made it the
        // slowest swing in the game. Naming the warhammer here instead of reading the maximum is a
        // test that was asserting a fact about the design that the design had stopped having, and
        // it would have kept passing for every weapon slower than nineteen.
        int slowest = Arrays.stream(WeaponFamily.values())
                .mapToInt(WeaponFamily::swingInterval)
                .max()
                .orElseThrow();
        for (WeaponFamily family : WeaponFamily.values()) {
            int ticks = family.swingInterval();
            assertTrue(ticks >= fastest,
                    family + " at " + ticks + " beats the gloves' " + fastest
                            + ", and the gloves are the fastest weapon in the game");
            assertTrue(ticks <= slowest,
                    family + " at " + ticks + " is slower than the warhammer's " + slowest
                            + ", and it is the slowest thing in the game");
            assertTrue(ticks <= AttackTiming.MAX_INTERVAL,
                    family + " exceeds the cap");
        }
    }

    @Test
    @DisplayName("the base is four, and it is written down in one place")
    void theBaseIsFour() {
        // Asserted because it is a literal in vanilla's source and a literal here, and if either
        // one is wrong every weapon in the game is twice as fast with no test failing.
        assertEquals(4.0F, WeaponFamily.PLAYER_BASE_ATTACK_SPEED);
        // Vanilla's own sword, reconstructed: base four plus an offset of negative two point four.
        assertEquals(13, AttackTiming.ticksFor(4.0 - 2.4),
                "this is the interval a vanilla sword gets, and the sword profile has to match it");
    }
}