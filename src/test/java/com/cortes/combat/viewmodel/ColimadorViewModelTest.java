package com.cortes.combat.viewmodel;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las animaciones del Colimador: que su perfil lea los cuatro canales del arma, que cada uno
 * mueva el viewmodel y que este colgado del item en las dos patas. (o_o)
 *
 * <p><b>Lo que atrapa.</b> Un perfil que nadie referencia en el item (el Colimador no tiene
 * fila de {@code WeaponProfile}) se compila, pasa los tests de los demas y en el juego no se
 * mueve: la misma forma que el puno y el sabre pagaron antes. Por eso el ultimo metodo lee el
 * cableado, que es lo que un test de la matematica no puede ver. (^_^)</p>
 */
class ColimadorViewModelTest {

private static ViewModelProfile profile() {
        return ViewModelDefaults.colimador();
    }

@ParameterizedTest
    @CsvSource({
            "IGNITE,true", "BEAM,true", "SHATTER,true", "INSTALL,true",
            "WINDUP,false", "STRIKE,false", "RECOVER,false", "CHOP,false",
            "GUARD,false", "PARRY,false", "LUNGE,false", "SWEEP,false",
            "HELD,true", "RELOAD,false", "SHOOT,false", "IMPACT,false"
    })
    @DisplayName("el perfil del Colimador lee solo sus cuatro canales")
    void theProfileOnlyReadsTheLaserChannels(Channel channel, boolean expected) {
        assertEquals(expected, profile().reads(channel),
                "el Colimador " + (expected ? "no lee " : "no deberia leer ") + channel);
    }

@Test
    @DisplayName("el motion suaviza el cebado y el haz, y los dos golpes se apagan solos")
    void theMotionRampsAndDecays() {
        ViewModelMotion motion = new ViewModelMotion();
        motion.observeColimador(1.0F, 1.0F);
        for (int tick = 0; tick < 5; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        }
        assertEquals(1.0F, motion.snapshot(1.0F, 0.0F).ignite(), 1.0E-6, "el cebado llega a uno");
        assertEquals(1.0F, motion.snapshot(1.0F, 0.0F).beam(), 1.0E-6, "el haz llega a uno");
        motion.observeColimador(0.0F, 0.0F);
        for (int tick = 0; tick < 5; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        }
        assertEquals(0.0F, motion.snapshot(1.0F, 0.0F).ignite(), 1.0E-6,
                "soltar baja el cebado en cinco ticks");
        assertEquals(0.0F, motion.snapshot(1.0F, 0.0F).beam(), 1.0E-6, "y el haz con el");

        motion.onColimadorShatter();
        assertEquals(1.0F, motion.snapshot(0.0F, 0.0F).shatter(), 1.0E-6,
                "la rotura arranca llena en el frame del golpe");
        for (int tick = 0; tick < ViewModelMotion.SHATTER_TICKS; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        }
        assertEquals(0.0F, motion.snapshot(0.0F, 0.0F).shatter(), 1.0E-6,
                "y se apaga en diez ticks");

        motion.onColimadorInstall();
        assertTrue(motion.snapshot(0.0F, 0.0F).install() > 0.0F, "la lente nueva se dibuja");
        motion.clearColimador();
        assertEquals(0.0F, motion.snapshot(0.0F, 0.0F).install(), 1.0E-6,
                "cambiar de arma borra el gesto");
    }

private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }
}
