package com.cortes.combat.block;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El Residuo Astral se atraviesa, frena en camara lenta, reclama al cuerpo hundido con el
 * mensaje del Manyfold y escribe el libro con pluma que cae dentro. (o_o)
 */
class ResiduoManyfoldWiringTest {

    @ParameterizedTest
    @CsvSource({
            "src/main/java, WrittenBookContent",
            "src/v120/java, CompoundTag",
    })
    @DisplayName("el residuo es atravesable, frena, reclama en dos capas y convierte el libro")
    void theResidueIsTraversableSlowAndClaimsTheBody(String leg, String bookApi) {
        String block = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "block",
                "ResiduoAstralBlock.java"));
        assertTrue(block.contains("entity.makeStuckInBlock(state"),
                leg + ": el residuo no frena el movimiento dentro");
        assertTrue(block.contains("AstralRules.RESIDUE_SLOW_XZ")
                        && block.contains("AstralRules.RESIDUE_SLOW_Y"),
                leg + ": la camara lenta no sale de AstralRules");
        assertTrue(block.contains("fullySubmerged(level, living)"),
                leg + ": falta la reclamacion por cuerpo totalmente hundido");
        assertTrue(block.contains("ModDamageTypes.manyfold(living)"),
                leg + ": el manyfold no usa su tipo de dano");
        assertTrue(block.contains("AstralRules.MANYFOLD_DAMAGE"),
                leg + ": el dano del manyfold no sale de AstralRules");
        assertTrue(block.contains("Items.WRITABLE_BOOK") && block.contains("ManyfoldBook.pages()"),
                leg + ": el libro con pluma no se convierte en el libro del Manyfold");
        assertTrue(block.contains(bookApi),
                leg + ": el libro escrito no se arma con la API de la pata (" + bookApi + ")");
        assertFalse(block.contains("stepOn("),
                leg + ": quedo un stepOn que con collission apagada no se dispara");

        String blocks = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "registry",
                "ModBlocks.java"));
        assertTrue(blocks.contains(".noCollission()"),
                leg + ": ModBlocks no le quita la colision al residuo");
        String vision = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "client",
                "AstralVisionEffect.java"));
        assertTrue(vision.contains("player.blockPosition()"),
                leg + ": la vision astral no mira la celda que el cuerpo ocupa");
    }

    @Test
    @DisplayName("el tipo manyfold ignora armadura y escudo, y su mensaje esta en los dos idiomas")
    void theManyfoldTypeAndMessageAreDeclared() throws Exception {
        Path type = Path.of("src", "main", "resources", "data", "cortescombat", "damage_type",
                "manyfold.json");
        assertTrue(Files.isRegularFile(type), "falta " + type);
        String json = Files.readString(type);
        assertTrue(json.contains("\"message_id\": \"cortescombat.manyfold\""), json);
        assertTrue(json.contains("\"scaling\": \"never\""), json);
        for (String tag : new String[]{"bypasses_armor", "bypasses_shield"}) {
            String data = Files.readString(Path.of("src", "main", "resources", "data", "minecraft",
                    "tags", "damage_type", tag + ".json"));
            assertTrue(data.contains("cortescombat:manyfold"),
                    tag + " no contiene el tipo manyfold: el cuerpo hundido sobreviviria");
        }
        for (String lang : new String[]{"es_es", "en_us"}) {
            String data = Files.readString(Path.of("src", "generated", "resources", "assets",
                    "cortescombat", "lang", lang + ".json"));
            assertTrue(data.contains("death.attack.cortescombat.manyfold"),
                    "falta el mensaje de muerte en " + lang);
        }
        String es = Files.readString(Path.of("src", "generated", "resources", "assets",
                "cortescombat", "lang", "es_es.json"));
        assertTrue(es.contains("dej\\u00f3 de ser alguien, el Manyfold lo ha reclamado.")
                        || es.contains("dejó de ser alguien, el Manyfold lo ha reclamado."),
                "el texto del mensaje de muerte es el pedido");
    }
}
