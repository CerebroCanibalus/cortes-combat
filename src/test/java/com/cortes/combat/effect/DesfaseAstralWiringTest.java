package com.cortes.combat.effect;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El Desfase Astral aplica el bono despues de la armadura y se ve en el cuerpo marcado. (o_o)
 *
 * <p><b>Las dos mitades son mudas si se rompen.</b> Un evento de dano temprano multiplica el
 * golpe crudo y la armadura se come el bono sin un error en el log; una marca que solo vive en el
 * HUD del que la tiene no la ve nadie mas en el juego. Por eso el guard mira la forma de los dos
 * cuerpos y la pata 1.20.1 ademas del 1.21.1. (^_^)</p>
 */
class DesfaseAstralWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @ParameterizedTest
    @CsvSource({
            "src/main/java, LivingDamageEvent.Pre, getNewDamage, setNewDamage",
            "src/v120/java, LivingDamageEvent, getAmount, setAmount",
    })
    @DisplayName("el bono se aplica sobre el dano que ya paso armadura y resistencia")
    void theBonusLandsAfterTheArmour(String leg, String event, String getter, String setter) {
        String handler = source(Path.of(leg, "com", "cortes", "combat", "effect",
                "DesfaseAstralHandler.java"));
        assertTrue(handler.contains(event),
                leg + ": el handler no escucha " + event + " (el bono se diluye en la armadura)");
        assertTrue(handler.contains(getter) && handler.contains(setter),
                leg + ": el handler no lee/escribe el dano final del evento");
        assertTrue(handler.contains("AstralRules.damageMultiplier"),
                leg + ": el numero no sale de AstralRules");
    }

    @ParameterizedTest
    @CsvSource({
            "src/main/java",
            "src/v120/java",
    })
    @DisplayName("la marca visible se tickea en el cliente y tira los pixeles astrales")
    void theMarkIsDrawnOnTheBody(String leg) {
        String tasks = source(Path.of(leg, "com", "cortes", "combat", "client", "ClientTasks.java"));
        assertTrue(tasks.contains("DesfaseAura.tick("),
                leg + ": el cliente no pregunta por la marca del Desfase");
        String aura = source(Path.of(leg, "com", "cortes", "combat", "client",
                "DesfaseAura.java"));
        assertTrue(aura.contains("getEffect(ModEffects.desfaseAstral())"),
                leg + ": la marca no busca el efecto en los cuerpos");
        assertTrue(aura.contains("COLIMADOR_SPARK"),
                leg + ": la marca no usa el pixel astral del haz");
        assertTrue(aura.contains("END_ROD"),
                leg + ": la marca no crece con el nivel (falta el End Rod)");
    }

    @Test
    @DisplayName("la marca suena y el archivo esta declarado en sounds.json")
    void theMarkIsHeard() {
        String colimador = source(MAIN.resolve("special/Colimador.java"));
        assertTrue(colimador.contains("cortescombat:desfase_mark"),
                "applyDesfase no reproduce la marca de primer contacto o de nivel maximo");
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
