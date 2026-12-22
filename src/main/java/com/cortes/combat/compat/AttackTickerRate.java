package com.cortes.combat.compat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * La velocidad de ataque que <b>cualquier</b> mod imponga subiendo el contador de carga de
 * vanilla, medida y no preguntada.
 *
 * <p><b>Por qué no hay un módulo por mod.</b> El puente anterior nombraba a ImprovableSkills y
 * leía su nivel por reflexión: una lista que crece con cada mod y que se rompe en silencio
 * cuando el mod cambia un nombre. Lo que el juego sí expone es el contador
 * ({@code attackStrengthTicker}), el único estado que vanilla consulta para saber si el golpe
 * ya está listo: si un mod lo acelera, se ve en su delta. La cuenta vive en
 * {@link TickerDelta}; acá solo se guarda por jugador. (o_o)</p>
 *
 * <p><b>Se mide cuando alguien pregunta, no en cada tick.</b> El intervalo de ataque se consulta
 * en el golpe y en el HUD, y el contador acumula solo: entre dos consultas, {@code delta/ticks}
 * ya da la velocidad promedio, con el reinicio de un golpe descartado por salto negativo. Un
 * hook de tick costaba un {@code get}, un {@code put} y una asignación por jugador por tick en
 * los dos lados para un dato que cambia lento; esto cuesta un {@code get} en un camino que ya
 * corre. Sin asignaciones después de la primera muestra: el estado es mutable.</p>
 */
public final class AttackTickerRate {

    private static final Map<UUID, Sample> SAMPLES = new ConcurrentHashMap<>();

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    /** El último contador visto, el tick en que se vio y el promedio de su subida. */
    private static final class Sample {
        int lastTicker;
        long lastTick;
        double gain = 1.0D;
        double logged = 1.0D;
    }

    private AttackTickerRate() {
    }

    /** Lo que se multiplica al intervalo de ataque: 1.0 sin ningún mod acelerando. (o_o) */
    public static double multiplier(LivingEntity holder) {
        if (!(holder instanceof Player player)) {
            return 1.0D;
        }
        return TickerDelta.factor(observe(player));
    }

    private static double observe(Player player) {
        int ticker = ((com.cortes.combat.mixin.LivingEntityTickerAccessor) player)
                .cortescombat$attackStrengthTicker();
        long now = player.level().getGameTime();
        Sample sample = SAMPLES.get(player.getUUID());
        if (sample == null) {
            sample = new Sample();
            sample.lastTicker = ticker;
            sample.lastTick = now;
            SAMPLES.put(player.getUUID(), sample);
            return 1.0D;
        }
        long elapsed = now - sample.lastTick;
        if (elapsed <= 0) {
            // Varias consultas por tick (el HUD pregunta por frame): nada nuevo que medir. (o_o)
            return sample.gain;
        }
        int delta = ticker - sample.lastTicker;
        sample.lastTicker = ticker;
        sample.lastTick = now;
        sample.gain = TickerDelta.smooth(sample.gain, TickerDelta.averageGain(delta, elapsed));
        announce(sample);
        return sample.gain;
    }

    /** Una línea cuando el factor cambia de verdad y la traza está prendida. (o_o) */
    private static void announce(Sample sample) {
        double factor = TickerDelta.factor(sample.gain);
        if (Math.abs(factor - sample.logged) < 0.05D || !com.cortes.combat.CombatTrace.on()) {
            return;
        }
        sample.logged = factor;
        LOG.info("[compat] ataque acelerado: intervalo x{} (medido sobre el contador de carga)",
                String.format(java.util.Locale.ROOT, "%.2f", factor));
    }

    /** Una sesión nueva no hereda el promedio de la anterior. (o_o) */
    public static void clear(Player player) {
        if (player != null) {
            SAMPLES.remove(player.getUUID());
        }
    }
}
