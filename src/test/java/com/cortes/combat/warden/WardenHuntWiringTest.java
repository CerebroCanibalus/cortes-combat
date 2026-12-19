package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las cuatro piezas de la ronda del castigo: penetracion, melee basico, jefe visible y salida de la
 * tierra. (o_o)
 *
 * <p><b>Tres de las cuatro no pueden fallar con un error.</b> Si la penetracion no se engancha, el
 * golpe pega de menos y nadie lo nota; si el melee de vanilla sigue vivo, no hay error, hay dos
 * danos; si la barra no se muestra, la pelea funciona igual. Por eso cada una tiene su guard sobre
 * el codigo, y la cuenta de la penetracion un test puro. (o_o)</p>
 */
class WardenHuntWiringTest {

    private static final Path ENGINE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenEngine.java");
    private static final Path ATTACKS = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenAttacks.java");
    private static final Path DAMAGE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenDamage.java");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest(name = "dano {0}, queda {1}, penetracion {2} -> {3}")
    @CsvSource({
            "10.0, 6.0, 0.0, 6.0",
            "10.0, 6.0, 0.3, 7.2",
            "10.0, 6.0, 0.8, 9.2",
            "10.0, 10.0, 0.3, 10.0",
            "10.0, 6.0, 1.0, 10.0",
    })
    @DisplayName("**ignorar una fraccion de lo absorbido es exacto**, no una aproximacion")
    void thePenetrationMathIsExact(float damage, float remaining, float penetration,
                                   float expected) {
        assertEquals(expected, WardenDamage.afterPenetration(damage, remaining, penetration),
                1.0E-4F);
    }

    @Test
    @DisplayName("**la penetracion del 30 y el 80 esta cableada en las dos patas**")
    void thePenetrationIsWiredOnBothLegs() {
        String damage = source(DAMAGE);
        String attacks = source(ATTACKS);
        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenDamagePenetrationMixin.java"));

        assertTrue(damage.contains("source.is(ModDamageTypes.WARDEN_MAUL)"),
                "el golpe basico no se distingue de las habilidades");
        assertTrue(damage.contains("instanceof Warden"),
                "las habilidades del Warden no se reconocen por el causante");
        assertTrue(mixin.contains("getDamageAfterArmorAbsorb")
                        && mixin.contains("getDamageAfterMagicAbsorb"),
                "el mixin no toca las dos absorciones (armadura y resistencia)");
        assertTrue(attacks.contains("ModDamageTypes.wardenMaul(")
                        && attacks.contains("tuning.meleeDamage()"),
                "el golpe basico no usa su tipo de dano o su dano");
        assertTrue(Files.exists(Path.of("src", "main", "resources", "data", "cortescombat",
                "damage_type", "warden_maul.json")),
                "falta el JSON del tipo de dano del golpe basico");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("WardenDamagePenetrationMixin"),
                    leg + ": el mixin de penetracion no esta en la lista");
            String types = source(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "registry", "ModDamageTypes.java"));
            assertTrue(types.contains("wardenMaul(") && types.contains("WARDEN_MAUL"),
                    leg + ": el tipo del golpe basico no existe en esa pata");
            String server = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            for (String key : new String[] { "wardenAbilityArmorPenetration",
                    "wardenMeleeArmorPenetration", "wardenMeleeDamage", "wardenMeleeCooldownTicks" }) {
                assertTrue(server.contains("\"" + key + "\""),
                        leg + ": falta la clave " + key + " en el TOML");
            }
        }
    }

    @Test
    @DisplayName("**el melee de vanilla esta apagado y el basico de 13,44 lo reemplaza sin fantasmas**")
    void theVanillaMeleeIsGoneAndTheMaulReplacesIt() {
        String mixin = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "WardenNoVanillaMeleeMixin.java"));
        String attacks = source(ATTACKS);
        String engine = source(ENGINE);
        String phase = source(Path.of("src", "main", "java", "com", "cortes", "combat", "warden",
                "WardenPhase.java"));

        assertTrue(mixin.contains("doHurtTarget") && mixin.contains("instanceof Warden"),
                "el mixin no cancela el golpe de vanilla del Warden");
        // **Y la puerta del alcance tambien.** Sin esto el swing de `MeleeAttack` sale aunque el
        // dano este cancelado: el golpe fantasma. (o_o)
        assertTrue(mixin.contains("isWithinMeleeAttackRange") && mixin.contains("boss()"),
                "el swing de vanilla puede salir fuera del alcance del golpe basico");
        assertTrue(engine.contains("WardenAttacks.maul(") && engine.contains("MAUL_REACH")
                        && engine.contains("meleeCooldownTicks"),
                "el motor no pega el golpe basico con su alcance y su reloj");
        // **+10 % de alcance y +20 % de dano**, y el cuerpo solo se mueve si el golpe entro. (o_o)
        assertTrue(attacks.contains("MAUL_REACH = 3.3D"),
                "el golpe basico no gano el 10 % de alcance");
        int maulStart = attacks.indexOf("public static void maul(");
        String maul = attacks.substring(maulStart,
                attacks.indexOf("private static boolean tendrilsTick", maulStart));
        assertTrue(maul.contains("boolean landed = target.hurt(")
                        && maul.indexOf("boolean landed") < maul.indexOf("warden.swing("),
                "el brazo se mueve antes del golpe: eso es un golpe fantasma");
        assertTrue(maul.contains("broadcastEntityEvent(warden, (byte) 4)"),
                "el golpe basico no arranca la animacion propia del Warden");
        assertTrue(phase.contains("meleeCooldown") && phase.contains("optionalFieldOf(\"melee\""),
                "el reloj del golpe basico no vive en el estado o no viaja en el codec");
        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "resources", "cortescombat.mixins.json"));
            assertTrue(config.contains("WardenNoVanillaMeleeMixin"),
                    leg + ": el mixin del melee de vanilla no esta en la lista");
            String server = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(server.contains("\"wardenMeleeDamage\", 28.44D"),
                    leg + ": el dano del golpe basico no es 28,44");
        }
    }

    @Test
    @DisplayName("**la barra de jefe, la huida y la salida de la tierra estan cableadas**")
    void theBossBarFlightAndRiseAreWired() {
        String engine = source(ENGINE);
        String bossBar = source(Path.of("src", "main", "java", "com", "cortes", "combat", "warden",
                "WardenBossBar.java"));
        String horde = source(Path.of("src", "main", "java", "com", "cortes", "combat", "warden",
                "WardenHorde.java"));
        String render = source(Path.of("src", "main", "java", "com", "cortes", "combat", "mixin",
                "LivingEntityRenderMixin.java"));
        String build = source(Path.of("build.gradle"));

        assertTrue(bossBar.contains("ServerBossEvent") && bossBar.contains("BossBarColor.PURPLE"),
                "la barra de jefe no usa una ServerBossEvent violeta");
        assertTrue(engine.contains("WardenBossBar.show(") && engine.contains("WardenBossBar.hide("),
                "el motor no abre o no cierra la barra");
        assertTrue(engine.contains("scareTheLiving(") && engine.contains("tuning.fleeRadius()"),
                "los mobs no infestados no huyen del Warden");
        assertTrue(horde.contains("WardenEmergePayload") && horde.contains("setRiseUntil("),
                "la conversion o la invocacion no avisan la salida de la tierra");
        assertTrue(engine.contains("WardenStore.riseUntil("),
                "el servidor no congela al infestado mientras sale");
        assertTrue(render.contains("ClientEmerging.offset("),
                "el renderer no dibuja la salida de la tierra");
        assertTrue(build.contains("com/cortes/combat/net/WardenEmergePayload.java"),
                "la pata 1.20.1 no excluye el payload de salida: el gemelo choca o falta");

        for (String leg : new String[] { "main", "v120" }) {
            String events = source(Path.of("src", leg, "java", "com", "cortes", "combat", "warden",
                    "WardenEvents.java"));
            assertTrue(events.contains("WardenBossBar.addPlayer(") && events.contains("WardenBossBar.hide(")
                            && events.contains("WardenBossBar.clearAll("),
                    leg + ": la barra no se agrega al entrar, ni se quita al morir o al parar");
            String net = source(Path.of("src", leg, "java", "com", "cortes", "combat", "net",
                    "ModNetworking.java"));
            assertTrue(net.contains("WardenEmergePayload") && net.contains("handleWardenEmerge"),
                    leg + ": el payload de salida no esta registrado o no tiene handler");
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenFleeRadius\"") && config.contains("\"wardenFleeInterval\""),
                    leg + ": faltan las claves de la huida");
        }
    }

    @Test
    @DisplayName("**la ola del pisoton: carga visible, frente que crece y salto que esquiva**")
    void theStompIsAWaveThatCanBeSkipped() {
        String attacks = source(ATTACKS);

        assertTrue(attacks.contains("Pose.ROARING") && attacks.contains("attack.telegraphTicks()"),
                "la carga no usa la pose de rugido durante el aviso");
        assertTrue(attacks.contains("broadcastEntityEvent(warden, (byte) 4)"),
                "el golpe no remata con la animacion de ataque");
        assertTrue(attacks.contains("stompWave(") && attacks.contains("attack.activeTicks()"),
                "el dano del pisoton no se reparte por el frente de la ola");
        assertTrue(attacks.contains("!victim.onGround() && !victim.isInWater()"),
                "la ola no deja esquivarla saltando: sin onGround el salto no libra");
        assertTrue(attacks.contains("inner > 0.0D && distance <= inner"),
                "la ola no respeta la banda: un cuerpo puede comerse el pisotazo varias veces");
        assertTrue(attacks.contains("mobAttack(warden)"),
                "la ola no sale como golpe de criatura: no la comen la guardia ni el parry");
        // **Levanta mas en vertical** y cobra un 10 % mas: la ola es presion. (o_o)
        assertTrue(attacks.contains("0.165D + 0.605D * falloff"),
                "la ola volvio a deslizar en vez de levantar");
        assertEquals(8.58F, WardenTuning.DESIGN.stompDamage(), 1.0E-4F,
                "el dano de la ola no subio el 10 %");
        assertEquals(13.0D, WardenAttack.SEISMIC_STOMP.maxBlocks(), 1.0E-6D,
                "el radio de la ola y la ventana de enganche tienen que ser el mismo numero");
    }
}
