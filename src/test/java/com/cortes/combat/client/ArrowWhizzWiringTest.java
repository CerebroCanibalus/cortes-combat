package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El temblor de flecha se mide con MOVIMIENTO REAL, no con la velocidad que trae el paquete.
 *
 * <p><b>Por que un guard de fuente:</b> un cliente con la velocidad vieja de una flecha clavada
 * se comporta igual que uno correcto hasta que el jugador se para al lado de la flecha. El unico
 * sitio donde se puede cerrar la puerta antes del playtest es el codigo. (o_O)</p>
 */
class ArrowWhizzWiringTest {

    private static final Path WHIZZ = Path.of("src", "main", "java", "com", "cortes", "combat",
            "client", "ArrowWhizz.java");

    @Test
    @DisplayName("the whizz measures displacement, not the synced velocity")
    void theWhizzMeasuresDisplacement() {
        assertTrue(Files.isRegularFile(WHIZZ));
        String code = SourceCode.strip(WHIZZ);
        assertTrue(code.contains("WhizzGeometry.motion("),
                "no mide el desplazamiento entre escaneos");
        assertTrue(code.contains("Vec3 before = LAST.put("),
                "no guarda la posicion anterior de cada proyectil");
        assertFalse(code.contains("getDeltaMovement()"),
                "volvio a usar la velocidad del paquete: una flecha clavada con un vector viejo "
                        + "volvera a temblar cada tres ticks");
        assertTrue(code.contains("retainAll("),
                "las posiciones viejas se acumulan: una flecha que vuelve a entrar se mediria "
                        + "contra su posicion de hace minutos");
        assertTrue(code.contains("LAST.clear()"),
                "un cambio de mundo deja las posiciones del mundo anterior colgadas");
    }
}
