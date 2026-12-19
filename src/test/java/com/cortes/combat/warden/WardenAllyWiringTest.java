package com.cortes.combat.warden;

import com.cortes.combat.boss.TargetScore;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los aliados del mundo frente al Warden: <b>villagers... no: illagers en grupo, golems que no
 * huyen, evoker que cura</b> y el aggro de mobs subordinado al de jugadores. (o_o)
 */
class WardenAllyWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest(name = "miembros {0}, vida minima {1} -> pelea {2}")
    @CsvSource({"1, 1.0, false", "2, 1.0, false", "3, 1.0, true", "5, 0.9, true",
            "3, 0.4, true", "4, 0.24, false", "3, 0.25, true"})
    @DisplayName("**un grupo de tres o mas pelea salvo que este a punto de caer (25 %)**")
    void groupFightsOnlyWithThreeAndHealth(int members, float health, boolean expected) {
        assertEquals(expected, IllagerSquad.fights(members, health),
                "la regla del grupo de illagers no coincide");
    }

    @Test
    @DisplayName("**el puntaje no sesga el tipo y el lock es de 1 a 3 segundos**")
    void scoreHasNoKindBiasAndTheLockIsOneToThreeSeconds() {
        TargetScore.Weights w = TargetScore.Weights.DEFAULT;
        assertEquals(0.0D, w.playerBias(), 0.0D, "el jugador no puede tener ventaja de tipo");
        assertEquals(0.0D, w.petBias(), 0.0D, "la mascota no puede tener ventaja de tipo");
        assertEquals(0.0D, w.mobBias(), 0.0D, "el mob no puede tener desventaja de tipo");
        assertTrue(com.cortes.combat.boss.BossTuning.DESIGN.lockMinTicks() == 20
                        && com.cortes.combat.boss.BossTuning.DESIGN.lockMaxTicks() == 60,
                "el lock debe sortearse entre 20 y 60 ticks");
        for (String leg : new String[]{"main", "v120"}) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"bossLockMinTicks\", 20")
                            && config.contains("\"bossLockMaxTicks\", 60"),
                    leg + ": la config del lock no es 1 s a 3 s");
        }
    }

    @Test
    @DisplayName("**illagers, golems, evoker y aggro de mobs estan cableados en el motor**")
    void alliesAndMobAggroAreWired() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        String horde = source(ROOT.resolve("warden/WardenHorde.java"));
        String allies = source(ROOT.resolve("warden/WardenIllagers.java"));
        String scare = engine.substring(engine.indexOf("private static void scareTheLiving("),
                engine.indexOf("private record Cue("));
        assertTrue(scare.contains("IronGolem") && scare.contains("AbstractIllager"),
                "los golems o los illagers volvieron a huir con la manda generica");
        assertTrue(engine.contains("WardenIllagers.tick(") && engine.contains("ILLAGER_TICK_INTERVAL"),
                "el motor no corre el grupo de illagers");
        assertTrue(engine.contains("phase.mobAggro() > 0")
                        && engine.contains("source.getEntity() instanceof Mob attacker")
                        && engine.contains("focus(warden, attacker)")
                        && engine.contains("withMobAggro(WardenRules.AGGRO_MAX)"),
                "un mob que pega al Warden no activa su aggro ni lo toma de objetivo en el acto");
        // **La furia vanilla es la puerta de la actividad FIGHT.** Si es cero, el cerebro borra
        // el ATTACK_TARGET en el tick siguiente; el foco la sube a 100 y el mixin la deja pasar
        // para mobs (solo cancela al jugador en el escondite). (o_o)
        assertTrue(engine.contains("increaseAngerAt(target, 100")
                        && engine.contains("warden.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target)"),
                "focus no enoja de verdad al Warden: FIGHT le borra el objetivo al mob");
        String behavior = source(ROOT.resolve("mixin/WardenBehaviorMixin.java"));
        assertTrue(behavior.contains("entity instanceof Player") && behavior.contains("target instanceof Player"),
                "el mixin sigue cancelando la furia/objetivo de mobs en el escondite");
        assertTrue(allies.contains("AbstractIllager") && allies.contains("setTarget(warden)"),
                "el grupo sano no ataca al Warden");
        assertTrue(allies.contains("protectedByEvoker(") && allies.contains("clearInfested(")
                        && allies.contains("EVOKER_CAST_SPELL")
                        && allies.contains("instanceof Evoker"),
                "el evoker no cura ni da inmunidad a los illagers infestados");
        assertTrue(horde.contains("WardenIllagers.groupFights(")
                        && horde.contains("WardenIllagers.protectedByEvoker(")
                        && horde.contains("mob instanceof Raider"),
                "infectMobs se sigue comiendo a los illagers del grupo o del aura del evoker");
        // **Voladores: no se persiguen ni se excava por ellos; solo si estan cerca.**
        assertTrue(horde.contains("FLYING_PREY_RADIUS = 8.0D")
                        && horde.contains("isFlying(")
                        && horde.contains("FlyingMob")
                        && horde.contains("mob.getNavigation() instanceof FlyingPathNavigation"),
                "WardenHorde no reconoce ni limita a los mobs voladores");
        assertTrue(engine.contains("WardenHorde.isFlying(currentMob)")
                        && engine.contains("WardenHorde.FLYING_PREY_RADIUS")
                        && engine.contains("phase.attack().isNone() && !flying"),
                "el Warden sigue persiguiendo/excavando por un mob volador");
        // **Illagers: infectables salvo el Evoker, y solo por conversion (no en la horda).**
        assertTrue(horde.contains("INFECTABLE_ILLAGERS") && horde.contains("EntityType.VINDICATOR")
                        && horde.contains("EntityType.ILLUSIONER")
                        && horde.contains("EntityType.WITCH")
                        && horde.contains("EntityType.RAVAGER")
                        && horde.contains("!(mob instanceof Evoker)"),
                "faltan los illagers infectables o el Evoker no es inmune");
        assertTrue(horde.contains("roster.contains(mob.getType())")
                        && horde.contains("INFECTABLE_ILLAGERS.contains(mob.getType())"),
                "los infectables extra tienen que seguir siendo SOLO de conversion");
        // **Un infestado nunca ataca a su Warden (ni a otro infestado).**
        assertTrue(horde.contains("mob.setTarget(null);"),
                "la conversion no borra el objetivo anterior del illager");
        assertTrue(engine.contains("mob.getTarget() instanceof Warden")
                        && engine.contains("WardenStore.infested(mob.getTarget())"),
                "un infestado puede seguir con el Warden (o un aliado) como objetivo");
        // **Pistas**: primera certera y despues aggro; mas frecuentes con aggro.
        assertTrue(engine.contains("WardenStore.firstHintDone(warden)")
                        && engine.contains("WardenRules.poiDistance(aggro, tuning, firstHint)")
                        && engine.contains("WardenRules.poiInterval(phase.aggro())")
                        && engine.contains("setFirstHintDone(warden, false)"),
                "las pistas no dependen del aggro ni regalan la primera certera");
        // **Sonidos fuertes + racha + emision**.
        assertTrue(engine.contains("onPlayerSound(ServerLevel level, Player player, int baseThreat)")
                        && engine.contains("WardenRules.soundStreak(")
                        && engine.contains("WardenRules.soundThreat(")
                        && engine.contains("gainPlayerThreat(")
                        && engine.contains("onHardFall(")
                        && engine.contains("onExplosionNoise(")
                        && engine.contains("clearSoundHistory()")
                        && engine.contains("signalHeardSound(")
                        && engine.contains("SoundEvents.WARDEN_LISTENING_ANGRY")
                        && engine.contains("getLookControl().setLookAt(x, y + 0.5D, z"),
                "falta el sistema de sonidos con racha o la senal visible del Warden");
        String arcabuz = source(Path.of("src/main/java/com/cortes/combat/special/Arcabuz.java"));
        String colimador = source(Path.of("src/main/java/com/cortes/combat/special/Colimador.java"));
        assertTrue(arcabuz.contains("shotNoise(level, player)")
                        && arcabuz.contains("SOUND_ARCABUZ_RELOAD_THREAT")
                        && arcabuz.contains("GameEvent.ITEM_INTERACT_FINISH")
                        && arcabuz.contains("GameEvent.PROJECTILE_SHOOT")
                        && colimador.contains("SOUND_COLIMADOR_SHOT_THREAT")
                        && colimador.contains("SOUND_LENS_INSTALL_THREAT")
                        && colimador.contains("GameEvent.ITEM_INTERACT_FINISH"),
                "recargar/colocar lente no emite sonido ni los disparos alimentan al Warden");
        for (String leg : new String[]{"main", "v120"}) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("onHardFall(level, player")
                            && events.contains("onExplosionNoise(")
                            && events.contains("clearSoundHistory()"),
                    leg + ": los eventos de sonido del Warden no estan cableados");
        }
        // **Shriekers: 30 % invocables y solo los nuevos.**
        assertTrue(horde.contains("SHRIEKER_SUMMON_CHANCE = 0.30D")
                        && horde.contains("CAN_SUMMON")
                        && horde.contains("shriekersAround("),
                "los shriekers sembrados no llevan can_summon al 30 %");
        assertFalse(engine.contains("WardenStore.clearInfested("),
                "la curacion deberia vivir en WardenIllagers, no en el motor");
        for (String leg : new String[]{"main", "v120"}) {
            String command = source(Path.of("src", leg, "java", "com", "cortes", "combat", "command",
                    "CortesCommand.java"));
            assertTrue(command.contains("literal(\"warden\")")
                            && command.contains("WardenDebug.toggle(")
                            && command.contains("WardenDebug.lines("),
                    leg + ": falta el comando /cc warden (toggle + foto)");
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenDebug.tick(level, warden)"),
                    leg + ": el tick del Warden no actualiza el debug vivo");
        }
        String debug = source(ROOT.resolve("warden/WardenDebug.java"));
        assertTrue(debug.contains("ClientboundSetActionBarTextPacket")
                        && debug.contains("getActiveNonCoreActivity")
                        && debug.contains("MemoryModuleType.WALK_TARGET")
                        && debug.contains("getNextNodeIndex")
                        && debug.contains("WardenDebugPayload")
                        && debug.contains("GLOWING")
                        && !debug.contains("ParticleTypes"),
                "el debug vivo no muestra ruta, actividad y objetivo, o volvio a mandar particulas");
        for (String leg : new String[]{"main", "v120"}) {
            String client = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "CortesCombatClient.java"));
            assertTrue(client.contains("register(WardenDebugRenderer.class)"),
                    leg + ": el renderer del debug del Warden no esta registrado en el cliente");
            String renderer = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "WardenDebugRenderer.java"));
            assertTrue(renderer.contains("RenderType.lines()")
                            && renderer.contains("box(")
                            && renderer.contains("bar(")
                            && renderer.contains("getBoundingBox"),
                    leg + ": el debug del Warden no dibuja ruta, cajas y barra con lineas");
            String payload = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "WardenDebugPayload.java"));
            assertTrue(payload.contains("walkTarget") && payload.contains("threatIds")
                            && payload.contains("MAX_PATH"),
                    leg + ": el paquete del debug no lleva ruta, tabla y tope");
        }
        String mirror = source(ROOT.resolve("client/WardenDebugClient.java"));
        assertTrue(mirror.contains("accept(WardenDebugPayload") && mirror.contains("clear()"),
                "el cliente no guarda ni limpia las fotos del debug del Warden");
        for (String leg : new String[]{"main", "v120"}) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("RoarBehaviorMixin"),
                    leg + ": el rugido de vanilla no esta apagado en el config de mixins");
        }
        String roar = source(ROOT.resolve("mixin/RoarBehaviorMixin.java"));
        assertTrue(roar.contains("Roar.class") && roar.contains("ROAR_TARGET")
                        && roar.contains("ROAR_SOUND_COOLDOWN"),
                "el mixin del rugido no borra la memoria ni bloquea el sonido");
        assertTrue(engine.contains("eraseMemory(MemoryModuleType.ROAR_TARGET)")
                        && engine.contains("previous != target")
                        && engine.contains("SoundEvents.WARDEN_ANGRY"),
                "focus no limpia el rugido ni avisa con un gruñido el cambio de objetivo");
        // **Perf y fugas de la IA del Warden**: el infestado resuelve su jefe por id (no barre 64
        // bloques por tick), la proteccion de evoker se toma una vez, el debug suelta al que se va
        // y el cliente recibe el unmark del infestado muerto. (o_o)
        assertTrue(engine.contains("homeWarden(level, mob)")
                        && engine.contains("WardenStore.homeWarden(mob)")
                        && engine.contains("new WardenInfestPayload(-entity.getId())")
                        && horde.contains("WardenStore.setHomeWarden(mob, warden.getId())")
                        && horde.contains("WardenIllagers.evokersAround(")
                        && horde.contains("protectedByEvoker(evokers, mob)"),
                "la IA del Warden volvio a barrer entidades por tick o el cliente no suelta el id del muerto");
        for (String leg : new String[]{"main", "v120"}) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenDebug.stop(player)")
                            && events.contains("WardenDebug.clear()"),
                    leg + ": el debug vivo del Warden no suelta al jugador que se va");
        }
        // **Caza de mobs: radio 30, calma real, habilidades a distancia y excavacion.**
        assertTrue(engine.contains("MOB_CHASE_RADIUS = 30.0D")
                        && engine.contains("countPrey(level, warden, Math.min(sustain, MOB_CHASE_RADIUS))")
                        && engine.contains("tuning.aggroDecay() * 2"),
                "el aggro de mobs no se calma: radio de presa o sangrado sin tocar");
        assertTrue(engine.contains("MOB_HUNT_ATTACKS") && engine.contains("WardenAttack.SCULK_TENDRILS")
                        && engine.contains("WardenAttack.SCULK_VOMIT")
                        && engine.contains("tickMobHunt(")
                        && engine.contains("tickDig(level, warden, tuning, phase, current)"),
                "el escondite no usa habilidades a distancia ni excava para alcanzar mobs");
        assertTrue(engine.contains("warden.distanceTo(current) > (flying")
                        && engine.contains("? WardenHorde.FLYING_PREY_RADIUS : MOB_CHASE_RADIUS)"),
                "el Warden sigue persiguiendo un mob a 30+ bloques (u 8 si vuela)");
        // **Un solo Warden natural por zona.**
        String spawn = source(ROOT.resolve("warden/WardenSpawn.java"));
        assertTrue(spawn.contains("EXCLUSION_RADIUS = 100.0D") && spawn.contains("TRIGGERED"),
                "falta la regla de exclusion del Warden natural a 100 bloques");
        for (String leg : new String[]{"main", "v120"}) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("setSpawnCancelled(true)")
                            && events.contains("anotherWardenNear(")
                            && events.contains("WardenSpawn.isNatural("),
                    leg + ": el spawn natural del segundo Warden no se bloquea");
        }
    }
}
