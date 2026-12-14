package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo 1.20.1 del trazo del haz: mismos ocho campos, mismo orden. (o_o) */
public record ColimadorBeamPayload(int owner, double fx, double fy, double fz,
                                   double tx, double ty, double tz, float width) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(owner);
        buf.writeDouble(fx);
        buf.writeDouble(fy);
        buf.writeDouble(fz);
        buf.writeDouble(tx);
        buf.writeDouble(ty);
        buf.writeDouble(tz);
        buf.writeFloat(width);
    }

    public static ColimadorBeamPayload decode(FriendlyByteBuf buf) {
        return new ColimadorBeamPayload(
                buf.readInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat());
    }
}
