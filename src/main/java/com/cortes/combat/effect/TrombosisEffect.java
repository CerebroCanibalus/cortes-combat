package com.cortes.combat.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Trombosis: lo que deja el zarcillo de sculk desde la ronda del jefe que se apaga. (o_o)
 *
 * <h2>El coagulo no duele, duele moverse</h2>
 *
 * <p><b>La regla es una pregunta que se hace cada pulso, no un veneno ciego.</b> El efecto cobra
 * vida cuando el cuerpo <em>se exige</em>: correr (sprint o velocidad de carrera) o estar en el
 * aire (salto, caida). Quieto no cobra nada, que es exactamente lo contrario de un DoT como el
 * sangrado. La alternativa -- restar vida cada dos segundos pase lo que pase -- castigaria al que
 * esta quieto y perdonaria al que huye, que es al reves de lo que el ataque quiere.</p>
 *
 * <h2>Reemplaza a la lentitud del zarcillo</h2>
 *
 * <p>La pared de brotes frenaba al que la comia, y frenar es quitarle el control al jugador, que es
 * el trabajo del control mental. La Trombosis no toca la velocidad: deja correr, pero cada zancada
 * o salto cuesta vida mientras dura. La contra del ataque sigue siendo el pie; ahora correr tiene
 * precio.</p>
 *
 * <p>{@code HARMFUL} y morado oscuro de coagulo: es un debuff de verdad y tiene que leerse como
 * uno. El icono vive en {@code textures/mob_effect/trombosis.png}.</p>
 *
 * <p><b>El comportamiento vive en el efecto y no en un handler</b> porque el contrato de tick esta
 * en la API del efecto; el gemelo de 1.20.1 cambia una firma y nada mas (ver {@code src/v120}).</p>
 */
public class TrombosisEffect extends MobEffect {

    /** Lo que cobra cada pulso con el cuerpo exigido. Un corazon si se activa solo. (o_o) */
    public static final float DAMAGE = 1.0F;

    /**
     * Cada cuantos ticks se cobra. (o_o)
     *
     * <p>Medio segundo: mas seguido el dano se pierde entre el humo de la pelea, mas espaciado el
     * jugador recorre media pantalla entre pulso y pulso y no lo asocia al movimiento.</p>
     */
    public static final int INTERVAL_TICKS = 10;

    /**
     * La velocidad horizontal a partir de la cual es "correr", al cuadrado. (o_o)
     *
     * <p><b>0,0625 es 0,25 bloques por tick.</b> Caminar es ~0,216 y sprintear ~0,28: el umbral
     * deja pasar el paso tranquilo y cobra la carrera. {@code isSprinting()} se suma porque el
     * jugador puede correr en el aire o contra una pared donde la velocidad no se nota.</p>
     */
    private static final double RUN_SPEED_SQR = 0.0625D;

    public TrombosisEffect() {
        super(MobEffectCategory.HARMFUL, 0x5A1F2E);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        // El cliente no cobra: `hurt` ahi solo mueve la animacion y el efecto se tickea en las dos
        // puntas. El server es el unico que resta vida. (o_o)
        if (entity.level().isClientSide() || !straining(entity)) {
            return true;
        }
        entity.hurt(entity.damageSources().magic(), DAMAGE * (amplifier + 1));
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // El pulso es del cuerpo, no de la duracion: cada medio segundo se pregunta si se movio.
        // Asi la cuenta atras del efecto no tiene que sincronizarse con nada. (o_o)
        return duration % INTERVAL_TICKS == 0;
    }

    /**
     * Si el cuerpo se esta exigiendo: <b>correr o no tocar el piso</b>. (o_o)
     *
     * <p>El agua y las escaleras no cuentan como caida: nadar es esfuerzo pero no impacto, y una
     * escalera no es un salto. La caida libre si: el coagulo no distingue entre subir y bajar.</p>
     */
    private static boolean straining(LivingEntity entity) {
        boolean running = entity.isSprinting()
                || entity.getDeltaMovement().horizontalDistanceSqr() > RUN_SPEED_SQR;
        boolean airborne = !entity.onGround() && !entity.isInWater() && !entity.onClimbable();
        return running || airborne;
    }
}
