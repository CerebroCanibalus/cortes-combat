package com.cortes.combat.client;

import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.RangedState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;

/**
 * Lo que el cliente sabe sobre "estoy apuntando con un arma a distancia", una vez por tick.
 *
 * <p><b>Los tres hechos se leen aca y la tabla vive en {@link RangedState}.</b> Este archivo es
 * el unico que toca el juego: el arco tensandose ({@code isUsingItem} + {@link BowItem}), la
 * ballesta cargada ({@link CrossbowItem#isCharged}), y el arcabuz listo (la recamara del estado
 * que ya mantiene {@link ArcabuzFuseState}). La respuesta se cachea por tick porque la pregunta
 * se hace por frame desde el HUD, y leer tres slots sesenta veces por segundo es trabajo que no
 * cambia nada. (o_o)</p>
 *
 * <h2>El arco cuenta aunque no haya flechas</h2>
 *
 * <p>Vanilla deja tensar el arco sin flechas -- lo que falta es el disparo, no la tension -- asi
 * que "esta cargando" es {@code isUsingItem} y no "puede disparar". La linea del preview sigue
 * necesitando flechas (una prediccion de un tiro que no existe seria mentira); la mira apagada
 * no, porque el jugador igual esta apuntando. (⌒‿⌒)</p>
 */
public final class RangedAim {

    private static RangedState.Kind kind = RangedState.Kind.NONE;

    private RangedAim() {
    }

    /** Una vez por tick de cliente, desde {@code ClientTasks}. */
    public static void tick(Minecraft minecraft) {
        kind = classify(minecraft == null ? null : minecraft.player);
    }

    /** La lectura de los tres hechos. Separada del cache para que `/cc` pueda preguntarla. */
    static RangedState.Kind classify(LocalPlayer player) {
        if (player == null) {
            return RangedState.Kind.NONE;
        }
        boolean drawingBow = player.isUsingItem()
                && player.getUseItem().getItem() instanceof BowItem;
        // **Las dos manos cuentan.** Con una ballesta en cada mano el jugador apunta con la que
        // este cargada, y la crosshair no puede quedarse encendida solo por la de la main. (o_o)
        boolean chargedCrossbow = CrossbowItem.isCharged(player.getMainHandItem())
                || CrossbowItem.isCharged(player.getOffhandItem());
        // **El arma tiene que estar en la mano.** `chamberVisible` sigue siendo cierto mientras
        // quema la mecha aunque el jugador haya cambiado de slot, y una mira apagada con una
        // espada en la mano seria el peor de los dos mundos. (o_o)
        boolean gunInHand = WeaponData.arcabuzState(player.getMainHandItem()) != null;
        boolean loadedGun = gunInHand && ArcabuzFuseState.chamberVisible();
        return RangedState.classify(drawingBow, chargedCrossbow, loadedGun);
    }

    /** Si la crosshair tiene que desaparecer entera ahora. */
    public static boolean hidesCrosshair() {
        return RangedState.hidesCrosshair(kind,
                ClientConfig.HUD_HIDE_CROSSHAIR_WHEN_AIMING.get());
    }

    /** El estado crudo, para el diagnostico. */
    public static RangedState.Kind kind() {
        return kind;
    }

    /** Cambio de mundo o de jugador: nada se arrastra. */
    public static void reset() {
        kind = RangedState.Kind.NONE;
    }
}
