package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La pared de zarcillos: entidad propia, modelo propio y cableada en las dos patas. (o_o)
 *
 * <p><b>Ninguna de estas fallas tira un error.</b> Si el zarcillo no se registra, el ataque
 * devuelve {@code null} en {@code create} y no brota nada; si falta la capa del modelo, el cliente
 * revienta al hornear modelos y no cuando aparece el zarcillo; si la lentitud pierde el
 * amplificador, el ataque sigue pegando y la trampa desaparece. Por eso cada pieza tiene su guard
 * sobre el codigo. (o_o)</p>
 */
class WardenTendrilsWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**los zarcillos son una entidad propia y el ataque ya no usa los colmillos del evoker**")
    void theTendrilWallIsItsOwnEntity() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        assertFalse(attacks.contains("EvokerFangs"),
                "el ataque volvio a los colmillos de vanilla: sin modelo propio ni golpe bajo");
        assertTrue(attacks.contains("SculkTendril tendril = ")
                        && attacks.contains("ModEntities.SCULK_TENDRIL.get()")
                        && attacks.contains("level.addFreshEntity(tendril)"),
                "el ataque no crea zarcillos propios");
        assertTrue(attacks.contains("lagged(warden.getTarget(), WardenAttack.SCULK_TENDRILS")
                        && attacks.contains("tuning.tendrilDamage()"),
                "la linea no apunta a la posicion vieja o no cobra el dano del balance");
        assertTrue(attacks.contains("Math.sin(index * 1.35D) * TENDRIL_ZIGZAG"),
                "la linea perdio el zigzag y volvio a ser una regla");
        // **Mas comunes, mas largos, mas rapidos y con mas homing.** Los cuatro numeros que el
        // playtest pidio mover viven en un bloque del codigo y ninguno falla en silencio: una pared
        // corta se ve corta, una lenta se siente lenta y un homing flojo se esquiva caminando. (o_o)
        assertTrue(attacks.contains("TENDRIL_MAX = 28"),
                "la pared quedo corta de brotes para treinta bloques");
        assertTrue(attacks.contains("TENDRIL_STAGGER = 1"),
                "la fila sigue saliendo lenta: dos ticks por brote");
        assertTrue(attacks.contains("TENDRIL_HOMING = 0.72F"),
                "el homing volvio a ser demasiado sutil");
        assertTrue(attacks.contains("TENDRIL_ZIGZAG = 1.25D"),
                "el zigzag quedo demasiado apretado");
        assertTrue(attacks.contains("TENDRIL_STEP = 2.5D"),
                "los brotes volvieron a salir pegados: el zarcillo crecio un 25 % y la separacion no");
        // **La rafaga.** De una a cinco paredes, en abanico, y hasta un 50 % mas de rango con la
        // vida baja. Es la misma escalada que el vomito, con la secuencia mucho mas rapida. (o_o)
        assertTrue(attacks.contains("TENDRIL_WALLS_MAX = 5"),
                "la rafaga de zarcillos no llega a cinco paredes");
        assertTrue(attacks.contains("TENDRIL_FAN_DEGREES = 7.0D"),
                "las paredes se pisan: sin abanico la rafaga es una sola linea repetida");
        assertTrue(attacks.contains("WardenRules.volleyCount(health, 1, TENDRIL_WALLS_MAX"),
                "la cantidad de paredes no escala con la vida");
        assertTrue(attacks.contains("WardenRules.tendrilRange(health, attack.unlockRatio())"),
                "el rango de la pared no crece con la vida");
        assertTrue(attacks.contains("flat.length() + TENDRIL_OVERSHOOT"),
                "la pared vuelve a terminar en los pies del jugador: le falta la cola");
        assertTrue(attacks.contains("SoundEvents.SCULK_CLICKING")
                        && attacks.contains("SoundEvents.WARDEN_TENDRIL_CLICKS")
                        && attacks.contains("SoundEvents.SCULK_BLOCK_CHARGE"),
                "el aviso y el brote perdieron las dos capas de sonido (sculk + vanilla)");

        // **El trabajo de la Trombosis vive en el efecto.** Corre o salta: se pregunta cada pulso;
        // un dote ciego cobraria tambien al jugador quieto. El gemelo de 1.20.1 solo cambia la
        // firma del tick. (o_o)
        for (String leg : new String[] { "main", "v120" }) {
            String effect = source(Path.of("src", leg, "java", "com", "cortes", "combat", "effect",
                    "TrombosisEffect.java"));
            assertTrue(effect.contains("isSprinting()") && effect.contains("!entity.onGround()"),
                    leg + ": la Trombosis no cobra al correr o saltar");
            assertTrue(effect.contains("INTERVAL_TICKS = 10"),
                    leg + ": el pulso de la Trombosis no es de medio segundo");
        }

        for (String leg : new String[] { "main", "v120" }) {
            Path entity = Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkTendril.java");
            assertTrue(Files.exists(entity), leg + ": falta la entidad del zarcillo");
            String tendril = source(entity);
            assertTrue(tendril.contains("defineSynchedData"),
                    leg + ": la entidad no cubre la firma de datos sincronizados de su pata");
            assertTrue(tendril.contains("ModEffects.trombosis()")
                            && tendril.contains("TROMBOSIS_TICKS = 100")
                            && !tendril.contains("MOVEMENT_SLOWDOWN"),
                    leg + ": el golpe no deja Trombosis de cinco segundos (o volvio a frenar)");
            String effect = source(Path.of("src", leg.equals("main") ? "main" : "v120", "java",
                    "com", "cortes", "combat", "registry", "ModEffects.java"));
            assertTrue(effect.contains("TROMBOSIS") && effect.contains("trombosis()"),
                    leg + ": el efecto Trombosis no esta registrado o no tiene fachada");
            assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                    "textures", "mob_effect", "trombosis.png")),
                    "falta el sprite template de la Trombosis");
            assertTrue(tendril.contains("JUMP_CLEAR") && tendril.contains("victim.getY() >"),
                    leg + ": el golpe perdio el veredicto por los pies y ya no se salta");
            assertTrue(tendril.contains("WardenStore.infested(victim)"),
                    leg + ": el zarcillo lastima a los infestados del Warden");
            assertTrue(tendril.contains("ModSounds.SCULK_TENDRIL_EMERGE"),
                    leg + ": el brote no toca el golpe de salida propio");

            String registry = source(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "registry", "ModEntities.java"));
            assertTrue(registry.contains("sculk_tendril") && registry.contains("SculkTendril::new"),
                    leg + ": el tipo del zarcillo no esta registrado");

            String client = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "CortesCombatClient.java"));
            assertTrue(client.contains("SCULK_TENDRIL.get()")
                            && client.contains("SculkTendrilRenderer::new"),
                    leg + ": el cliente no dibuja el zarcillo");
            assertTrue(client.contains("registerLayerDefinition(")
                            && client.contains("SculkTendrilModel.LAYER"),
                    leg + ": falta la capa del modelo, y sin ella el cliente revienta al hornear");

            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenTendrilDamage\""),
                    leg + ": falta la clave del dano del zarcillo");
            assertFalse(config.contains("wardenClawDamage"),
                    leg + ": quedo la clave vieja del barrido de garra, que ya nadie lee");
        }
    }

    @Test
    @DisplayName("**el modelo y la textura del zarcillo existen y el ataque llega a veinte bloques**")
    void theModelAndTheReachAreThere() {
        Path texture = Path.of("src", "main", "resources", "assets", "cortescombat", "textures",
                "entity", "sculk_tendril.png");
        assertTrue(Files.exists(texture), "falta la textura del zarcillo");

        String model = source(ROOT.resolve("client/SculkTendrilModel.java"));
        assertTrue(model.contains("LayerDefinition.create(mesh, 64, 64)"),
                "la textura es de 64x64 y el modelo no la declara asi");
        assertTrue(model.contains("texOffs(32, 0)") && model.contains("texOffs(32, 9)")
                        && model.contains("texOffs(0, 32)"),
                "el modelo perdio alguno de los tramos del export");
        // **Un pico que sube y se sacude, no una cruz colgando.** (o_o)
        assertTrue(model.contains("-(1.0F - grow) * HEIGHT"),
                "el brote no emerge desde abajo: quedo flotando sobre el piso");
        assertTrue(model.contains("PartPose.offset(0.0F, 0.0F, 0.0F)"),
                "la base del modelo no esta en el piso");
        assertTrue(model.contains("shake") && model.contains("zRot"),
                "el zarcillo quedo quieto: no se sacude");
        // Un 25 % mas grande desde los pies. (o_o)
        String renderer = source(ROOT.resolve("client/SculkTendrilRenderer.java"));
        assertTrue(renderer.contains("SIZE = 1.94F") && renderer.contains("pose.scale(SIZE, SIZE, SIZE)"),
                "el zarcillo no crecio");

        // El alcance es LECTURA y vive en la tabla del ataque. (o_o)
        assertTrue(WardenAttack.SCULK_TENDRILS.maxBlocks() >= 30.0D,
                "los zarcillos tienen que llegar mucho mas lejos que los colmillos viejos");
        assertTrue(WardenAttack.SCULK_TENDRILS.nearWeight() >= 5,
                "los zarcillos tienen que ser de los ataques mas comunes del kit");
        assertTrue(WardenAttack.SCULK_TENDRILS.aimLagTicks() > 0,
                "los zarcillos apuntan al presente: se perdio la punteria con retraso");
        assertTrue(WardenTuning.DESIGN.tendrilDamage() > 0.0F,
                "el zarcillo no cobra nada");
    }
}
