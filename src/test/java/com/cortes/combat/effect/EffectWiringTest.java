package com.cortes.combat.effect;

import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.support.SourceCode;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Los guards de cableado de `com/cortes/combat/effect`, unificados: cada metodo conserva
 * su por que y sus aserciones. (o_o)
 */
class EffectWiringTest {

private static String code(String leg) {
        return SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat", "effect",
                "CopperEffects.java")).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("**las dos patas saltan la familia que no existe en cobre antes de pedirle el nombre**")
    void theCopperGuardIsInBothLegs() {
        assertFalse(WeaponFamily.GUANTES.existsIn(WeaponMaterial.COPPER),
                "los guanteletes no tienen cobre; si vuelven a tenerlo, revisar la guarda");
        for (String leg : new String[] { "main", "v120" }) {
            String source = code(leg);
            int loop = source.indexOf("for(WeaponFamilyfamily:WeaponFamily.values()){");
            int guard = source.indexOf(
                    "if(!family.existsIn(WeaponMaterial.COPPER)){continue;}", loop);
            int name = source.indexOf("family.itemName(WeaponMaterial.COPPER)", guard);
            assertTrue(loop > 0 && guard > loop && name > guard,
                    leg + ": falta `if (!family.existsIn(WeaponMaterial.COPPER)) continue;`"
                            + " antes de `family.itemName(...)`; sin eso cada golpe tira"
                            + " \"no guantes in copper\"");
        }
    }

private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat");

private static String source(Path path) {
        return SourceCode.strip(path);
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
}
