package com.cortes.combat.client;

import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Si nuestro viewmodel de primera persona está realmente dibujando, y el aviso -una sola vez
 * por sesión- cuando otro mod se quedó con el viewmodel.
 *
 * <p><b>No es un detector de mods, es un detector de resultado.</b> Nuestro viewmodel se cuelga de
 * un punto <em>dentro</em> de {@code ItemInHandRenderer#renderArmWithItem}; un mod de
 * reanimación que envuelve y cancela ese método gana por construcción (que es lo que queremos:
 * la intención del jugador manda), y lo único que se puede observar desde nuestro lado es que el
 * seam no se ejecutó. Se mira el contador de frames, no una lista de nombres. (o_o)</p>
 *
 * <h2>Por qué esto además decide el swing de vanilla</h2>
 *
 * <p>{@code SwingInputHandler} solo llama a {@code player.swing()} cuando el perfil NO es dueño
 * del tajo, para no animar dos veces. Si otro mod cancela nuestro viewmodel, esa condición deja
 * al jugador sin ninguna de las dos animaciones: la nuestra no corre y la de vanilla no se pide.
 * El arma se queda en idle al golpear (y minar sí anima, porque va por otro camino). La pregunta
 * honesta es "¿está dibujando el nuestro?", y eso es {@link #oursIsDrawing()}.</p>
 */
public final class ViewmodelOwner {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /** Lo que se espera antes de sospechar: medio segundo de manos dibujándose sin nuestro seam. */
    private static final int TICKS_BEFORE_SUSPICION = 100;

    /** Cuántos ticks se considera que el último frame visto sigue siendo "ahora". */
    private static final int DRAWING_GRACE_TICKS = 5;

    /** Reloj de ticks de cliente: el único que va a avanzar siempre, haya seam o no. */
    private static long clock;
    private static long lastFrames = -1L;
    private static long lastFrameAt = -1_000L;

    private static int ticksHolding;
    private static long baseline = -1L;
    private static boolean announced;

    private ViewmodelOwner() {
    }

    /** Una vez por tick de cliente, al lado del resto del trabajo de cliente. (o_o) */
    public static void tick(Minecraft mc) {
        clock++;
        long frames = ItemViewModel.FRAMES.get();
        if (frames != lastFrames) {
            lastFrames = frames;
            lastFrameAt = clock;
        }
        if (announced) {
            return;
        }
        if (mc.player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()
                || mc.player.getMainHandItem().isEmpty()) {
            ticksHolding = 0;
            baseline = -1L;
            return;
        }
        if (baseline < 0) {
            baseline = frames;
        }
        if (frames > baseline) {
            // Nuestro seam corre: no hay nada que avisar.
            announced = true;
            return;
        }
        if (++ticksHolding < TICKS_BEFORE_SUSPICION) {
            return;
        }
        announced = true;
        LOG.info("[viewmodel] otro mod reanima la primera persona: nuestras poses no corren."
                + " Para recuperar las nuestras en todas nuestras armas, pon `cortescombat:` en"
                + " la blacklist de items de ese mod (cada familia tiene su propia animacion);"
                + " viewModelMotion sigue apagando las nuestras todas.");
    }

    /** Nuestro seam corrió hace nada: el viewmodel propio está dibujando. (o_o) */
    public static boolean oursIsDrawing() {
        return clock - lastFrameAt <= DRAWING_GRACE_TICKS;
    }

    /**
     * Otro mod se quedó con la mano en primera persona: ni nuestro viewmodel ni su swing.
     *
     * <p>En tercera persona devuelve {@code false}: ahí no dibujamos el viewmodel y la regla de
     * siempre (el perfil dueño del tajo lo apaga) no cambia. (o_o)</p>
     */
    public static boolean foreignOwnsTheHand() {
        Minecraft mc = Minecraft.getInstance();
        return mc.options.getCameraType().isFirstPerson() && !oursIsDrawing();
    }
}
