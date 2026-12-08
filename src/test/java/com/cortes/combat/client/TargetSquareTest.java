package com.cortes.combat.client;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El tamano del marco del arcabuz, en JVM pelada.
 *
 * <p><b>El pedido del dueno, literal:</b> en un slime verde el cuadrado "lo tapa completamente", y
 * lo que tiene que pasar es que siempre sea <b>un poco mas grande que el objetivo</b>. La regla vive
 * en {@link TargetSquare} para poder fijarla sin abrir el juego. (o_o)</p>
 */
class TargetSquareTest {

    @ParameterizedTest(name = "un cuerpo de {0} de ancho pide {1} de media diagonal")
    @CsvSource({
            "4.0, 2.18",   // el slime mas grande: el marco lo rodea
            "2.0, 1.18",   // un slime mediano
            "0.6, 0.5",    // un zombi: el piso, el mismo marco de antes
            "0.25, 0.5",   // una araña: el piso otra vez
            "20.0, 8.0",   // un cuerpo de otro mod: el techo, no una pared
    })
    void theFrameIsAlwaysWiderThanTheBody(double width, double half) {
        assertEquals(half, TargetSquare.halfFor(width), 1.0E-9D);
    }

    @ParameterizedTest(name = "un cuerpo de {0} de ancho queda adentro del marco")
    @CsvSource({"0.6", "1.4", "2.0", "4.0"})
    void theBodyFitsInside(double width) {
        // **El lado del cuadrado es el doble de la media diagonal.** El cuerpo tiene que entrar
        // entero, con el margen: un marco que corta la silueta es el bug que esto arregla. (o_o)
        assertTrue(2.0D * TargetSquare.halfFor(width) >= width + TargetSquare.MARGIN,
                "el marco corta el cuerpo: " + width + " de ancho no entra");
    }
}
