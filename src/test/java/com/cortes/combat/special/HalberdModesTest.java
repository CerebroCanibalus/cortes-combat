package com.cortes.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.ReachProfile;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Las dos modalidades de la alabarda: <b>cada una con su alcance, cono, tempo y carga</b>. (o_o)
 *
 * <p>Lo que se afirma no es "estos numeros son buenos" sino que las dos son <em>opuestas</em>:
 * si alguna vez alguien invierte una fila, la identidad de cada modo desaparece y el jugador
 * tiene dos alabardas iguales con distinto nombre.</p>
 */
class HalberdModesTest {

    @ParameterizedTest
    @CsvSource({
            // Balance 2026-12-13: corte -20% alcance / -15% tempo; lanza -20% tempo / -20% cono.
            "CUT,   3.36, 58.0, 19, 44",
            "LANCE, 6.0,  24.0, 28, 22"
    })
    @DisplayName("cada modalidad trae su alcance, cono, tempo y carga")
    void eachModeHasItsNumbers(String modeName, float reach, float angle, int interval,
                               int chargeTicks) {
        HalberdMode mode = HalberdMode.valueOf(modeName);
        ReachProfile profile = HalberdModes.reach(mode);
        assertEquals(reach, profile.distance(), 1.0E-4, modeName + " alcance");
        assertEquals(angle, profile.horizontalAngle(), 1.0E-4, modeName + " cono");
        assertEquals(interval, HalberdModes.interval(mode), modeName + " tempo");
        assertEquals(chargeTicks, HalberdModes.charge(mode).fullChargeTicks(),
                modeName + " carga");
    }

    @Test
    @DisplayName("**corte: cerca, ancho y rapido, con carga lenta; lanza: lejos, angosto y lento, con carga rapida**")
    void theTwoModesAreOpposites() {
        ReachProfile cut = HalberdModes.reach(HalberdMode.CUT);
        ReachProfile lance = HalberdModes.reach(HalberdMode.LANCE);

        assertTrue(lance.distance() > cut.distance(), "la lanza llega mas lejos que el corte");
        assertTrue(cut.horizontalAngle() > lance.horizontalAngle(), "el corte abre mas el cono");
        assertTrue(HalberdModes.interval(HalberdMode.CUT) < HalberdModes.interval(HalberdMode.LANCE),
                "el corte pega mas seguido");
        assertTrue(HalberdModes.charge(HalberdMode.LANCE).fullChargeTicks()
                        < HalberdModes.charge(HalberdMode.CUT).fullChargeTicks(),
                "la lanza carga mas rapido: es el precio al reves en cada modo");
        assertEquals(HalberdMode.CUT, HalberdMode.DEFAULT, "una alabarda nace en corte");
        assertEquals(HalberdMode.LANCE, HalberdMode.CUT.next(), "el click derecho alterna");
        assertEquals(HalberdMode.CUT, HalberdMode.LANCE.next());
    }

    @Test
    @DisplayName("**el marcador escala el barrido solo si el boton derecho ES un barrido**")
    void theMarkerOnlyScalesASweep() {
        String air = com.cortes.combat.support.SourceCode.strip(
                java.nio.file.Path.of("src/main/java/com/cortes/combat/attack/MaceAir.java"));
        assertTrue(air.contains("HalberdSweep.shows("),
                "**`displayedFor` tiene que preguntar el verbo**: en la lanza el click derecho es "
                        + "una estocada y el marcador le dibujaba el cono del barrido (x1.35) sobre "
                        + "seis bloques -- el veto C4 con el signo cambiado");
        String sweep = com.cortes.combat.support.SourceCode.strip(
                java.nio.file.Path.of("src/main/java/com/cortes/combat/special/HalberdSweep.java"));
        assertTrue(sweep.contains("StanceVerb.SWEEP_ON_CHARGE"),
                "y el verbo es el de la postura ACTIVA, no el del perfil del arma");
    }

    /**
     * <b>Las dos copias de los numeros dicen lo mismo.</b> (o_o)
     *
     * <p>{@code builtin.yaml} es la fuente en juego y {@link HalberdModes} es la red de
     * seguridad que {@code ItemStances} usa si el pack no esta. Dos copias de los mismos numeros
     * es exactamente la clase de bug que costo tres rondas de playtest: el marcador leia una y el
     * golpe la otra, y las dos estaban "bien".</p>
     *
     * <p><b>Y el id, comparado de vuelta.</b> {@code HalberdMode#byId} cae al modo por defecto en
     * silencio; un id del YAML que el enum no conoce se lee como "corte" y nadie se entera. Asi que
     * se compara el id <em>resuelto</em> contra el escrito, no solo los numeros.</p>
     */
    @Test
    @DisplayName("el YAML y la tabla horneada: mismos ids, mismo alcance, mismo tempo, misma carga")
    void theBakedTableMatchesTheYaml() {
        var builtIn = com.cortes.combat.weaponpack.WeaponPackLoader.loadBuiltIn();
        com.cortes.combat.weaponpack.WeaponPackSpec.Entry halberd =
                builtIn.packs().get(0).weapons().stream()
                        .filter(e -> "#cortescombat:profile/halberd".equals(e.tag()))
                        .findFirst().orElse(null);
        assertNotNull(halberd, "falta la entrada por tag de la alabarda en builtin.yaml");
        assertNotNull(halberd.modes(), "y no declara sus modos");

        assertEquals(HalberdMode.DEFAULT.id(), halberd.modes().defaultMode(),
                "el modo de nacimiento del YAML y el del enum");
        assertEquals(halberd.modes().modes().stream()
                        .map(com.cortes.combat.weaponpack.WeaponPackSpec.Mode::id).toList(),
                HalberdStances.set().modes().stream()
                        .map(com.cortes.combat.stance.StanceMode::id).toList(),
                "**los ids de la tabla horneada, en el mismo orden que el YAML**: un id que falta "
                        + "hace que `spec()` caiga al molde en silencio");

        for (com.cortes.combat.weaponpack.WeaponPackSpec.Mode mode : halberd.modes().modes()) {
            HalberdMode baked = HalberdMode.byId(mode.id());
            assertEquals(mode.id(), baked.id(),
                    "el id '" + mode.id() + "' no existe en el enum y se lee como '"
                            + baked.id() + "'");
            com.cortes.combat.weaponpack.WeaponPackSpec.Stance stance = mode.stances().get(0);
            assertNotNull(stance.reach(), mode.id() + " declara su alcance en el YAML");
            ReachProfile bakedReach = HalberdModes.reach(baked);
            assertEquals(stance.reach().floatValue(), bakedReach.distance(), 1.0E-4,
                    mode.id() + " alcance");
            assertEquals(stance.cone().horizontal().floatValue(),
                    bakedReach.horizontalAngle(), 1.0E-4, mode.id() + " cono horizontal");
            assertEquals(stance.cone().vertical().floatValue(),
                    bakedReach.verticalAngle(), 1.0E-4, mode.id() + " cono vertical");
            assertEquals(stance.interval().intValue(), HalberdModes.interval(baked),
                    mode.id() + " tempo");
            assertEquals(stance.chargeTicks().intValue(),
                    HalberdModes.charge(baked).fullChargeTicks(), mode.id() + " carga");
        }
    }
}
