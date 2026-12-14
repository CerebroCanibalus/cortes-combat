package com.cortes.combat.mixin;

import java.util.List;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * La lista de pases de un {@link PostChain}, que en 1.20.1 es privada y no tiene un
 * {@code setUniform} publico como la 1.21.1. (o_o)
 *
 * <p>Sirve solo para escribir el uniform {@code AstralTime} de la vision astral; un accessor y
 * no reflexion, por la misma razon que {@code SlotAccessor}.</p>
 */
@Mixin(PostChain.class)
public interface PostChainAccessor {

    /** Los pases del efecto, en orden de ejecucion. */
    @Accessor("passes")
    List<PostPass> cortescombat$passes();
}
