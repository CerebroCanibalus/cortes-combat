package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El grito de la horda y el agotamiento que paga: dos piezas que se rompen en silencio. (o_o)
 *
 * <p><b>Ninguna tira un error.</b> Si el Warden camina mientras grita, el aviso se muda de lugar y
 * la ventana de castigo tambien; si la ceguera vuelve al eco, el grito se queda sin su mitad de
 * miedo; si el agotamiento no se engancha, el jefe grita, invoca y sigue pegando como si nada. Por
 * eso cada una tiene su guard sobre el codigo, y el clip tiene la duracion en un numero. (o_o)</p>
 */
class WardenHordeWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**el grito clava al jefe, aturde a los de al lado y se lleva la ceguera**")
    void theShoutIsImmobileAndStuns() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));

        assertTrue(attacks.contains("getNavigation().stop()")
                        && attacks.contains("HORDE_STUN_SLOWNESS"),
                "el grito no inmoviliza al Warden: el aviso se iria caminando");
        assertTrue(attacks.contains("SoundEvents.SCULK_SHRIEKER_SHRIEK")
                        && attacks.contains("SoundEvents.WARDEN_ROAR"),
                "el grito perdio el shrieker de sculk o el rugido de vanilla");
        assertTrue(attacks.contains("0.55F") && attacks.contains("1.25F"),
                "las dos capas del grito se quedaron sin tono: la gravedad es la mitad del miedo");
        assertTrue(attacks.contains("MobEffects.CONFUSION")
                        && attacks.contains("MobEffects.MOVEMENT_SLOWDOWN")
                        && attacks.contains("tuning.hordeDamage()"),
                "el grito no aturde o no cobra su dano");
        assertTrue(attacks.contains("MobEffects.BLINDNESS")
                        && attacks.contains("applyDarknessAround("),
                "la ceguera no esta en la horda (volvio al eco o se perdio)");
        assertTrue(attacks.contains("HORDE_SPAWNS"),
                "el grito no trae mas infestados que una camada normal");
        assertTrue(attacks.contains("WardenAnimationIds.HORDE_CALL"),
                "el grito no manda su clip a la libreria de animaciones");

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("hordeCall()") && animations.contains("exhausted()"),
                "faltan las definiciones del grito o del agotamiento");
        assertTrue(animations.contains("withLength(1.0F)") && animations.contains("withLength(5.0F)"),
                "el grito es de un segundo y el agotamiento de cinco: los clips perdieron su largo");
        assertTrue(animations.contains("EntityAnimationClips.register(WardenAnimationIds.HORDE_CALL")
                        && animations.contains("EntityAnimationClips.register(WardenAnimationIds.EXHAUSTED"),
                "los clips nuevos no se registran en el arranque del cliente");
    }

    @Test
    @DisplayName("**el agotamiento del grito esta cableado en el motor y en las dos patas**")
    void theExhaustionIsWiredOnBothLegs() {
        String engine = source(ROOT.resolve("warden/WardenEngine.java"));
        assertTrue(engine.contains("WardenAttacks.exhaust(")
                        && engine.contains("withExposed(tuning.hordeExhaustTicks())"),
                "el grito no deja al Warden expuesto: sigue atacando y no paga nada");
        assertTrue(engine.contains("attack == WardenAttack.HORDE_CALL"),
                "el agotamiento no esta atado al grito sino a cualquier ataque");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenHordeDamage\"")
                            && config.contains("\"wardenHordeExhaustTicks\""),
                    leg + ": faltan las claves del grito de la horda");
        }
        // El tuning es compartido: una sola copia y los dos numeros adentro. (o_o)
        String tuning = source(ROOT.resolve("warden/WardenTuning.java"));
        assertTrue(tuning.contains("hordeDamage") && tuning.contains("hordeExhaustTicks"),
                "el tuning no lleva los dos numeros del grito");
        assertTrue(WardenTuning.DESIGN.hordeExhaustTicks() > 0,
                "el agotamiento de diseno es cero: el grito no tiene contra");
        assertTrue(WardenTuning.DESIGN.hordeDamage() > 0.0F,
                "el grito no cobra nada a los de al lado");
    }

    @Test
    @DisplayName("**el grito avisa su area con una esfera de particulas y ahora es mas comun**")
    void theShoutShowsItsAreaBeforeItHits() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        // **El unico ataque cuya area no se ve de otra forma.** Sin la esfera, el jugador no tiene
        // con que medir si el borde de los cinco bloques lo alcanza. (o_o)
        assertTrue(attacks.contains("hordeSphere("),
                "el grito no dibuja su area: la ventana de esquiva es invisible");
        assertTrue(attacks.contains("if (attack == WardenAttack.HORDE_CALL)"),
                "la esfera no esta atada al aviso del grito");
        assertTrue(attacks.contains("Math.acos(1.0D - 2.0D * t)"),
                "la esfera no es una cascara: los puntos no estan repartidos en la superficie");
        assertTrue(attacks.contains("Math.max(1.0D, 1.3D - 0.36D * progress)"),
                "la esfera no se cierra sobre el borde real del area");
        // **Y mas comun**: peso doble y quince segundos en vez de veinte. (o_o)
        assertTrue(WardenAttack.HORDE_CALL.nearWeight() >= 2,
                "el grito no es mas comun que antes");
        assertTrue(WardenAttack.HORDE_CALL.cooldownTicks() <= 300,
                "el grito sigue enfriando como una habilidad rara");
    }
}
