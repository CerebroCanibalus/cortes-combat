package com.cortes.combat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * La advertencia de la broma va ANTES de entrar al mundo: al cargar un mundo existente (desde la
 * lista de mundos o por Quick Play) sale una confirmacion que avisa que todos los mobs seran
 * reemplazados por furros. "Volver" regresa a la pantalla anterior sin cargar nada; "Entrar
 * igual" sigue con la carga real. (o_o)
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsFurFunMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    /** El jugador ya confirmo: la siguiente llamada a {@code openWorld} es la de verdad. (o_o) */
    @Unique
    private boolean cortescombat$jokeConfirmed;

    @Inject(method = "openWorld", at = @At("HEAD"), cancellable = true, require = 1)
    private void cortescombat$warnJokeBeforeEntering(String worldName, Runnable onFail, CallbackInfo ci) {
        if (this.cortescombat$jokeConfirmed) {
            this.cortescombat$jokeConfirmed = false;
            return;
        }
        ci.cancel();
        Screen previous = this.minecraft.screen;
        WorldOpenFlows self = (WorldOpenFlows) (Object) this;
        this.minecraft.setScreen(new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        this.cortescombat$jokeConfirmed = true;
                        self.openWorld(worldName, onFail);
                    } else {
                        this.minecraft.setScreen(
                                previous instanceof SelectWorldScreen ? previous : new TitleScreen());
                    }
                },
                Component.translatable("screen.cortescombat.furfun.warning.title"),
                Component.translatable("screen.cortescombat.furfun.warning.body"),
                Component.translatable("screen.cortescombat.furfun.warning.confirm"),
                Component.translatable("screen.cortescombat.furfun.warning.cancel")));
    }
}
