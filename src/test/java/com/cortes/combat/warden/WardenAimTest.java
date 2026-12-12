package com.cortes.combat.warden;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * La punteria con retraso, sin mundo. (o_o)
 *
 * <p><b>Es la contra de todo el kit y se puede probar como una resta.</b> Si la cuenta se rompe, el
 * haz vuelve a pegar siempre y la esquiva desaparece sin un solo error de compilacion. (o_o)</p>
 */
class WardenAimTest {

    @ParameterizedTest(name = "pos ({0},{1},{2}) vel ({3},{4},{5}) x {6} t -> ({7},{8},{9})")
    @CsvSource({
            // Quieto: la punteria es el mismo punto. (o_o)
            "10.0, 64.0, 10.0,   0.0, 0.0, 0.0,  10,  10.0, 64.0, 10.0",
            // Corriendo en X: diez ticks atras son dos bloques. (o_o)
            "10.0, 64.0, 10.0,   0.2, 0.0, 0.0,  10,   8.0, 64.0, 10.0",
            // Cada eje resta lo suyo. (o_o)
            "10.0, 64.0, 10.0,  -0.1, 0.0, 0.3,  10,  11.0, 64.0,  7.0",
            // Cero ticks (o un valor negativo) no mueve nada. (o_o)
            "0.0, 0.0, 0.0,      1.0, 2.0, 3.0,   0,   0.0,  0.0,  0.0",
            "0.0, 0.0, 0.0,      1.0, 2.0, 3.0,  -5,   0.0,  0.0,  0.0",
    })
    @DisplayName("**la punteria vieja es posicion menos velocidad por ticks**")
    void theAimLagsBehindTheMotion(double x, double y, double z, double vx, double vy, double vz,
                                   int ticks, double expectedX, double expectedY,
                                   double expectedZ) {
        WardenAim.Point point = WardenAim.lagged(x, y, z, vx, vy, vz, ticks);
        assertEquals(expectedX, point.x(), 1.0E-6);
        assertEquals(expectedY, point.y(), 1.0E-6);
        assertEquals(expectedZ, point.z(), 1.0E-6);
    }

    @ParameterizedTest(name = "dir ({0},{1}) hacia ({2},{3}) tope {4} -> ({5},{6})")
    @CsvSource({
            // Ya apuntado: el giro no mueve nada. (o_o)
            "0.0, 1.0,   0.0, 1.0,  10.0,  0.0,    1.0",
            // El objetivo se normaliza: importa la direccion, no la distancia. (o_o)
            "0.0, 1.0,   0.0, 4.0,  10.0,  0.0,    1.0",
            // Tope de cero: la embestida no corrige. (o_o)
            "0.0, 1.0,   1.0, 0.0,   0.0,  0.0,    1.0",
            // Diez grados a la derecha, y con tope de noventa gira del todo. (o_o)
            "0.0, 1.0,   1.0, 0.0,  10.0,  0.1736, 0.9848",
            "0.0, 1.0,   1.0, 0.0,  90.0,  1.0,    0.0",
            // Desde +X hacia +Z: el mismo tope, al otro lado. (o_o)
            "1.0, 0.0,   0.0, 1.0,  10.0,  0.9848, 0.1736",
            // Atras y a cuarenta y cinco: el camino corto, no el largo. (o_o)
            "0.0, 1.0,   0.0, -1.0, 45.0,  0.7071, 0.7071",
    })
    @DisplayName("**el giro de la embestida es un tope por tick**, no un teledirigido")
    void theSteeringTurnsAtMostTheCap(double directionX, double directionZ, double towardX,
                                      double towardZ, double cap, double expectedX,
                                      double expectedZ) {
        WardenAim.Point point = WardenAim.steer(directionX, directionZ, towardX, towardZ, cap);
        assertEquals(expectedX, point.x(), 1.0E-3);
        assertEquals(expectedZ, point.z(), 1.0E-3);
        assertEquals(0.0D, point.y(), 1.0E-9, "el giro es horizontal");
    }
}
