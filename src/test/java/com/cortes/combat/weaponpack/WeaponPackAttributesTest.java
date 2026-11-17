package com.cortes.combat.weaponpack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * La aritmética del puente de atributos, que es lo único de él testeable sin un juego.
 *
 * <p>La regla que afirma: <b>el pack escribe corazones y toques por segundo -- lo que el jugador
 * lee -- y la conversión al atributo vive en un solo lugar.</b> Si esta función se equivoca, el
 * tooltip y el golpe se equivocan juntos, que es al menos un error coherente; si viviera
 * inline en el evento, nadie podría verla.
 */
class WeaponPackAttributesTest {

    @Test
    void heartsBecomeAttackPoints() {
        // 4.5 corazones = 9 puntos de atributo; el atributo arranca en 1, modifier = 8.
        assertEquals(8.0F, WeaponPackAttributes.damageAmount(4.5F), 1e-6F);
        // 2 corazones = 4 puntos: exactamente lo que una espada de hierro declara.
        assertEquals(3.0F, WeaponPackAttributes.damageAmount(2.0F), 1e-6F);
        // 1 corazón = 2 puntos → modifier 1.
        assertEquals(1.0F, WeaponPackAttributes.damageAmount(1.0F), 1e-6F);
    }

    @Test
    void speedIsAnOffsetFromVanilla() {
        // 1.6 toques/s es la espada de vanilla: el offset -2.4 es el que el juego ya usa.
        assertEquals(-2.4F, WeaponPackAttributes.speedAmount(1.6F), 1e-6F);
        assertEquals(-1.0F, WeaponPackAttributes.speedAmount(3.0F), 1e-6F);
        // Más rápido que el default: un offset positivo, que el evento admite sin truco.
        assertEquals(1.0F, WeaponPackAttributes.speedAmount(5.0F), 1e-6F);
    }

    @Test
    void pointsBecomeTheModifierTheGameExpects() {
        // **El atributo arranca en 1.0 y el modifier se suma encima.**
        // Una ropera que debe pegarle 9.5 al jugador necesita un modifier de 8.5: poner 9.5
        // en el modifier haría que pegara un punto más de lo que el archivo dice.
        assertEquals(8.5F, WeaponPackAttributes.pointsAmount(9.5F), 1e-6F);
        assertEquals(1.0F, WeaponPackAttributes.pointsAmount(2.0F), 1e-6F);
        assertEquals(0.0F, WeaponPackAttributes.pointsAmount(1.0F), 1e-6F);
    }

    @Test
    void theTwoUnitsAreTheSameNumberInDifferentWords() {
        // 9.5 puntos son 4.75 corazones: las dos declaraciones producen el MISMO modifier
        // (8.5) y por lo tanto el mismo atributo (9.5). La diferencia entre las dos es de
        // unidades, no de número, y un archivo que mezclara las dos mentiría por un punto.
        assertEquals(WeaponPackAttributes.damageAmount(4.75F),
                WeaponPackAttributes.pointsAmount(9.5F), 1e-6F);
        assertEquals(9.5F,
                WeaponPackAttributes.pointsAmount(9.5F) + 1.0F, 1e-6F);
    }
}
