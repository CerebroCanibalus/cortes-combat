package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El vomito: el gob que vuela, envenena y siembra zarcillos. (o_o)
 *
 * <p><b>Se rompe en silencio en cuatro formas.</b> Si el ataque dejara de inmovilizar, el aviso se
 * iria caminando; si el arco no compensara la gravedad, el gob caeria corto siempre; si el veneno
 * perdiera el amplificador, el area no castigaria; y si el tipo no estuviera registrado, el
 * {@code create} devuelve {@code null} y no pasa nada visible. Cada pieza tiene su guard. (o_o)</p>
 */
class WardenVomitWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**el eco se fue: el vomito se planta, apunta al punto viejo y escupe un gob**")
    void theVomitReplacedTheEcho() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        String table = source(ROOT.resolve("warden/WardenAttack.java"));

        assertFalse(attacks.contains("BLINDING_ECHO") || table.contains("BLINDING_ECHO"),
                "quedo el eco cegador: la fase 6 lo reemplaza por el vomito");
        assertTrue(table.contains("SCULK_VOMIT"), "no existe el ataque del vomito");
        assertTrue(attacks.contains("case SCULK_VOMIT ->"), "el ataque no esta cableado");
        assertTrue(attacks.contains("WardenAnimationIds.VOMIT"),
                "el aviso del vomito no manda su clip");
        assertTrue(attacks.contains("gob.spit(chest(warden), aim)")
                        && attacks.contains("ModEntities.SCULK_GOB.get()"),
                "el vomito no escupe el gob, o no sale del pecho del Warden");
        assertTrue(attacks.contains("lagged(target, WardenAttack.SCULK_VOMIT, true)"),
                "el gob no apunta a la posicion vieja: seria imposible de esquivar");

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("vomit()")
                        && animations.contains("EntityAnimationClips.register(WardenAnimationIds.VOMIT"),
                "falta el clip del vomito o no se registra");
    }

    @Test
    @DisplayName("**el gob vuela con arco, envenena en area y siembra el caos, en las dos patas**")
    void theGobFliesAndSowsChaos() {
        for (String leg : new String[] { "main", "v120" }) {
            Path entity = Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkGob.java");
            assertTrue(Files.exists(entity), leg + ": falta la entidad del gob");
            String gob = source(entity);
            assertTrue(gob.contains("defineSynchedData"),
                    leg + ": la entidad no cubre la firma de datos sincronizados de su pata");
            assertTrue(gob.contains("0.5D * GRAVITY * FLIGHT_TICKS"),
                    leg + ": el arco no compensa la gravedad y el gob cae corto");
            assertTrue(gob.contains("MobEffects.POISON") && gob.contains("POISON_TICKS = 60")
                            && gob.contains("POISON_AMPLIFIER = 1"),
                    leg + ": el impacto no deja veneno II de tres segundos");
            assertTrue(gob.contains("POISON_RADIUS = 3.0D"),
                    leg + ": el veneno perdio el area de tres bloques");
            assertTrue(gob.contains("CHAOS_TENDRILS") && gob.contains("SCULK_TENDRIL.get()"),
                    leg + ": el impacto no siembra el patron caotico de zarcillos");
            assertTrue(gob.contains("ClipContext") && gob.contains("getEntitiesOfClass("),
                    leg + ": el gob no mira paredes ni cuerpos en el camino");

            String registry = source(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "registry", "ModEntities.java"));
            assertTrue(registry.contains("sculk_gob") && registry.contains("SculkGob::new"),
                    leg + ": el tipo del gob no esta registrado");

            String client = source(Path.of("src", leg, "java", "com", "cortes", "combat", "client",
                    "CortesCombatClient.java"));
            assertTrue(client.contains("SCULK_GOB.get()") && client.contains("SculkGobRenderer::new"),
                    leg + ": el cliente no dibuja el gob");
            assertTrue(client.contains("SculkGobModel.LAYER"),
                    leg + ": falta la capa del modelo del gob");
        }
        String build = source(Path.of("build.gradle"));
        assertTrue(build.contains("com/cortes/combat/warden/SculkGob.java"),
                "la pata 1.20.1 no reemplaza el gob: el gemelo choca");
        String model = source(ROOT.resolve("client/SculkGobModel.java"));
        assertTrue(model.contains("lump_a") && model.contains("lump_h"),
                "el modelo del gob perdio la amalgama: es un cubo pelado");
    }

    @Test
    @DisplayName("**el aviso dibuja el arco y el charco, el gob va recto y la rafaga escala**")
    void theVomitTelegraphsWhereItLands() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));
        String table = source(ROOT.resolve("warden/WardenAttack.java"));

        // **Mas comun y con mas carga.** El aviso crecio a 26 ticks y el peso a 3/4. (o_o)
        assertTrue(table.contains("SCULK_VOMIT(0.33D, 3, 4, 26"),
                "el vomito no es mas comun o perdio el aviso largo");
        // **La punteria es de 0,08 s.** Lo mas cerca de eso con ticks enteros es 2. (o_o)
        assertTrue(table.contains("SCULK_VOMIT(0.33D, 3, 4, 26, 10, 20, 4.0D, 24.0D, 300, 2)"),
                "el vomito volvio a apuntar a un punto viejo de mas de un decimo");
        assertTrue(attacks.contains("plantFor(warden, attack.telegraphTicks() + 4, 6)"),
                "el Warden no se clava de verdad antes de escupir");

        // **El aviso.** La parabola con la MISMA cuenta del vuelo y el anillo del area real.
        assertTrue(attacks.contains("vomitPreview(") && attacks.contains("SculkGob.pathPoint("),
                "el aviso no dibuja el arco que va a seguir el gob");
        assertTrue(attacks.contains("SculkGob.poisonRadius()"),
                "el anillo del charco no usa el radio real del veneno");

        for (String leg : new String[] { "main", "v120" }) {
            String gob = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkGob.java"));
            // **Ya no corrige en vuelo.** El playtest lo reporto como "sigue al jugador": el gob
            // va al punto congelado y la esquiva es moverse. (o_o)
            assertFalse(gob.contains("HOMING") || gob.contains("aimBody("),
                    leg + ": el gob volvio a teledirigirse");
            assertTrue(gob.contains("Vec3 to = from.add(motion)"),
                    leg + ": el vuelo no es una recta desde el disparo");
            assertTrue(gob.contains("public static Vec3 pathPoint(")
                            && gob.contains("public static double poisonRadius()"),
                    leg + ": falta el punto del arco o el radio para el aviso");
            assertTrue(gob.contains("ShakeKind.EXPLOSION"),
                    leg + ": el impacto no tiene sacudon");
        }
        assertFalse(attacks.contains("gob.setAim(target)"),
                "el disparo volvio a perseguir al jugador");

        // **La rafaga.** Cuatro gobs como maximo, uno cada 0,1 s, y la tabla decide el volumen.
        assertTrue(attacks.contains("VOMIT_SHOTS_MAX = 4") && attacks.contains("VOMIT_STAGGER = 2"),
                "la rafaga perdio el tope o el ritmo");
        assertTrue(attacks.contains("case SCULK_VOMIT -> vomitVolley("),
                "la rafaga no esta cableada en el tramo activo");
        assertTrue(attacks.contains("WardenRules.volleyCount(health(warden), 1, VOMIT_SHOTS_MAX"),
                "la cantidad de gobs no escala con la vida");
        assertTrue(attacks.contains("lagged(target, WardenAttack.SCULK_VOMIT, true)"),
                "cada gob tiene que apuntar a la posicion vieja de SU disparo");

        // **Un solo golpe por explosion, y mas alto.** El impacto dejo de resetear la
        // invulnerabilidad (la gracia de vanilla corta la rafaga) y los siete brotes del charco
        // pasaron a dano cero: el playtest lo midio como "danos por varios ticks sin cooldown".
        assertTrue(attacks.contains("tuning.vomitDamage()"),
                "el gob no cobra su propio dano de impacto");
        for (String leg : new String[] { "main", "v120" }) {
            String gob = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkGob.java"));
            assertFalse(gob.contains("victim.invulnerableTime = 0"),
                    leg + ": el impacto vuelve a resetear la invulnerabilidad y la rafaga apila");
            assertTrue(gob.contains("tendril.setDamage(0.0F)"),
                    leg + ": los brotes del charco volvieron a cobrar ademas del impacto");
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenVomitDamage\", 11.7D"),
                    leg + ": falta la clave del dano del gob (11,7)");
        }

        String animations = source(ROOT.resolve("client/WardenAnimations.java"));
        assertTrue(animations.contains("withLength(1.3F)"),
                "el clip del vomito no duro lo que el aviso");
        assertTrue(animations.contains("Targets.POSITION") && animations.contains("posVec("),
                "la arcada no tiene el envion del cuerpo: es solo la cabeza girando");
    }

    @Test
    @DisplayName("**el gob se ve y se oye mientras vuela**, y el escupitajo tiene voz propia")
    void theGobIsVisibleAndAudibleInFlight() {
        String attacks = source(ROOT.resolve("warden/WardenAttacks.java"));

        // **El disparo.** La arcada custom a 2,0 y el gemido debajo: el playtest lo reporto como
        // "casi no tiene sonido", y el rugido que habia era el de la embestida. (o_o)
        assertTrue(attacks.contains("ModSounds.SCULK_SPIT"),
                "el escupitajo volvio a sonar con un rugido prestado");
        assertTrue(attacks.contains("CombatSounds.event(ModSounds.SCULK_SPIT)"),
                "el nombre del escupitajo no se resuelve a un evento");
        assertTrue(attacks.contains("2.0F, 0.9F"),
                "la arcada perdio el volumen: el disparo es el unico aviso de que el gob salio");

        for (String leg : new String[] { "main", "v120" }) {
            String gob = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "SculkGob.java"));
            // **El rastro.** Polvo de sculk con color propio, en cada tick y pegado al cuerpo. (o_o)
            assertTrue(gob.contains("DustParticleOptions") && gob.contains("DUST"),
                    leg + ": el vuelo no deja el polvo de sculk con color");
            assertTrue(gob.contains("sendParticles(DUST"),
                    leg + ": el polvo existe pero no se manda");
            // **El sonido del vuelo.** La cola de aire propia y el chasquido de vanilla como grano.
            assertTrue(gob.contains("ModSounds.SCULK_GOB_FLY"),
                    leg + ": el gob cruza el aire sin su sonido propio");
            assertTrue(gob.contains("ModSounds.SCULK_GOB_IMPACT"),
                    leg + ": el impacto perdio el golpe mojado");
            assertTrue(gob.contains("SoundEvents.SCULK_CLICKING"),
                    leg + ": el grano del material se fue con el sonido viejo");
            assertTrue(gob.contains("sendParticles(DUST, at.x"),
                    leg + ": el impacto no levanta el polvo del charco");
        }
    }
}
