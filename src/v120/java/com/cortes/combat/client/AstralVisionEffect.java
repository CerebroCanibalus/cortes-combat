package com.cortes.combat.client;

import com.cortes.combat.mixin.PostChainAccessor;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Gemelo 1.20.1 de la vision astral: mismo PostChain y mismo shader. (o_o)
 *
 * <p>1.20.1 no tiene {@code PostChain.setUniform(nombre, valor)}: el reloj se escribe a mano
 * sobre los pases con el accessor {@link PostChainAccessor}, que es la puerta que el Mixin le
 * abre al campo privado. El resto (cargar, apagar, uniform) es el mismo cuerpo que la 1.21.1.</p>
 */
public final class AstralVisionEffect {

    private static final ResourceLocation EFFECT =
            ResourceIds.rl("shaders/post/astral_vision.json");

    private static boolean active;

    private AstralVisionEffect() {
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GameRenderer renderer = mc.gameRenderer;
        if (mc.level == null || mc.player == null) {
            // Sin mundo no hay Residuo: el ambiente opresivo se corta con la vision. (o_o)
            ResiduoAmbience.update(mc, false);
            if (active) {
                stopIfOurs(renderer);
                active = false;
            }
            return;
        }
        boolean onResidue = standingOnResidue(mc, mc.player);
        ResiduoAmbience.update(mc, onResidue);
        if (!onResidue) {
            if (active) {
                stopIfOurs(renderer);
                active = false;
            }
            return;
        }
        PostChain current = renderer.currentEffect();
        if (!active || current == null || !EFFECT.toString().equals(current.getName())) {
            renderer.loadEffect(EFFECT);
            active = true;
            current = renderer.currentEffect();
        }
        if (current != null) {
            float partial = event.getPartialTick();
            setUniform(current, "AstralTime",
                    (float) ((mc.level.getGameTime() + partial) / 20.0D));
        }
    }

    private static void setUniform(PostChain chain, String name, float value) {
        for (PostPass pass : ((PostChainAccessor) (Object) chain).cortescombat$passes()) {
            pass.getEffect().safeGetUniform(name).set(value);
        }
    }

    private static void stopIfOurs(GameRenderer renderer) {
        PostChain current = renderer.currentEffect();
        if (current == null || EFFECT.toString().equals(current.getName())) {
            renderer.shutdownEffect();
        }
    }

    static boolean standingOnResidue(Minecraft mc, LocalPlayer player) {
        // **Cualquier contacto cuenta: encima, al costado o dentro.** El residuo se atraviesa y
        // el jugador puede estar parado al lado tocandolo; se mira la celda del cuerpo y todas
        // las que toca la caja del jugador, con un margen chico para el roce. (o_o)
        if (mc.level.getBlockState(player.blockPosition()).is(ModBlocks.RESIDUO_ASTRAL.get())) {
            return true;
        }
        var box = player.getBoundingBox().inflate(0.08D);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (mc.level.getBlockState(pos).is(ModBlocks.RESIDUO_ASTRAL.get())) {
                return true;
            }
        }
        return false;
    }
}
