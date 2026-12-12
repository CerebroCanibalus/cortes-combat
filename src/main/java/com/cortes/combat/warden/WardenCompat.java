package com.cortes.combat.warden;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * La compatibilidad del mixin del olfato: si no se aplico, se avisa y se sigue. (o_o)
 *
 * <p><b>El mixin nunca puede tumbar el juego por culpa de otro mod.</b> El gate del olfato se
 * inyecta en {@code WardenEntitySensor#doTick} con {@code require = 0}: si otro mod renombro,
 * reemplazo o reescribio ese metodo, la inyeccion no se aplica y Mixin lo deja pasar en vez de
 * crashear. Lo que queda es que el Warden vuelve a oler; este holder lo DETECTA (el mixin marca el
 * flag al correr, y si nunca corrio el flag queda en falso) y escribe un error claro una sola vez.
 * (^_^)</p>
 *
 * <p><b>La deteccion es por uso, no por reflexion.</b> El mixin llama a {@link
 * #markSmellGateApplied()} en cada tick del sensor; el motor lo consulta a los cien ticks de un
 * Warden. Si el sensor corre, el flag esta prendido; si un mod lo saco de la lista de sensores del
 * Warden, no corre, y el motor reporta. Mas barato y mas honesto que espiar la clase. (o_o)</p>
 */
public final class WardenCompat {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /** Lo prende el mixin la primera vez que corre. (o_o) */
    private static volatile boolean smellGateApplied;

    /** Para no repetir el error en cada Warden ni en cada tick. (o_o) */
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private WardenCompat() {
    }

    /** Lo llama el mixin en cada {@code WardenEntitySensor#doTick}. (o_o) */
    public static void markSmellGateApplied() {
        smellGateApplied = true;
    }

    /**
     * Una vez: si el gate no se engancho, avisa claro y sigue con el olfato de vanilla. (o_o)
     *
     * <p><b>No mata nada.</b> El rework entero (aggro, fatiga, invocacion) funciona sin el gate; lo
     * unico que se pierde es que el Warden deje de olerte en la fase 1. El mensaje nombra la causa
     * probable para que el jugador sepa que es un mod incompatible y no un bug nuestro.</p>
     */
    public static void reportIfMissing() {
        if (smellGateApplied) {
            return;
        }
        if (REPORTED.compareAndSet(false, true)) {
            LOG.error("[warden] el gate del olfato NO se aplico: el mixin de WardenEntitySensor no "
                    + "corrio (posible mod incompatible con el olfato del Warden). Se usa el olfato "
                    + "de vanilla; el resto del rework del Warden sigue funcionando.");
        }
    }
}
