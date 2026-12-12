package com.cortes.combat.warden;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La camada sin sculk: <b>la puerta que faltaba</b>. (o_o)
 *
 * <p><b>El playtest lo probo de la peor forma: cero infestados.</b> El grito gasto sus dos usos y
 * doce intentos murieron en {@code findSculkSpawn}, porque la arena no tenia un solo bloque de
 * sculk. No habia error, ni linea en el log, ni nada: la firma del jefe simplemente no existia en un
 * mundo sin hongos.</p>
 *
 * <p><b>Lo que este guard fija son las dos puertas y su asimetria.</b> Con sculk, radio grande (la
 * guarida manda); sin sculk, radio chico (sale a los pies del jefe). Y fija las tres salidas
 * tempranas con su motivo en DEBUG, porque un grito mudo sin explicacion es indistinguible de un
 * ataque roto. (o_o)</p>
 */
class WardenHordeFallbackTest {

    private static final Path HORDE = Path.of("src", "main", "java", "com", "cortes", "combat",
            "warden", "WardenHorde.java");

    @Test
    @DisplayName("**sin sculk la camada sale pegada al jefe**, con la cuarta parte del radio")
    void withoutSculkTheCamadaFallsAtHisFeet() {
        String source = SourceCode.strip(HORDE);

        // Los dos radios: el de la guarida y el del plan B. Si el segundo creciera hasta el
        // primero, la criatura apareceria a la espalda sin explicacion. (o_o)
        assertTrue(source.contains("private static final int SCULK_RADIUS = 10"),
                "el radio del sculk cambio: la camada ya no brota lejos de la guarida");
        assertTrue(source.contains("private static final int FALLBACK_RADIUS = 3"),
                "el radio sin sculk cambio: o no existe, o la camada vuelve a salir a diez bloques");

        // Las dos puertas, en ese orden: el sculk primero y el piso como plan B. (o_o)
        assertTrue(source.contains(
                        "findSculkSpawn(level, warden.blockPosition(), SCULK_RADIUS, random)"),
                "la puerta del sculk no usa el radio declarado");
        assertTrue(source.contains(
                        "findFloorSpawn(level, warden.blockPosition(), FALLBACK_RADIUS, random)"),
                "no hay plan B: sin sculk la camada vuelve a morir en silencio");

        // **La columna del jefe no cuenta**: ahi el aire lo ocupa el. (o_o)
        assertTrue(source.contains("if (dx == 0 && dz == 0)"),
                "el plan B puede spawnear dentro de la caja del Warden");

        // **La prueba del piso es la de vanilla**, no canOcclude: una losa sostiene y no ocluye.
        assertTrue(source.contains("isFaceSturdy(level, below, Direction.UP)"),
                "el plan B no pregunta si el bloque sostiene a un mob");
        assertTrue(source.contains("!level.isEmptyBlock(spawn) || !level.isEmptyBlock(spawn.above())"),
                "el plan B no exige los dos bloques de aire: el cuerpo sale atascado");
    }

    @Test
    @DisplayName("**cada salida temprana deja su motivo en DEBUG**")
    void everyEarlyReturnExplainsItself() {
        String source = SourceCode.strip(HORDE);

        // Las tres razones por las que una camada no sale, y las tres tienen que poder leerse. Una
        // invocacion que no pasa y no se explica es el bug que costo este archivo. (o_o)
        assertTrue(source.contains("camada llena"),
                "el tope de infestados no avisa: un grito con la horda llena es indistinguible de uno roto");
        assertTrue(source.contains("sin piso para la camada"),
                "no se puede saber si no habia sculk, si no habia suelo o si no se intento");
        assertTrue(source.contains("sin cupo de rol"),
                "los topes de rol no avisan cuando dejan la camada vacia");
        assertTrue(source.contains("camada sin sculk"),
                "la camada del plan B no dice que salio sin sculk: el terreno no se puede reconstruir del log");
    }
}
