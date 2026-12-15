package com.cortes.combat.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Desfase Astral: el cuerpo queda medio fuera del plano y todo lo que le pegue pega mas. (o_o)
 *
 * <p><b>El efecto es la marca visible; la cuenta vive en el handler.</b> Diez puntos porcentuales
 * de dano recibido por nivel, hasta cinco niveles, y el rayo sube un nivel cada dos segundos y
 * medio. El numero y los plazos estan en {@code AstralRules}, puros y con test. (^_^)</p>
 *
 * <p>Sin logica de tick propia: el bono se aplica en {@code LivingDamageEvent.Pre} (1.21.1) o
 * {@code LivingDamageEvent} (1.20.1), <b>despues de la armadura y la resistencia</b>, porque el
 * momento en que el cuerpo cobra es del evento y no del efecto, y multiplicar el golpe crudo
 * dejaba el bono dentro de la reduccion. La marca visible sobre el cuerpo la dibuja
 * {@code DesfaseAura} en el cliente. (o_o)</p>
 */
public class DesfaseAstralEffect extends MobEffect {

    public DesfaseAstralEffect() {
        super(MobEffectCategory.HARMFUL, 0x7A0A16);
    }
}
