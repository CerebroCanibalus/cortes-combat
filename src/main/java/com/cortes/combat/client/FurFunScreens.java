package com.cortes.combat.client;

import net.minecraft.client.Minecraft;

/** Abre las pantallas de la broma desde los handlers de paquetes. (o_o) */
public final class FurFunScreens {

    private FurFunScreens() {
    }

    public static void openClassSelect() {
        Minecraft.getInstance().setScreen(new HeroClassScreen());
    }

    public static void openVendor() {
        Minecraft.getInstance().setScreen(new VendorScreen());
    }

    public static void openCredits() {
        Minecraft.getInstance().setScreen(new CreditsScreen());
    }
}
