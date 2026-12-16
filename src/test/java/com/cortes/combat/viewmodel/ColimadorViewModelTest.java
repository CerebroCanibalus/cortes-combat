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

    @ParameterizedTest
    @CsvSource({
            "IGNITE,1,0,0,0", "BEAM,0,1,0,0", "SHATTER,0,0,1,0", "INSTALL,0,0,0,1"
    })
    @DisplayName("cada canal del Colimador mueve el arma y en reposo no mueve nada")
    void everyChannelMovesTheWeapon(String name, float ignite, float beam,
                                    float shatter, float install) {
        assertEquals(profile().rest(), profile().evaluate(ViewModelInput.RESTING),
                "en reposo el Colimador conserva el porte de dos manos");
        assertTrue(profile().rest().pitch() <= -14.0F,
                "sin lente el arma se lleva baja, con la punta hacia abajo");
        assertTrue(profile().evaluate(ViewModelInput.loaded(1.0F)).pitch()
                        > profile().rest().pitch(),
                "con lente el arma sube y apunta al frente, como el arcabuz cargado");
        Offset moved = profile().evaluate(
                ViewModelInput.colimador(ignite, beam, shatter, install));
        assertFalse(moved.isZero(), name + " no mueve el arma");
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

    @Test
    @DisplayName("el perfil esta colgado del item y el cliente lo avanza, en las dos patas")
    void theProfileIsWiredToTheItem() {
        String mainItems = code("src/main/java/com/cortes/combat/registry/ModItems.java");
        assertTrue(mainItems.contains("ModComponents.VIEWMODEL_PROFILE.get()")
                        && mainItems.contains("ViewModelDefaults.colimador()"),
                "1.21.1: el Colimador no lleva el componente de viewmodel");
        String v120Data = code("src/v120/java/com/cortes/combat/platform/WeaponData.java");
        assertTrue(v120Data.contains("instanceofcom.cortes.combat.item.ColimadorItem")
                        && v120Data.contains("ViewModelDefaults.colimador()"),
                "1.20.1: la fachada no contesta el perfil del Colimador");
        for (String leg : new String[]{"main", "v120"}) {
            String viewModel = code("src/" + leg
                    + "/java/com/cortes/combat/client/ItemViewModel.java");
            assertTrue(viewModel.contains("ColimadorClient.tick(Minecraft.getInstance())"),
                    leg + ": ItemViewModel no avanza el reloj del Colimador");
            assertTrue(viewModel.contains("profile.reads(Channel.IGNITE)")
                            && viewModel.contains("profile.reads(Channel.SHATTER)"),
                    leg + ": el reloj del Colimador no esta gateado por perfil");
        }
        String client = code("src/main/java/com/cortes/combat/client/ColimadorClient.java");
        assertTrue(client.contains("WeaponData.colimadorLens(stack)")
                        && client.contains("isShiftKeyDown()")
                        && client.contains("attackDown(mc)")
                        && client.contains("ColimadorTriggerPayload"),
                "el cliente no dispara con el boton izquierdo ni distingue agachado (instalar lente)");
    }

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }
}
