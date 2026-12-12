package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El Warden ignora la mitad del dano de los proyectiles, <b>y el arcabuz no es uno</b>. (o_o)
 *
 * <p><b>La falla es muda en las dos direcciones.</b> Si el handler se engancha tarde (o con el
 * evento equivocado) el numero ya se aplico y la resistencia no existe; si el filtro se equivoca,
 * el arcabuz -- que pega con {@code playerAttack} -- entra en la cuenta y el arma pierde el 50 % de
 * su dano sin que nadie lo pida. Por eso el guard mira las dos patas y la forma del filtro. (o_o)</p>
 */
class WardenProjectileWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "com", "cortes", "combat");

    private static String source(Path path) {
        return SourceCode.strip(path);
    }

    @Test
    @DisplayName("**la resistencia se aplica ANTES del dano y solo a Projectile**, en las dos patas")
    void theWardenShrugsOffProjectilesOnBothLegs() {
        String main = source(ROOT.resolve("warden/WardenEvents.java"));
        // **Antes y no despues.** `LivingDamageEvent.Post` ya aplico el numero; el unico punto donde
        // se puede cambiar es el incoming.
        assertTrue(main.contains("LivingIncomingDamageEvent") && main.contains("event.setAmount("),
                "la pata 1.21.1 no reduce el dano de proyectil antes de aplicarlo");
        assertTrue(main.contains("getDirectEntity() instanceof Projectile"),
                "el filtro no es 'el proyectil es el que pega': el arcabuz entraria por el jugador");
        assertTrue(main.contains("WARDEN_PROJECTILE_RESISTANCE"),
                "el handler no lee la clave: el numero esta hardcodeado");

        String legacy = source(Path.of("src", "v120", "java", "com", "cortes", "combat", "warden",
                "WardenEvents.java"));
        assertTrue(legacy.contains("LivingHurtEvent") && legacy.contains("event.setAmount(")
                        && legacy.contains("projectile.Projectile"),
                "la pata 1.20.1 no aplica la resistencia en LivingHurtEvent");

        for (String leg : new String[] { "main", "v120" }) {
            String config = source(Path.of("src", leg, "java", "com", "cortes", "combat", "config",
                    "ServerConfig.java"));
            assertTrue(config.contains("\"wardenProjectileResistance\""),
                    leg + ": falta la clave wardenProjectileResistance");
            assertTrue(config.contains("\"wardenProjectileResistance\", 0.5D"),
                    leg + ": el default no es la mitad");
        }

        // **El arcabuz queda afuera por construccion.** Si algun dia pasara a pegar con un
        // proyectil, este guard avisa: el arma es la unica respuesta a distancia sin castigo.
        String arcabuz = source(ROOT.resolve("special/Arcabuz.java"));
        assertTrue(arcabuz.contains("playerAttack(player)"),
                "el arcabuz dejo de pegar con playerAttack: ahora es un proyectil y paga la resistencia");
    }
}
