package com.cortes.combat.viewmodel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mirror of an offset: the same animation, inverted.
 *
 * <p><b>Por que esto es un test y no una mirada al codigo.</b> El espejo es la regla entera
 * del viewmodel de la offhand, y la regla tiene una parte que se lee como un capricho y no
 * lo es: <b>cambian de signo los tres angulos, no solo el balanceo</b>. Reflejar la pantalla
 * es la transformacion que cambia la X de signo, y esa transformacion manda
 * {@code Rx(t) -> Rx(-t)}, {@code Ry(t) -> Ry(-t)} y {@code Rz(t) -> Rz(-t)}: los tres
 * angulos, porque el reflejo invierte el sentido de giro dentro del plano que toca.</p>
 *
 * <p>Negar solo el balanceo -- que es lo que se hace por costumbre -- deja la inclinacion y
 * la guiñada apuntando al lado equivocado, y el resultado es un arma que se pasa por
 * encima en vez de al lado. El arma de la izquierda tiene que cortar al lado contrario que
 * la de la derecha, y este test es lo que dice que lo hace.</p>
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
    @DisplayName("the mirror flips the three angles, not only the roll")
    void theMirrorFlipsEveryAngle() {
        Offset offset = new Offset(0.0, 0.0, 0.0, 40.0, 15.0, -25.0);
        Offset mirrored = offset.mirrored();
        assertEquals(-40.0, mirrored.pitch(), 0.0,
                "la inclinacion tambien cambia de signo: el reflejo invierte el giro en su plano");
        assertEquals(-15.0, mirrored.yaw(), 0.0,
                "la guiñada tambien: es el giro que mas se nota de un corte horizontal");
        assertEquals(25.0, mirrored.roll(), 0.0, "el balanceo cambia de signo, como los otros");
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
}
