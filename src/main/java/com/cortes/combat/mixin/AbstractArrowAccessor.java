package com.cortes.combat.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * El accessor de la perforacion de una flecha: <b>un byte privado y una linea</b>.
 *
 * <p><b>Por que hace falta.</b> El modulo de Perno Pesado atraviesa dos cuerpos, y el unico lugar
 * donde 1.21.1 guarda eso es {@code AbstractArrow#setPierceLevel(byte)}, que es {@code private}
 * (verificado con {@code javap}). La jerarquia del proyecto es AT &gt; evento &gt; mixin &gt;
 * reflection: un accessor es la version minima del mixin y no toca comportamiento, asi que es la
 * respuesta correcta y no un atajo. (o_o)</p>
 */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {

    @Invoker("setPierceLevel")
    void cortescombat$setPierceLevel(byte level);
}
