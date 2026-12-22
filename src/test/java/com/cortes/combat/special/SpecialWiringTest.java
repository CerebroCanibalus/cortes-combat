package com.cortes.combat.special;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.cortes.combat.state.WardenSonic;
import com.cortes.combat.viewmodel.Offset;
import com.cortes.combat.viewmodel.WardenSonicPose;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Los guards de cableado de `com/cortes/combat/special`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class SpecialWiringTest {

@Test
    @DisplayName("la Larvikita vive en Stronghold y Mansion, y el zombie es ridiculamente raro")
    void theLootAndTheLegendaryZombie() {
        String loot = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "special", "LarvikitaChestLoot.java"));
        assertTrue(loot.contains("chests/stronghold_corridor")
                        && loot.contains("chests/stronghold_crossing")
                        && loot.contains("chests/stronghold_library")
                        && loot.contains("chests/woodland_mansion"),
                "la Larvikita no apunta al Stronghold y a la Mansion");
        assertFalse(loot.contains("simple_dungeon") || loot.contains("abandoned_mineshaft"),
                "la Larvikita sigue en las mazmorras de cueva");
        assertTrue(LarvikitaChestLoot.CHANCE <= 0.1F, "el loot no es raro");
        assertTrue(LarvikitaZombie.CHANCE > 0.0F && LarvikitaZombie.CHANCE < 0.01F,
                "el zombie no es ridiculamente raro");
        for (String leg : new String[]{"src/main/java", "src/v120/java"}) {
            String zombie = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "special",
                    "LarvikitaZombieSpawn.java"));
            assertTrue(zombie.contains("NETHERITE_HELMET") && zombie.contains("NETHERITE_CHESTPLATE")
                            && zombie.contains("NETHERITE_LEGGINGS")
                            && zombie.contains("NETHERITE_BOOTS"),
                    leg + ": el zombie no lleva la armadura completa de netherite");
            assertTrue(zombie.contains("KNOCKBACK") && zombie.contains("LarvikitaZombie.KNOCKBACK_LEVEL"),
                    leg + ": la espada no lleva Empuje IV");
            assertTrue(zombie.contains("ModItems.LARVIKITA"), leg + ": falta la Larvikita en la mano");
        }
    }

private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("los dos botones se rinden ante la habilidad, en las dos patas")
    void theTwoButtonsSurrender() {
        // El izquierdo: la puerta vive en SwingInputHandler (un solo cuerpo, compartido).
        String swing = code("src/main/java/com/cortes/combat/client/SwingInputHandler.java");
        assertTrue(swing.contains("WardenSonicClient.blocksSwings(mc)"),
                "el boton izquierdo no se rinde mientras la habilidad carga");
        // Y el swing que quedaba abierto se abandona en el borde, o al soltar la izquierda
        // resolveria un punetazo media habilidad despues. (o_o)
        String wardenClient = code("src/main/java/com/cortes/combat/client/WardenSonicClient.java");
        assertTrue(wardenClient.contains("SwingInputHandler.abandon("),
                "el borde de la habilidad no abandona el swing abierto");
        // El derecho: la puerta vive en las dos patas.
        for (String leg : List.of("main", "v120")) {
            String special = code("src/" + leg
                    + "/java/com/cortes/combat/client/SpecialInputHandler.java");
            assertTrue(special.contains("WardenSonicClient.claimsTheButtons(mc)"),
                    "el boton derecho ataca con el par del Guardian en " + leg);
            // Y el reloj del servidor corre en el ticker de la pata.
            String ticker = code("src/" + leg
                    + "/java/com/cortes/combat/attack/CombatTicker.java");
            assertTrue(ticker.contains("WardenSonicHandler.tick(player)"),
                    "el reloj del golpe sonico no avanza en el ticker de " + leg);
            assertTrue(ticker.contains("WardenSonicHandler.clear(player)"),
                    "una sesion nueva hereda una habilidad a medio cargar en " + leg);
        }
    }
}
