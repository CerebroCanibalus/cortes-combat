package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * La vision astral al pisar Residuo Astral: un post-proceso de toda la camara. (o_o)
 *
 * <p>No es una capa de pantalla encima del mundo: es un <b>PostChain</b> que agarra el frame
 * renderizado y lo devuelve distorsionado (espiral, ondulacion, pulso radial y aberracion
 * cromatica severa). Se carga cuando estos parado sobre el bloque y se apaga cuando no; el
 * reloj para la animacion viaja por el uniform {@code AstralTime} (gameTime en segundos), asi
 * que el efecto no depende del {@code Time} de vanilla que se repite cada segundo. (^_^)</p>
 */
public final class AstralVisionEffect {

    private static final ResourceLocation EFFECT =
            ResourceIds.rl("shaders/post/astral_vision.json");

    private static boolean active;

    private AstralVisionEffect() {
    }

    /**
     * Se corre en cada frame antes de que el GameRenderer procese el post-effect. (o_o)
     * La etapa elegida es la misma que usa el haz del Colimador: una vez por frame y todavia
     * dentro del render del nivel.
     */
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
            // Un F3+T deja postEffect en null; el siguiente frame lo vuelve a cargar. (o_o)
            renderer.loadEffect(EFFECT);
            active = true;
            current = renderer.currentEffect();
        }
        if (current != null) {
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            current.setUniform("AstralTime",
                    (float) ((mc.level.getGameTime() + partial) / 20.0D));
        }
    }

    /** Apaga el efecto solo si el que corre es el nuestro, para no pisar otro. (o_o) */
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
