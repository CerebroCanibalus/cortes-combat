package com.cortes.combat.item;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La ronda de compatibilidad automatica, afirmada donde vive: el hook del tier en
 * {@code WeaponStats}, el generador colgado de {@code ServerStartedEvent} en las dos patas, y
 * el nerfeo de la daga como un solo numero.
 *
 * <p><b>Las tres afirmaciones son de fuente y por una razon</b>: los tres call sites tocan
 * clases de Minecraft que no estan en el classpath de test (el atributo del item, el
 * {@code ServerStartedEvent}, el registro de items), asi que el valor puro se testea en
 * {@code AutoProfileTest} y la puerta se afirma leyendo el codigo sin comentarios -- el
 * patron ya pagado tres veces en este proyecto. (⌒‿⌒)</p>
 */
class AutoCompatWiringTest {

    private static final Path WEAPON_STATS = Path.of("src", "main", "java", "com", "cortes",
            "combat", "attack", "WeaponStats.java");
    private static final Path MAIN_PLATFORM = Path.of("src", "main", "java", "com", "cortes",
            "combat", "platform", "ModPlatform.java");
    private static final Path V120_PLATFORM = Path.of("src", "v120", "java", "com", "cortes",
            "combat", "platform", "ModPlatform.java");
    private static final Path FAMILY = Path.of("src", "main", "java", "com", "cortes", "combat",
            "item", "WeaponFamily.java");

    @Test
    @DisplayName("the tier scales the charge of a foreign weapon, and only what the molde said")
    void theTierHookScalesOnlyTheMolde() {
        String body = methodBody(WEAPON_STATS, "public static WeaponStats of(");
        assertTrue(body.contains("AutoProfile.tieredChargeTicks("),
                WEAPON_STATS + " lost the tier ticks: a diamond spear and a wooden one would "
                        + "charge in the same 25 ticks again");
        assertTrue(body.contains("AutoProfile.tieredChargeBonus("),
                WEAPON_STATS + " lost the tier bonus: the whole 'mejores o peores stats' is "
                        + "the two charge numbers");
        assertTrue(body.contains("AutoProfile.isForeign("),
                WEAPON_STATS + " stopped asking whose weapon it is: our own catalogue would "
                        + "get its authored charge scaled a second time");
        // El pack manda: el tier solo escala el campo que sigue viniendo del molde.
        assertTrue(body.contains("pack.chargeBonus() == null"),
                WEAPON_STATS + " no longer respects an explicit charge bonus from the YAML: the "
                        + "tier would double-scale a number the pack already decided");
        assertTrue(body.contains("pack.fullChargeTicks() == null"),
                WEAPON_STATS + " no longer respects explicit ticks from the YAML: same double "
                        + "scale, on the window");
    }

    @Test
    @DisplayName("the auto-generator runs on ServerStartedEvent, in both legs")
    void theGeneratorRunsWhereTheTagsAreBound() {
        for (Path platform : new Path[]{MAIN_PLATFORM, V120_PLATFORM}) {
            String body = methodBody(platform, "private static void autoPackGenerate(");
            assertTrue(body.contains("AutoPackGenerator.generate()"),
                    platform + " registers a handler that does not call the generator");
            assertTrue(body.contains("ServerStartedEvent"),
                    platform + " lost the ServerStartedEvent parameter: at any earlier event the "
                            + "sword tag answers false for every item");
            String whole = code(platform);
            assertTrue(whole.contains("ModPlatform::autoPackGenerate"),
                    platform + " never subscribes the generator to the game bus");
        }
    }

    @Test
    @DisplayName("the trident fights in both legs, by class and not by a 1.21.1 tag")
    void theTridentFightsInBothLegs() {
        // El reporte de arranque del server 1.20.1 lo canto: `Trident=NONE(NO PELEA)`.
        // `enchantable/trident` es un tag de 1.21.1 y en 1.20.1 no existe; `TridentItem` si,
        // en las dos patas. Y ahora importa el doble: las lanzas ajenas cabalgan este molde.
        String body = methodBody(WEAPON_STATS, "private static WeaponProfile deriveProfile(");
        assertTrue(body.contains("instanceof net.minecraft.world.item.TridentItem"),
                WEAPON_STATS + " lost the trident door: in 1.20.1 the tag does not exist and "
                        + "the weapon resolves NONE, which the startup report proved");
        assertTrue(body.contains("WeaponProfile.TRIDENT"),
                WEAPON_STATS + " asks the class and forgets the answer");
    }

    @Test
    @DisplayName("the dagger's family damage is one number, and it applies to every tier")
    void theDaggerNerfIsOneNumber() {
        // El dano por familia es el unico numero que TODOS los tiers comparten (el bono del
        // material, en CortesTier, se suma encima), asi que el -1.2 pedido por el dueno es
        // exactamente este. CortesTier NO se nombra aca: implementa Tier, que es de Minecraft,
        // y un test de JVM pelada no puede cargarlo -- la familia sola alcanza para afirmar
        // el nerfeo.
        // Retune 1.7.1b: +0.5 de dano de familia (1.0 -> 1.5). (o_o)
        assertEquals(1.5F, WeaponFamily.DAGA.attackDamage(), 1.0E-4F,
                "la daga se movio otra vez: el -1.2 historico la dejo en 0.4, la rebalanceada del "
                        + "2026-12-07 la subio a 1.0 y el retune 1.7.1b la dejo en 1.5; el unico "
                        + "lugar donde puede moverse es este");
    }

    @Test
    @DisplayName("no comment was taken for code: the guards read the files stripped")
    void theGuardsReadCodeAndNotProse() throws IOException {
        // Guard de la herramienta, no del juego: si el strip se rompe, los asserts de arriba
        // empiezan a leer javadoc y vuelven a morder su propia explicacion.
        String stripped = code(WEAPON_STATS);
        assertFalse(stripped.contains("/**"), "el strip dejo javadoc adentro");
        assertFalse(stripped.contains("// "), "el strip dejo comentarios de linea adentro");
        assertTrue(stripped.length() > 1000, "el archivo descascarado conserva el cuerpo");
    }

    @Test
    @DisplayName("the common tags are asked, in a deterministic order")
    void theCommonTagsAreAsked() {
        // El reporte "solo la mitad de Simply Swords": ese mod declara sus 167 armas en
        // #c:swords, no en #minecraft:swords. Y el orden importa porque c:tools/melee_weapon
        // incluye hachas y espadas juntas: preguntado antes, un hacha se vuelve espada.
        String code = code(WEAPON_STATS);
        assertTrue(code.contains("commonTag(\"c:swords\")"),
                WEAPON_STATS + " no pregunta el tag comun de espadas: Simply Swords entero "
                        + "depende de esa linea");
        assertTrue(code.contains("commonTag(\"forge:swords\")"),
                WEAPON_STATS + " no pregunta el nombre viejo del mismo tag (Forge 1.20.1)");
        assertTrue(code.contains("commonTag(\"c:tools/spear\")"),
                WEAPON_STATS + " no pregunta el tag comun de lanzas");
        assertTrue(code.contains("commonTag(\"c:tools/melee_weapon\")"),
                WEAPON_STATS + " no pregunta el tag ancho de melé");
        assertTrue(code.contains("VANILLA_TAGS = new LinkedHashMap<>()"),
                "**el mapa de tags se volvio un HashMap**: el orden de primera coincidencia deja "
                        + "de estar escrito, y el tag ancho de melé tiene que preguntarse ultimo");
        int broad = code.indexOf("commonTag(\"c:tools/melee_weapon\")");
        int swords = code.indexOf("commonTag(\"c:swords\")");
        assertTrue(broad > swords,
                "el tag ancho se pregunta antes que el de espadas: un hacha ajena se clasificaria "
                        + "como espada");
    }

    @Test
    @DisplayName("the generator classifies by stats instead of demanding a sword tag")
    void theGeneratorDoesNotDemandASwordTag() {
        String generator = code(Path.of("src", "main", "java", "com", "cortes", "combat",
                "weaponpack", "AutoPackGenerator.java"));
        assertTrue(generator.contains("AutoProfile.archetypeFromStats("),
                "el generador volvio a exigir tag o nombre: el pedido era clasificar por lo que "
                        + "el arma hace");
        assertTrue(generator.contains("AutoProfile.isToolLike("),
                "el generador perdio el veto de herramientas: una azada ajenas entraria como "
                        + "espada");
        assertTrue(generator.contains("AutoPackYaml.isCurrent("),
                "el generador perdio el marcador de version: una partida vieja no recibiria las "
                        + "reglas nuevas");
        assertFalse(methodBlock(generator, "public static void generate(").contains("ItemTags"),
                "el generador volvio a depender del tag de vanilla para CLASIFICAR: eso es lo "
                        + "que dejaba fuera a Simply Swords");
        // **El tag SI se usa, pero para otra cosa: el rebalance.**
        // El archivo automatico declara el dano, y un pack que declara un dano le gana a
        // nuestro rebalance: escribir el dano original le devolveria el punto a las espadas
        // ajenas. El numero que se escribe tiene que ser el que el juego va a usar.
        String rebalance = methodBlock(generator, "private static float rebalancedDamage(");
        assertTrue(rebalance.contains("ItemTags.SWORDS"),
                "el dano que se escribe no lleva el rebalance de las espadas");
        assertTrue(rebalance.contains("ItemTags.HOES"),
                "ni el de las azadas, que el nuestro sube");
    }

    /** The body of a method, from its brace to its closing one. */
    private static String methodBlock(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, "the method " + signature + " is not there");
        int open = source.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(start, i + 1);
                }
            }
        }
        throw new AssertionError("the method " + signature + " never closes");
    }

    private static String methodBody(Path file, String method) {
        String source = code(file);
        int start = source.indexOf(method);
        assertFalse(start < 0, file + " lost " + method);
        return source.substring(start);
    }

    /** El archivo sin comentarios de linea ni de bloque: lo que aserciona es codigo. */
    private static String code(Path file) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder out = new StringBuilder(source.length());
            boolean block = false;
            for (String line : source.split("\n", -1)) {
                StringBuilder kept = new StringBuilder();
                int i = 0;
                while (i < line.length()) {
                    if (block) {
                        int end = line.indexOf("*/", i);
                        if (end < 0) {
                            i = line.length();
                        } else {
                            block = false;
                            i = end + 2;
                        }
                    } else if (line.startsWith("/*", i)) {
                        block = true;
                        i += 2;
                    } else if (line.startsWith("//", i)) {
                        i = line.length();
                    } else {
                        kept.append(line.charAt(i));
                        i++;
                    }
                }
                out.append(kept).append('\n');
            }
            return out.toString();
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }
}
