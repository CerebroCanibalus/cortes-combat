package com.cortes.combat.client;

import com.cortes.combat.core.weapon.ReachProfile;

import java.util.HashMap;
import java.util.Map;

/**
 * Una linea por cambio del cono que un sitio de DIBUJO esta por usar. (o_o)
 *
 * <p><b>Existe porque "el cono no cambia" tiene dos causas y ninguna se ve desde el log del
 * servidor.</b> El servidor imprime su alcance y {@code [stance/cliente]} imprime el que resuelve
 * el viewmodel, pero el cono que el jugador mira y los corchetes de la mira <em>no</em> los dibuja
 * el viewmodel: los dibuja {@code MaceAir.displayedFor}, que pasa el alcance por
 * {@code HalberdSweep.reachFor}. Si esa capa devolviera lo mismo para las dos posturas, el
 * marcador mentiria con los otros dos numeros correctos -- exactamente el caso del playtest.</p>
 *
 * <p>Una por cambio y no por frame: el HUD dibuja sesenta veces por segundo y una linea por frame
 * es un archivo de log que nadie lee. La clave es el sitio de dibujo, asi que la HUD y el cono del
 * mundo llevan su cuenta por separado.</p>
 */
final class ReachTrace {

    private static final Map<String, String> LAST = new HashMap<>();
    private static final Map<String, Integer> CALLS = new HashMap<>();

    private ReachTrace() {
    }

    static void log(String where, ReachProfile reach) {
        if (!com.cortes.combat.CombatTrace.on()) {
            return;
        }
        if (reach == null) {
            return;
        }
        String value = reach.distance() + "/" + reach.horizontalAngle()
                + "x" + reach.verticalAngle();
        if (value.equals(LAST.put(where, value))) {
            return;
        }
        com.cortes.combat.CortesCombat.LOGGER.info("[cono] {} alcance={}", where, value);
    }

    /**
     * Latido del sitio de dibujo: <b>cada cuantas llamadas</b> y con que animo. (o_o)
     *
     * <p><b>Existe porque "una sola linea" es ambiguo.</b> Cero lineas puede ser "el numero no
     * cambia" o "este {@code render} no se llama nunca", y son dos bugs opuestos: uno es un widget
     * congelado, el otro es un widget que no se dibuja. El contador distingue: si sigue subiendo,
     * el sitio corre; si se congela, el sitio se fue por una de sus puertas de salida y lo que hay
     * que mirar es el detalle que imprime al lado.</p>
     */
    static void note(String where, String detail) {
        if (!com.cortes.combat.CombatTrace.on()) {
            return;
        }
        int calls = CALLS.merge(where, 1, Integer::sum);
        if (calls != 1 && calls % 40 != 0) {
            return;
        }
        com.cortes.combat.CortesCombat.LOGGER.info("[cono] {} llamada#{} {}", where, calls, detail);
    }
}
