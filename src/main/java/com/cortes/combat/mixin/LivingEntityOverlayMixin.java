package com.cortes.combat.mixin;

import com.cortes.combat.client.DamageFlash;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Elige <b>la fila</b> del flash: el impacto negro, despuÃ©s el rojo, y blanco al morir.
 *
 * <h2>El seam, y por quÃ© es una sola lÃ­nea</h2>
 *
 * <p>Verificado en las fuentes de 21.1.250, el juego decide el flash entero acÃ¡:</p>
 *
 * <pre>public static int getOverlayCoords(LivingEntity e, float u) {
 *     return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(e.hurtTime &gt; 0 || e.deathTime &gt; 0));
 * }</pre>
 *
 * <p>El entero que devuelve lleva una columna y una fila, y {@code pack(int, int)} acepta cualquier
 * fila -- no sÃ³lo las dos que {@code v(boolean)} sabe nombrar. <b>Eso es lo que permite tener una
 * paleta propia sin tocar nada de vanilla.</b></p>
 *
 * <h2>La columna es cero en el rojo, y la elige la curva en el blanco</h2>
 *
 * <p>El rojo y el impacto usan la <b>columna 0</b>, que es la que el playtest aprobÃ³. La columna es
 * el eje que rompiÃ³ el efecto cuando se la usÃ³ para escalar la intensidad, asÃ­ que ahÃ­ se queda
 * quieta: <b>esos dos se controlan por fila.</b></p>
 *
 * <p>El blanco de la muerte es la excepciÃ³n y por necesidad: su <b>fila</b> es la de vanilla
 * ({@code WHITE_OVERLAY_V}, la 10) y lo que cambia es <b>cuÃ¡nto</b>, que en esa fila se lee por
 * columna. La columna sale de {@link DamageFlash#whiteColumn}, pura y en 0..15 -- y ese rango es
 * justamente lo que faltaba: ver el javadoc de allÃ¡, donde estÃ¡ el {@code pack} que aplicaba
 * {@code u()} dos veces y mandaba el muestreo a 225 en una textura de 16.</p>
 *
 * <h2>La muerte gana sobre el herido</h2>
 *
 * <p>Cuando un cuerpo se estÃ¡ muriendo puede tener {@code hurtTime} y {@code deathTime} a la vez, y
 * las dos piden un flash distinto. <b>La muerte gana</b> porque son dos hechos distintos: herido es
 * "te peguÃ©", muriendo es "se terminÃ³" -- y el segundo es mÃ¡s importante y mÃ¡s corto (veinte ticks).
 * Sin la prioridad, un remate mostrarÃ­a el rojo del golpe y el blanco no se verÃ­a nunca, que es
 * exactamente el bug de "algo puesto y nadie dibujÃ¡ndolo" que este proyecto ya pagÃ³ varias veces.</p>
 *
 * <p>Y si no estÃ¡ ni herido ni muriendo, el valor de vanilla pasa sin tocarse: el caso por defecto no
 * tiene rama a propÃ³sito.</p>
 */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityOverlayMixin {

    @Inject(require = 1, method = "getOverlayCoords", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$ourFlash(LivingEntity entity, float vanillaU,
                                              CallbackInfoReturnable<Integer> cir) {
        if (entity.hurtTime <= 0) {
            // **El cadaver, y el rojo que nadie pidio.**
            //
            // Con `hurtTime` en cero la version anterior dejaba pasar el valor de vanilla -- y el de
            // vanilla es ROJO, porque `v(hurtTime > 0 || deathTime > 0)` mira tambien `deathTime`.
            // Y `deathTime` SI avanza en el cliente: el reloj lo arranca `isDeadOrDying()`, que lee
            // `getHealth()`, y la vida si viaja. O sea que el cadaver se quedaba con la fila roja los
            // veinte ticks de la animacion de muerte -- y el playtest lo reporto exactamente asi:
            // *"al morir se ve full rojo"*.
            //
            // **El blanco es lo que el diseno pide para la muerte, y ahora cubre la animacion entera.**
            // Antes solo entraba en los ultimos dos ticks de `hurtTime` (la curva de `whiteForDeath`,
            // que mide lo que le queda al GOLPE); aca el golpe ya se fue y lo que queda es el cuerpo
            // cayendose, asi que va con la columna fija.
            if (entity.getHealth() <= 0.0F) {
                cir.setReturnValue(OverlayTexture.pack(DamageFlash.DEATH_WHITE_COLUMN,
                        OverlayTexture.WHITE_OVERLAY_V));
            }
            return;
        }
        // **El blanco de la muerte se decide con `getHealth()` y NO con `deathTime`.** Verificado con
        // javap: `deathTime` no esta en `defineSynchedData`, asi que el cliente vale cero siempre y el
        // blanco no se dibujo nunca. `hurtTime` si llega, por `ClientboundHurtAnimationPacket`.
        //
        // **Y entra al final, despues del rojo**: el golpe mortal es negro (un tick), despues rojo, y
        // el blanco es lo ultimo. Es el orden que se pidio. Compararlo contra DEATH_WHITE_TICKS y no
        // contra un reloj aparte es lo que hace que los dos usen el mismo contador.
        if (entity.getHealth() <= 0.0F && entity.hurtTime <= DamageFlash.DEATH_WHITE_TICKS) {
            cir.setReturnValue(OverlayTexture.pack(DamageFlash.whiteColumn(entity.hurtTime),
                    OverlayTexture.WHITE_OVERLAY_V));
            return;
        }
        // La fila decide el color y el tiempo; la columna queda en cero. Ver el javadoc.
        cir.setReturnValue(OverlayTexture.pack(0, DamageFlash.rowFor(entity.hurtTime)));
    }
}
