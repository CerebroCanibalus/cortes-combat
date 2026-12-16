package com.cortes.combat.effect;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El Desfase Astral acumula el bono y lo cobra al apagarse en capas que colapsan, y la marca se ve
 * en el cuerpo. (o_o)
 *
 * <p><b>Las dos mitades son mudas si se rompen.</b> Un evento de dano que reescribiera el golpe
 * en vez de acumular volveria a esconder el bono en la armadura; una marca que solo vive en el
 * HUD no la ve nadie mas; y un colapso sin evento de tick nunca entrega las capas. Por eso el
 * guard mira la forma de los dos cuerpos y las dos patas. (^_^)</p>
 */
class DesfaseAstralWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest
    @CsvSource({
            "src/main/java, LivingDamageEvent.Pre, getNewDamage, setNewDamage, EntityTickEvent.Pre",
            "src/v120/java, LivingDamageEvent, getAmount, setAmount, LivingTickEvent",
    })
    @DisplayName("el bono se acumula tras armadura y se cobra al final, no en el golpe")
    void theBonusIsDeferredAndPaidAtTheEnd(String leg, String event, String getter,
                                          String setter, String tickEvent) {
        String handler = source(Path.of(leg, "com", "cortes", "combat", "effect",
                "DesfaseAstralHandler.java"));
        assertTrue(handler.contains(event),
                leg + ": el handler no escucha " + event + " (el bono se diluye en la armadura)");
        assertTrue(handler.contains(getter),
                leg + ": el handler no lee el dano final del evento");
        assertFalse(handler.contains(setter),
                leg + ": el handler reescribe el golpe en el acto en vez de acumularlo y cobrarlo al final");
        assertTrue(handler.contains("AstralRules.collapseLayers"),
                leg + ": los niveles del colapso no salen de AstralRules");
        assertTrue(handler.contains("release()"),
                leg + ": el handler no libera la deuda cuando el efecto se apaga");
        assertTrue(handler.contains("state.hit()") && handler.contains("state.tick()"),
                leg + ": las capas no se entregan en sucesion");
        assertTrue(handler.contains(tickEvent),
                leg + ": falta el evento de tick que entrega las capas (necesita " + tickEvent + ")");
    }

    @ParameterizedTest
    @CsvSource({
            "src/main/java",
            "src/v120/java",
    })
    @DisplayName("la marca visible se tickea en el cliente y se ve desde el nivel uno")
    void theMarkIsDrawnOnTheBody(String leg) {
        String tasks = source(Path.of(leg, "com", "cortes", "combat", "client", "ClientTasks.java"));
        assertTrue(tasks.contains("DesfaseAura.tick("),
                leg + ": el cliente no pregunta por la marca del Desfase");
        String aura = source(Path.of(leg, "com", "cortes", "combat", "client",
                "DesfaseAura.java"));
        assertTrue(aura.contains("ClientDesfase.has(") && aura.contains("ClientDesfase.level("),
                leg + ": la marca no lee el espejo del cliente (un mob no tiene activeEffects)");
        assertTrue(aura.contains("COLIMADOR_SPARK"),
                leg + ": la marca no usa el pixel astral del haz");
        assertTrue(aura.contains("1 + level_ * 2"),
                leg + ": la marca vuelve a tirar un solo pixel en nivel uno y no se ve");
        assertTrue(aura.contains("END_ROD"),
                leg + ": la marca no crece con el nivel (falta el End Rod)");
    }

    @Test
    @DisplayName("el nivel del Desfase viaja al cliente por un espejo y el cliente lo limpia")
    void theVisualIsSyncedToTheClients() {
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String handler = source(Path.of(leg, "com", "cortes", "combat", "effect",
                    "DesfaseAstralHandler.java"));
            assertTrue(handler.contains("syncVisual(living)"),
                    leg + ": el handler no sincroniza el nivel del Desfase al cliente");
            assertTrue(handler.contains("new DesfaseSyncPayload(")
                            && handler.contains("CombatPackets.sendToPlayersTrackingEntity("),
                    leg + ": el nivel no se manda a los que ven el cuerpo");
            String tasks = source(Path.of(leg, "com", "cortes", "combat", "client",
                    "ClientTasks.java"));
            assertTrue(tasks.contains("ClientDesfase.tick("),
                    leg + ": el cliente no corre el reloj del espejo del Desfase");
        }
        String client = source(Path.of("src", "main", "java", "com", "cortes", "combat",
                "client", "ClientDesfase.java"));
        assertTrue(client.contains("accept(") && client.contains("level(Entity"),
                "ClientDesfase no guarda ni reparte el nivel");
        String cleanup = source(Path.of("src", "main", "java", "com", "cortes", "combat",
                "client", "ClientWorldCleanup.java"));
        assertTrue(cleanup.contains("ClientDesfase.clear()"),
                "el espejo no se limpia al cambiar de mundo: las ids se reusan");
        String mainNet = source(Path.of("src", "main", "java", "com", "cortes", "combat", "net",
                "ModNetworking.java"));
        assertTrue(mainNet.contains("DesfaseSyncPayload.TYPE")
                        && mainNet.contains("ClientDesfase.accept("),
                "1.21.1: el payload del espejo no esta registrado o no llega a ClientDesfase");
        String oldNet = source(Path.of("src", "v120", "java", "com", "cortes", "combat", "net",
                "ModNetworking.java"));
        assertTrue(oldNet.contains("DesfaseSyncPayload.class")
                        && oldNet.contains("ClientDesfase.accept("),
                "1.20.1: el payload del espejo no esta registrado al final del canal");
    }

    @Test
    @DisplayName("la marca suena, el colapso estalla y el archivo esta declarado en sounds.json")
    void theMarkIsHeard() {
        String colimador = source(MAIN.resolve("special/Colimador.java"));
        assertTrue(colimador.contains("cortescombat:desfase_mark"),
                "applyDesfase no reproduce la marca de primer contacto o de nivel maximo");
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String handler = source(Path.of(leg, "com", "cortes", "combat", "effect",
                    "DesfaseAstralHandler.java"));
            assertTrue(handler.contains("cortescombat:desfase_mark"),
                    leg + ": el colapso de las capas no suena");
            assertTrue(handler.contains("COLIMADOR_SPARK") && handler.contains("END_ROD"),
                    leg + ": el colapso de las capas no estalla en pixeles");
        }
        String json;
        try {
            json = Files.readString(Path.of("src", "main", "resources", "assets", "cortescombat",
                    "sounds.json"));
        } catch (Exception broken) {
            throw new AssertionError("sounds.json unreadable", broken);
        }
        assertTrue(json.contains("\"desfase_mark\""),
                "sounds.json no declara desfase_mark: la marca seria silencio");
        assertTrue(Files.exists(Path.of("src", "main", "resources", "assets", "cortescombat",
                        "sounds", "weapons", "desfase_mark.ogg")),
                "falta el ogg de la marca");
    }
}
