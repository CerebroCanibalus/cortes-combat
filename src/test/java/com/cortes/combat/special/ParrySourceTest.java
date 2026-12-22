package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La pregunta que el parry no hacía: ¿este golpe vino por el aire?
 *
 * <h2>El caso que costó, contado en los dos valores que entran</h2>
 *
 * <p>Una flecha que pega tiene dos entidades en su fuente de daño: la flecha en
 * {@code getDirectEntity()} y <b>el arquero</b> en {@code getEntity()}. El parry lee la segunda,
 * porque es la que puede devolver el golpe, y por eso <b>ya devolvía flechas</b> -- sin una línea
 * que nombrara un proyectil en todo el mod, y sin un test que lo afirmara.</p>
 *
 * <p>Estos cuatro casos son el contrato: cuáles dos son un flechazo y cuáles dos no. Un test que
 * sólo probara el caso verdadero no distinguiría esta función de {@code return true}.</p>
 */
class ParrySourceTest {

@Test
    @DisplayName("**melee: la entidad directa es el atacante, y no vino por el aire**")
    void meleeIsNotThroughTheAir() {
        assertFalse(ParrySource.cameThroughTheAir(true, true),
                "el punetazo y la espada son el caso normal del parry -- el que el sable paga con su "
                        + "alcance corto. Si esto diera true, cada golpe de melee contaria como "
                        + "proyectil y el desvio dejaria de significar algo");
    }

@Test
    @DisplayName("**proyectil: la entidad directa es otra, y vino por el aire**")
    void aProjectileCameThroughTheAir() {
        assertTrue(ParrySource.cameThroughTheAir(true, false),
                "**este es el flechazo**: la flecha en la entidad directa, el arquero en la que "
                        + "ataca. Es el caso que el parry ya resolvia por casualidad y el que "
                        + "Capacitor necesita poder nombrar");
    }
}
