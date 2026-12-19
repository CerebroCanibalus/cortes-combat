package com.cortes.combat.boss;

import com.cortes.combat.support.SourceCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El cableado del target compartido: <b>el Warden deja de mirar al mas cercano</b>. (o_o)
 */
class BossTargetingWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**el Warden delega en la tabla compartida: golpe, eleccion, rescate y limpieza**")
    void theWardenDelegatesTargetingToTheSharedModule() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        assertTrue(engine.contains("BossTargeting.onDamaged(")
                        && engine.contains("BossTargeting.forceThreat(")
                        && engine.contains("BossTargeting.update(")
                        && engine.contains("BossTargeting.choose(")
                        && engine.contains("BossTargeting.topPlayer(")
                        && engine.contains("BossTargeting.clear("),
                "el motor no usa la tabla compartida en alguna de sus puertas");
        assertTrue(engine.contains("source.getEntity() instanceof Player"),
                "el motor no distingue el golpe del jugador para abrir la pelea");
        for (String leg : new String[] { "main", "v120" }) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("onWardenDamaged(level, warden") && events.contains("getSource()"),
                    leg + ": el evento no le pasa la fuente del dano al motor");
        }
    }

    @Test
    @DisplayName("**la barra de jefe es por rango, no para todo el nivel**")
    void theBossBarIsRangeBased() {
        String bar = source(ROOT.resolve("warden/WardenBossBar.java"));
        assertTrue(bar.contains("double showRange") && bar.contains("double hideRange")
                        && bar.contains("distanceToSqr(warden)"),
                "la barra sigue agregando a todos los jugadores del nivel");
        assertTrue(bar.contains("bar.removePlayer("),
                "la barra no se saca cuando el jugador se aleja");
    }

    @Test
    @DisplayName("**la tabla se guarda en el NBT, se poda y el lock sobrevive**")
    void theTableIsPersistedAndPruned() {
        String store = source(ROOT.resolve("boss/BossTargetStore.java"));
        String targeting = source(ROOT.resolve("boss/BossTargeting.java"));
        assertTrue(store.contains("cortescombat_boss_threat"),
                "la tabla no se guarda en el NBT del jefe");
        assertTrue(store.contains("cortescombat_boss_lock_id")
                        && store.contains("cortescombat_boss_lock_until"),
                "el lock no sobrevive al chunk");
        assertTrue(targeting.contains("table.prune(") && targeting.contains("tuning.expiryTicks()"),
                "la tabla no poda lo que se fue");
        assertTrue(targeting.contains("TargetLock.ticks(") && targeting.contains("shouldSwitch("),
                "la eleccion no usa el lock variable ni el margen de cambio");
    }

    @Test
    @DisplayName("**la config del target es compartida y esta en las dos patas**")
    void theBossConfigIsSharedOnBothLegs() {
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            for (String key : new String[] { "bossTargetRadius", "bossTargetRange",
                    "bossScanInterval", "bossThreatDecay", "bossLockMinTicks", "bossLockMaxTicks",
                    "bossSwitchMargin", "bossBarShowRange", "bossBarHideRange",
                    "bossDamageThreat", "bossPetHitThreat", "bossPetOwnerShare",
                    "bossNoiseThreat" }) {
                assertTrue(config.contains("\"" + key + "\""),
                        leg + ": falta la clave " + key);
            }
            assertTrue(config.contains("public static com.cortes.combat.boss.BossTuning bossTuning()"),
                    leg + ": no hay bossTuning() compartido");
        }
        assertTrue(BossTuning.DESIGN.lockMinTicks() == 20
                        && BossTuning.DESIGN.lockMaxTicks() == 60
                        && BossTuning.DESIGN.barShowRange() == 48.0D
                        && BossTuning.DESIGN.barHideRange() == 64.0D,
                "el lock ahora es 1 s a 3 s (20..60 ticks), y la barra sigue 48/64");
    }
}
