package com.cortes.combat.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * El RenderType del cosmos para <b>modelos de item</b>: la misma pila de capas del portal que el
 * bloque, pero con el formato de vertice de los items (NEW_ENTITY). (o_o)
 *
 * <p>Se registra como tipo nombrado {@code cortescombat:astral} para que el JSON del modelo
 * (el ítem del Residuo en la hotbar y el cristal del Colimador) lo pida con
 * {@code "render_type": "cortescombat:astral"}. El shader lo carga
 * {@link ResiduoAstralRenderer#onRegisterShaders} en su copia NEW_ENTITY. (^_^)</p>
 */
public final class AstralRenderTypes {

    private static RenderType item;

    private AstralRenderTypes() {
    }

    /** El RenderType de item, creado una vez: shader proyectivo, textura de estrellas y opaco. (o_o) */
    public static synchronized RenderType item() {
        if (item == null) {
            item = RenderType.create("cortescombat_astral_item",
                    DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                    RenderType.CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(
                                    ResiduoAstralRenderer::itemShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    ResiduoAstralRenderer.TEXTURE, false, false))
                            .createCompositeState(false));
        }
        return item;
    }
}
