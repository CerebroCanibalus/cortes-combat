package com.cortes.combat.viewmodel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mirror of an offset: the same animation, inverted.
 *
 * <p><b>Por que esto es un test y no una mirada al codigo.</b> El espejo es la regla entera del
 * viewmodel de la offhand, y la regla tiene una parte que se lee como un capricho y no lo es:
 * <b>el pitch NO cambia de signo.</b> Reflejar la pantalla es conjugar la rotacion por
 * {@code M = diag(-1, 1, 1)}; esa cuenta deja la X y el pitch como estaban, y cambia el signo de
 * la Y, la Z, el yaw y el roll.</p>
 *
 * <p><b>El test que vale es el de la matriz, no el de los tres signos.</b> Tres signos escritos
 * a mano se copian mal; la matriz se calcula. La primera version de esta clase negaba el pitch
 * -- "el reflejo invierte el giro en su plano" -- y el playtest lo vio como un corte que se va
 * para atras. Por eso {@link #theMirrorIsTheReflectionOfTheRotation()} compara la regla contra
 * la cuenta, y es el que muerde si alguien le vuelve a errar al signo. (o_o)</p>
 */
class OffsetMirrorTest {

    @Test
    @DisplayName("the mirror flips the horizontal axis and keeps the vertical one")
    void theMirrorFlipsTheHorizontal() {
        Offset offset = new Offset(0.3, -0.2, 0.1, 40.0, 15.0, -25.0);
        Offset mirrored = offset.mirrored();
        assertEquals(-0.3, mirrored.x(), 0.0, "la X es el eje que se refleja");
        assertEquals(-0.2, mirrored.y(), 0.0, "la Y no se toca: es arriba y abajo");
        assertEquals(0.1, mirrored.z(), 0.0, "la Z no se toca: es adelante y atras");
    }

    @Test
    @DisplayName("the pitch stays and the yaw and the roll flip")
    void theMirrorKeepsThePitch() {
        Offset offset = new Offset(0.0, 0.0, 0.0, 40.0, 15.0, -25.0);
        Offset mirrored = offset.mirrored();
        assertEquals(40.0, mirrored.pitch(), 0.0,
                "**el pitch NO cambia de signo**: adelante es adelante en las dos manos. "
                        + "Negarlo invertia el tajo de la espada (140 grados de pitch) hacia atras");
        assertEquals(-15.0, mirrored.yaw(), 0.0,
                "la guinada si: es el giro que cruza el cuerpo");
        assertEquals(25.0, mirrored.roll(), 0.0, "y el balanceo tambien");
    }

    @Test
    @DisplayName("the mirror is the reflection of the rotation, angle by angle")
    void theMirrorIsTheReflectionOfTheRotation() {
        double pitch = 37.0;
        double yaw = -22.0;
        double roll = 61.0;
        double[][] reflected = reflect(rotation(pitch, yaw, roll));
        Offset mirrored = new Offset(0, 0, 0, pitch, yaw, roll).mirrored();
        double[][] rule = rotation(mirrored.pitch(), mirrored.yaw(), mirrored.roll());
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                assertEquals(reflected[row][column], rule[row][column], 1.0E-9,
                        "M R M tiene que ser la rotacion de los angulos espejados, en ("
                                + row + "," + column + "): si no, el espejo no es un espejo");
            }
        }
    }

    @Test
    @DisplayName("mirroring twice is the original")
    void mirroringTwiceIsTheOriginal() {
        Offset offset = new Offset(0.3, -0.2, 0.1, 40.0, 15.0, -25.0);
        assertEquals(offset.x(), offset.mirrored().mirrored().x(), 0.0);
        assertEquals(offset.y(), offset.mirrored().mirrored().y(), 0.0);
        assertEquals(offset.z(), offset.mirrored().mirrored().z(), 0.0);
        assertEquals(offset.pitch(), offset.mirrored().mirrored().pitch(), 0.0);
        assertEquals(offset.yaw(), offset.mirrored().mirrored().yaw(), 0.0);
        assertEquals(offset.roll(), offset.mirrored().mirrored().roll(), 0.0);
    }

    @Test
    @DisplayName("a zero offset mirrors to a zero offset")
    void aZeroOffsetStaysZero() {
        assertTrue(Offset.ZERO.mirrored().isZero(),
                "un offset de nada espejado sigue sin mover nada: la puerta que saltea el pose "
                        + "no puede abrirse por el camino del espejo");
    }

    /** Rx(pitch) * Ry(yaw) * Rz(roll): el orden que aplica {@code ViewModelPose}. */
    private static double[][] rotation(double pitch, double yaw, double roll) {
        double p = Math.toRadians(pitch);
        double y = Math.toRadians(yaw);
        double r = Math.toRadians(roll);
        double[][] rx = {
                {1.0, 0.0, 0.0},
                {0.0, Math.cos(p), -Math.sin(p)},
                {0.0, Math.sin(p), Math.cos(p)}};
        double[][] ry = {
                {Math.cos(y), 0.0, Math.sin(y)},
                {0.0, 1.0, 0.0},
                {-Math.sin(y), 0.0, Math.cos(y)}};
        double[][] rz = {
                {Math.cos(r), -Math.sin(r), 0.0},
                {Math.sin(r), Math.cos(r), 0.0},
                {0.0, 0.0, 1.0}};
        return multiply(multiply(rx, ry), rz);
    }

    /** M * R * M, con M = diag(-1, 1, 1): niega la primera fila y la primera columna. (^_^) */
    private static double[][] reflect(double[][] m) {
        double[][] out = new double[3][3];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                out[row][column] = m[row][column]
                        * (row == 0 ? -1.0 : 1.0)
                        * (column == 0 ? -1.0 : 1.0);
            }
        }
        return out;
    }

    private static double[][] multiply(double[][] a, double[][] b) {
        double[][] out = new double[3][3];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                double sum = 0.0;
                for (int k = 0; k < 3; k++) {
                    sum += a[row][k] * b[k][column];
                }
                out[row][column] = sum;
            }
        }
        return out;
    }
}
