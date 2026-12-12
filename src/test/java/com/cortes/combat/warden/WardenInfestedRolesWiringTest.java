package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los infestados: <b>un verbo por cuerpo, y ninguno es "vanilla con buffs"</b>. (o_o)
 *
 * <p><b>Estas fallas no tiran un error.</b> Un murcielago sin correa es un adorno que nunca pia; un
 * cerdo sin ronquido es un animal que camina; un pillager sin ballesta no tiene ninguna meta de
 * ataque; un creeper que carga pero no apaga la mecha de vanilla explota igual; y un enderman
 * que acarrea sin mirar al jugador le tira el enjambre encima sin contra. Cada uno deja su guard
 * sobre el codigo porque el sintoma es "el enjambre se siente raro" y nadie sabe donde mirar. (o_o)</p>
 */
class WardenInfestedRolesWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**el murcielago es un detector con correa y el cerdo un chismoso de la fase 1**")
    void theBatFindsYouAndThePigTellsOnYou() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));

        // **El murcielago.** La correa es la justicia: si se va lejos no se puede matar ni leer.
        assertTrue(engine.contains("tickEchoBat(") && engine.contains("BAT_LEASH")
                        && engine.contains("BAT_SIGHT") && engine.contains("BAT_PING_COOLDOWN"),
                "el murcielago no tiene correa, vista corta ni reloj de pia");
        assertTrue(engine.contains("bat.randomTeleport("),
                "el murcielago no vuelve cerca del jugador cuando se aleja");
        assertTrue(engine.contains("MobEffects.GLOWING"),
                "el pia no delata al jugador: no hay resplandor");
        assertTrue(engine.contains("SoundEvents.SCULK_SHRIEKER_SHRIEK"),
                "el pia no suena: el jugador no sabe que lo encontraron");
        assertTrue(horde.contains("private static float healthFor(")
                        && horde.contains("type == EntityType.BAT"),
                "el murcielago sigue con la vida generica: es un tanque volador");

        // **El cerdo.** Persigue, ronca y le suma aggro de a poco; de cerca acelera.
        assertTrue(engine.contains("tickSwarmPig(") && engine.contains("PIG_SNORT_NEAR")
                        && engine.contains("PIG_SNORT_FAR"),
                "el cerdo no tiene ronquido rapido y lento");
        assertTrue(engine.contains("SoundEvents.PIG_AMBIENT"),
                "el cerdo persigue en silencio: no delata nada");
        assertTrue(engine.contains("addAggro(warden, CUE_AGGRO)"),
                "el ronquido cerca no le suma aggro al jefe");
    }

    @Test
    @DisplayName("**el reparto por fase y los topes de rol**: el escondite no suelta endermans")
    void theRosterDependsOnThePhaseAndTheRolesAreCapped() {
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        assertTrue(horde.contains("TYPES_HIDING") && horde.contains("TYPES_BOSS"),
                "el enjambre volvio a ser una sola lista");
        assertTrue(horde.contains("EntityType.PIG"),
                "el cerdo de sculk no esta en el roster de la fase 1");
        assertTrue(horde.contains("private static List<EntityType<? extends Mob>> preference("),
                "no hay eleccion por situacion: vuelve a ser azar puro");
        assertTrue(horde.contains("fitsCaps(") && horde.contains("countRanged("),
                "no hay topes de rol (un detector, un acarreador, dos a distancia)");
        assertTrue(horde.contains("warden.hasLineOfSight(player)"),
                "la eleccion por situacion no pregunta si el jefe te ve");
        assertTrue(engine.contains("WardenHorde.trySpawn(level, warden, random, true)"),
                "el escondite invoca con el roster de la pelea");
        assertTrue(engine.contains("tuning.infectMobsRadius(), phase.hiding()"),
                "la conversion no sabe en que fase esta el jefe");

        // **La vida por tipo y la velocidad por tipo.** El ballestero no corre.
        assertTrue(horde.contains("private static int speedFor("),
                "todos los infestados siguen con la misma velocidad");
        assertTrue(horde.contains("type == EntityType.PILLAGER"),
                "el ballestero no tiene trato propio en vida o velocidad");
    }

    @Test
    @DisplayName("**el ballestero pega de cerca, la crisalida reclama el piso y el acarreador mueve**")
    void theThreeNewRolesAreWired() {
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));

        // **El ballestero.** Sin ballesta no tiene NINGUNA meta de ataque en vanilla.
        assertTrue(horde.contains("Items.CROSSBOW"),
                "el pillager vuelve a salir desarmado: no puede hacer nada");
        assertTrue(engine.contains("tickSwarmCrossbow(") && engine.contains("CROSSBOW_KEEP"),
                "el ballestero no mantiene su distancia de tres bloques");

        // **La crisalida.** La mecha de vanilla se apaga todos los ticks o explota igual.
        assertTrue(engine.contains("tickCradle(") && engine.contains("setSwellDir(-1)"),
                "el creeper infestado conserva la mecha de vanilla: es un creeper mejorado");
        assertTrue(engine.contains("CRADLE_TICKS") && engine.contains("cradlePulse("),
                "el creeper no carga antes de reventar");
        // **La crisalida ya no se clava: persigue mientras carga.** El playtest la reporto como
        // una torreta que se rodea y se mata. Lo que la vuelve una amenaza es que se te pegue. (o_o)
        int cradleStart = engine.indexOf("private static void tickCradle");
        int cradleEnd = engine.indexOf("private static void cradleRing");
        assertTrue(cradleStart >= 0 && cradleEnd > cradleStart,
                "no se encontro el cuerpo de la crisalida");
        String cradle = engine.substring(cradleStart, cradleEnd);
        assertFalse(cradle.contains("setNoAi(true)"),
                "el creeper volvio a congelarse: es una torreta, no una crisalida");
        assertFalse(cradle.contains("getNavigation().stop()"),
                "la carga le vuelve a cortar la navegacion: no persigue");
        assertTrue(cradle.contains("setNoAi(false)"),
                "falta el salvavidas del creeper que quedo clavado por la version anterior");
        assertTrue(engine.contains("CRADLE_SLOW") && engine.contains("MOVEMENT_SLOWDOWN"),
                "el creeper que persigue carga a la misma velocidad que sin cargar");
        assertTrue(engine.contains("creeper.setTarget(player)"),
                "la crisalida se enciende pero no elige a quien perseguir");
        assertTrue(engine.contains("removeEffect(MobEffects.MOVEMENT_SLOWDOWN)"),
                "el freno de la carga no se va con el pulso: el creeper queda lento para siempre");
        // **El rango sube con la conducta**: el pulso tiene que perdonar que el cuerpo se mueva. (o_o)
        assertTrue(engine.contains("CRADLE_TRIGGER = 4.0D"),
                "la crisalida se enciende a la distancia vieja: 4 es estar cerca del jugador");
        assertTrue(engine.contains("CRADLE_RADIUS = 4.5D"),
                "el pulso perdio el rango extra que compensa el movimiento");
        // **Y ya no es tan lenta.** Slowness V la dejaba sin alcanzar ni al que camina; Slowness II
        // la vuelve una persecucion que hay que correr. (o_o)
        assertTrue(engine.contains("CRADLE_SLOW = 2"),
                "la crisalida volvio a arrastrarse mientras carga");
        // **La mecha de vanilla tiene que estar cerrada en las DOS puertas.** El tick del motor
        // corre antes que la IA; sin el mixin, `SwellGoal` reenciende la mecha y a veces revienta
        // como un creeper normal. (o_o)
        assertTrue(Files.exists(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "CreeperSwellMixin.java")), "falta el mixin que apaga la mecha del infestado");
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("CreeperSwellMixin"),
                    leg + ": el mixin de la mecha no esta en la lista");
        }
        assertTrue(engine.contains("MobEffects.DARKNESS"),
                "el pulso de la crisalida no deja oscuridad");
        assertTrue(engine.contains("WardenHorde.plantSensor("),
                "la crisalida no siembra sensores");
        assertFalse(engine.contains("createExplosion("),
                "la crisalida volvio a ser una explosion de verdad");

        // **El acarreador.**
        assertTrue(engine.contains("tickCarrier(") && engine.contains("CARRIER_COOLDOWN"),
                "el enderman no acarrea al enjambre o no tiene reloj");
        assertTrue(engine.contains("load.randomTeleport("),
                "el acarreador no mueve a un infestado cerca del jugador");
        assertTrue(engine.contains("staredAt(") && engine.contains("getViewVector(1.0F)"),
                "mirar al acarreador no lo frena: perdio la contra de su bicho");
    }

    @Test
    @DisplayName("**el chismoso pesa menos que el ruido y la camada de fase 1 tarda**")
    void theCuesWeighLessThanNoiseAndTheLitterWaits() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        // **Un punto por pia o ronquido.** El jugador que corre suma 3 por segundo; la criatura
        // tiene que delatar sin reemplazar el oido. (o_o)
        assertTrue(engine.contains("CUE_AGGRO = 1"),
                "volvio la criatura que sube el aggro como el ruido del jugador");
        assertFalse(engine.contains("addAggro(warden, tuning.aggroPerRumor())"),
                "el murcielago o el cerdo volvieron a aportar el rumor entero");
        assertTrue(engine.contains("PIG_SNORT_NEAR = 20") && engine.contains("PIG_SNORT_FAR = 80"),
                "el cerdo volvio a roncar varias veces por segundo");
        assertTrue(engine.contains("PIG_FAR = 8.0D"),
                "el cerdo delata desde el borde de la pelea, no desde cerca del jugador");
        // **Y la camada inicial es lenta.** Fase 1 no tiene por que llenar la arena de carne.
        // (o_o)
        assertTrue(WardenTuning.DESIGN.summonMinTicks() >= 900,
                "la camada de la fase 1 vuelve a salir cada ocho segundos");
        assertTrue(WardenTuning.DESIGN.summonMaxTicks() >= 1800,
                "el techo de la camada de la fase 1 quedo corto");
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenSummonMinTicks\", 900")
                            && config.contains("\"wardenSummonMaxTicks\", 1800"),
                    leg + ": la config de la camada de la fase 1 no es 900..1800");
        }
    }
}
