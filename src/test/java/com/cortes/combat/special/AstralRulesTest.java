package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Las cuentas puras del Colimador y del Residuo Astral, sin Minecraft en el classpath. (o_o) */
class AstralRulesTest {

    @ParameterizedTest
    @CsvSource({
            "-1,1.1", "0,1.1", "1,1.2", "2,1.3", "3,1.4", "4,1.5", "9,1.5"
    })
    @DisplayName("el Desfase Astral suma diez puntos por nivel y tope cincuenta")
    void theBonusGrowsTenPointsPerLevel(int amplifier, float multiplier) {
        assertEquals(multiplier, AstralRules.damageMultiplier(amplifier), 1.0E-6F,
                "nivel " + (amplifier + 1));
    }

    @ParameterizedTest
    @CsvSource({
            "0,50,50,51",
            "1,40,60,61",
            "2,30,70,71",
            "9,30,70,71"
    })
    @DisplayName("el efecto sube un nivel cada 2,5 s y Deriva lo adelanta")
    void theEffectPromotesOnSchedule(int deriva, int ticks, int promotesAt, int notYet) {
        assertEquals(ticks, AstralRules.promoteTicks(deriva));
        assertTrue(AstralRules.promotes(promotesAt, deriva),
                "con duracion " + promotesAt + " y Deriva " + deriva + " deberia subir");
        assertFalse(AstralRules.promotes(notYet, deriva),
                "con duracion " + notYet + " y Deriva " + deriva + " todavia no");
        assertEquals(1, AstralRules.promotedAmplifier(0));
        assertEquals(4, AstralRules.promotedAmplifier(3));
        assertEquals(AstralRules.MAX_AMPLIFIER, AstralRules.promotedAmplifier(4));
        assertEquals(AstralRules.MAX_AMPLIFIER, AstralRules.promotedAmplifier(7));
    }

    @Test
    @DisplayName("la lente gasta medio uso por tick al arrancar y uno a rampa plena")
    void theLensBurnsAlongTheRamp() {
        assertEquals(0.0D, AstralRules.lensSpent(0.0D), 1.0E-9, "sin ticks no gasta");
        assertEquals(30.0D, AstralRules.lensSpent(AstralRules.RAMP_TICKS), 1.0E-9,
                "la rampa entera gasta treinta usos");
        double atFullLifetime = AstralRules.RAMP_TICKS + AstralRules.LENS_USES - 30.0D;
        assertEquals(AstralRules.LENS_USES, AstralRules.lensSpent(atFullLifetime), 1.0E-9,
                "ochocientos usos son cuarenta segundos a rampa plena");
        assertEquals(AstralRules.LENS_USES, AstralRules.lensBurn(0, (int) atFullLifetime, 0),
                "sin Pulido, la lente entera");
        assertEquals(600, AstralRules.lensBurn(0, (int) atFullLifetime, 1),
                "Pulido I ahorra un cuarto");
        assertEquals(400, AstralRules.lensBurn(0, (int) atFullLifetime, 2),
                "Pulido II gasta la mitad");
        assertEquals(400, AstralRules.lensBurn(0, (int) atFullLifetime, 5),
                "y por encima del tope no ahorra mas");
        assertEquals(0, AstralRules.lensBurn(5, 5, 0), "el mismo tick no gasta dos veces");
    }

    @ParameterizedTest
    @CsvSource({
            "1,0,0,0,5",
            "0,1,0,1,9",
            "0,0,-1,2,14"
    })
    @DisplayName("la cruz vive en el plano de la cara y Cascada agrega diagonales y fondo")
    void theCrossFollowsTheFace(int nx, int ny, int nz, int cascada, int count) {
        List<int[]> offsets = AstralRules.crossOffsets(nx, ny, nz, cascada);
        assertEquals(count, offsets.size(), "face " + nx + "," + ny + "," + nz
                + " cascada " + cascada);
        Set<String> seen = new HashSet<>();
        for (int[] o : offsets) {
            assertTrue(seen.add(o[0] + "," + o[1] + "," + o[2]),
                    "celda repetida " + o[0] + "," + o[1] + "," + o[2]);
            assertTrue(o[0] * nx + o[1] * ny + o[2] * nz <= 0,
                    "la cruz no puede salir hacia afuera de la cara");
        }
        assertEquals(0, offsets.get(0)[0] + offsets.get(0)[1] + offsets.get(0)[2],
                "el centro siempre es la primera celda");

        // El residuo va alrededor de la cruz, nunca en sus celdas, y la probabilidad es baja. (o_o)
        List<int[]> ring = AstralRules.ringOffsets(nx, ny, nz, cascada);
        if (cascada == 0) {
            assertEquals(16, ring.size(), "la corona de la cruz de cinco tiene dieciseis celdas");
        }
        Set<String> crossKeys = new HashSet<>();
        for (int[] o : offsets) {
            crossKeys.add(o[0] + "," + o[1] + "," + o[2]);
        }
        Set<String> ringKeys = new HashSet<>();
        for (int[] o : ring) {
            String key = o[0] + "," + o[1] + "," + o[2];
            assertFalse(crossKeys.contains(key), "el anillo no puede ocupar una celda de la cruz");
            assertTrue(ringKeys.add(key), "celda repetida en el anillo " + key);
            int depth = o[0] * nx + o[1] * ny + o[2] * nz;
            assertTrue(depth <= 0 && depth >= -1,
                    "la corona vive en el plano de la cara o en la capa de Cascada");
        }
        assertTrue(AstralRules.residueBlockChance() > 0.0F
                && AstralRules.residueBlockChance() < 0.15F, "la probabilidad de residuo es baja");

        assertTrue(AstralRules.isSpecialBlockPath("diamond_ore"), "una mena es especial");
        assertTrue(AstralRules.isSpecialBlockPath("oak_chest"), "un cofre es especial por su BE");
        assertTrue(AstralRules.isSpecialBlockPath("crafting_table"), "un interactuable es especial");
        assertFalse(AstralRules.isSpecialBlockPath("stone"), "la piedra comun deja residuo");
        assertFalse(AstralRules.isSpecialBlockPath("deepslate"), "la pizarra tambien");
    }
}
