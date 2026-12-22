package com.cortes.combat.ranged;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los guards del arco: que las cuatro puertas existan y esten <b>al ras</b>.
 *
 * <p><b>Por que de a cuatro.</b> El arco toca cuatro lugares que el build no relaciona entre si:
 * la potencia (mixin del server), la flecha (mixin del server), el freno (mixin del cliente) y el
 * corte del tensado (evento). Si falta uno, el arco queda a medias de una forma que solo se nota
 * jugando: la ventana nueva con el dano de vanilla, o el freno de vanilla con la ventana nueva.</p>
 *
 * <p><b>Y por que es al ras.</b> Un {@code if (false && ...)} deja el nombre en el archivo y la
 * puerta abierta. Estas guardas piden la forma exacta, sin comentarios y sin espacios. (o_o)</p>
 */
class BowWiringTest {

private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

@Test
    @DisplayName("the arrow gets the speed and the base damage, in the leg each one has")
    void theArrowGetsBothNumbers() {
        String one215 = code("src/main/java/com/cortes/combat/mixin/BowArrowMixin.java");
        assertTrue(one215.contains("method=\"shootProjectile\""),
                "1.21.1: la flecha y la velocidad se tocan en shootProjectile");
        assertTrue(one215.contains("setBaseDamage(sketch.getBaseDamage()*BowRules.baseDamageScale(tuning))"),
                "**el dano base se escala antes del disparo**, o el producto velocidad x dano no "
                        + "da el 80% que pide el numero");
        assertTrue(one215.contains("velocity*BowRules.speedScale(tuning)"),
                "y la velocidad por su factor");

        // **La desviacion tambien viaja por el mismo hook**, y en las dos patas: la potencia se
        // recupera de `velocity / 3.0` y el `inaccuracy` deja de ser el 1.0 fijo de vanila. Si
        // alguien vuelve a pasar `inaccuracy`, el tiro perfecto vuelve a temblar. (o_o)
        for (String leg : List.of("src/main/java/com/cortes/combat/mixin/BowArrowMixin.java",
                "src/v120/java/com/cortes/combat/mixin/BowArrowMixin.java")) {
            String arrow = code(leg);
            assertTrue(arrow.contains("velocity/3.0F"),
                    leg + ": la potencia tiene que salir de la velocidad (que llega como potencia x 3)");
            assertTrue(arrow.contains("BowRules.inaccuracy(power,tuning)"),
                    leg + ": el inaccuracy no sale de la potencia: vuelve el offset aleatorio fijo");
            assertTrue(arrow.contains("velocity*BowRules.speedScale(tuning),spread)"),
                    leg + ": el disparo no recibe la desviacion calculada");
        }

        String one208 = code("src/v120/java/com/cortes/combat/mixin/BowArrowMixin.java");
        assertTrue(one208.contains("target=\"Lnet/minecraft/world/entity/projectile/AbstractArrow;"
                        + "shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V\""),
                "1.20.1: el duenio del invoke es AbstractArrow y el metodo es releaseUsing; un "
                        + "redirect contra el duenio equivocado no aplica y el juego no arranca");
        assertTrue(one208.contains("arrow.setBaseDamage(arrow.getBaseDamage()*BowRules.baseDamageScale(tuning))"),
                "y los dos numeros son los mismos");
    }

@Test
    @DisplayName("the draw breaks on a combat hit, in both legs")
    void theDrawBreaks() {
        for (String leg : List.of("src/main/java/com/cortes/combat/ranged/BowInterrupt.java",
                "src/v120/java/com/cortes/combat/ranged/BowInterrupt.java")) {
            String interrupt = code(leg);
            assertTrue(interrupt.contains("if(!CombatDamage.isCombat(event.getSource())){return;}"),
                    leg + ": **solo el dano de combate corta el tiro**; una caida no, o el arco se "
                            + "rompe al bajar una escalera");
            assertTrue(interrupt.contains("player.stopUsingItem();"),
                    leg + ": stopUsingItem y no releaseUsingItem: el primero rompe el tensado, el "
                            + "segundo dispara la flecha");
            assertTrue(interrupt.contains("player.getUseItem().is(Items.BOW)"),
                    leg + ": y solo el arco: un escudo levantado no se cae porque te peguen");
        }
    }
}
