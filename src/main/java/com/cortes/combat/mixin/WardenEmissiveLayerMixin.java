package com.cortes.combat.mixin;

import com.cortes.combat.client.DamageFlash;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.WardenEmissiveLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Las capas que BRILLAN del Warden <b>se tinen</b> con el flash, no se apagan. (o_o)
 *
 * <h2>El bug que se ve</h2>
 *
 * <p>{@code WardenEmissiveLayer.render} pide el overlay con
 * {@code LivingEntityRenderer.getOverlayCoords(livingEntity, 0.0F)} y lo mete en los cuatro vertices
 * del brillo. {@code renderToBuffer} multiplica la textura por ese overlay, y ahi esta el choque:
 * nuestro flash escribe un <b>frame negro</b> de tres ticks y un rojo fuerte despues
 * ({@link com.cortes.combat.client.DamageFlash}). Con el alpha del cuerpo (0x20), el shader deja
 * pasar un octavo de la textura: el negro <b>apaga el brillo del todo</b> y el rojo lo tine de rojo
 * entero. El spot de la cabeza o el corazon desapareciendo un instante se leen como un shader roto,
 * no como un golpe.</p>
 *
 * <h2>La regla, y por que no es "sin flash"</h2>
 *
 * <p><b>Emisivo significa luz propia: un golpe no la apaga, la visita.</b> La primera version devolvia
 * {@code NO_OVERLAY} y el brillo quedaba perfecto pero <em>sordo</em> al dano, que en un jefe se lee
 * como que el golpe no entro. Ahora la capa usa sus propias filas -- {@code DamageFlash}
 * {@code EMISSIVE_*} -- con alpha 0xC0: <b>tres cuartos de la luz sobreviven y el cuarto restante es
 * el color del flash</b>. El cuerpo sigue inundandose de rojo; el brillo se enrojece con el. Las dos
 * cosas se leen a la vez, que es lo que se pidio ("que se combine bien").</p>
 *
 * <h2>Por que {@code @Redirect} y no un evento</h2>
 *
 * <p>No hay evento para "este layer pide el overlay": la llamada esta dentro del render de una clase
 * de vanilla, y la jerarquia del proyecto ya deja el mixin para justo esto. Es un redirect de <b>una
 * llamada</b>, sin reescribir el metodo ni mirar sus otros argumentos. Si Mojang cambia la clase, el
 * injector falla <b>al arrancar</b> ({@code require} por defecto) en vez de dejar el brillo
 * desapareciendo en silencio. (o_o)</p>
 */
@Mixin(WardenEmissiveLayer.class)
public class WardenEmissiveLayerMixin {

    /**
     * El overlay de las capas emisivas: la fila tenue del flash, o ninguna. (o_o)
     *
     * <p>Los dos argumentos son los del objetivo y <b>no se usan</b>: el cuerpo del Warden y el
     * progreso del blanco no son la pregunta aca, el reloj del golpe si. La firma tiene que coincidir
     * con {@code getOverlayCoords(LivingEntity, float)} o el injector no engancha.</p>
     */
    @Redirect(require = 1, 
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getOverlayCoords(Lnet/minecraft/world/entity/LivingEntity;F)I"))
    private int cortescombat$glowTintsWithTheFlash(LivingEntity entity, float whiteProgress) {
        int row = DamageFlash.emissiveRow(entity.hurtTime);
        // Sin golpe no hay tinte: el overlay neutro deja el brillo como estaba. (o_o)
        return row < 0 ? OverlayTexture.NO_OVERLAY : OverlayTexture.pack(0, row);
    }
}
