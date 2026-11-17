package com.cortes.combat.net;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;

import io.netty.buffer.ByteBuf;

/**
 * The balance of one item, as the server resolved it.
 *
 * <p><b>Why this travels at all.</b> The balance lives in the server's config: a file per
 * group, with the numbers the weapons fight with. The client has its own config folder, and
 * unless the player copies the files by hand, the client reads the defaults while the server
 * reads the edited ones. The tooltip then says "reach 3.6" where the swing reaches 4.2 -- and
 * the tooltip is the only place the player can check what the weapon does.</p>
 *
 * <p><b>So the server tells the client the numbers of the item it is holding.</b> The client
 * asks for one item at a time and only for the ones it is about to show, so the traffic is a
 * handful of small messages and not a copy of the whole configuration.</p>
 *
 * <p><b>Pure, like every other thing that travels.</b> No Minecraft type in here, only the
 * five records the combat system already speaks, and the order in which they are written --
 * which is what lets a bare-JVM test send them and read them back.</p>
 */
public record BalanceSync(String itemId,
                           WeaponProfile profile,
                           ReachProfile reach,
                           ChargeProfile charge,
                           SpecialType special,
                           KnockbackProfile knockback,
                           ReachProfile shotReach) {

    /** The write, in the order the read expects it. */
    public static void encode(ByteBuf buf, BalanceSync sync) {
        writeString(buf, sync.itemId());
        writeString(buf, sync.profile().id());
        writeString(buf, sync.special().id());
        buf.writeBoolean(sync.charge().canCharge());
        buf.writeFloat(sync.charge().bonus());
        buf.writeInt(sync.charge().fullChargeTicks());
        buf.writeFloat(sync.reach().distance());
        buf.writeFloat(sync.reach().horizontalAngle());
        buf.writeFloat(sync.reach().verticalAngle());
        buf.writeFloat(sync.knockback().horizontal());
        buf.writeFloat(sync.knockback().vertical());
        buf.writeFloat(sync.shotReach().distance());
        buf.writeFloat(sync.shotReach().horizontalAngle());
        buf.writeFloat(sync.shotReach().verticalAngle());
    }

    /** The read, in the same order. */
    public static BalanceSync decode(ByteBuf buf) {
        String itemId = readString(buf);
        WeaponProfile profile = profileById(readString(buf));
        SpecialType special = specialById(readString(buf));
        boolean canCharge = buf.readBoolean();
        float bonus = buf.readFloat();
        int ticks = buf.readInt();
        float distance = buf.readFloat();
        float coneH = buf.readFloat();
        float coneV = buf.readFloat();
        float knockH = buf.readFloat();
        float knockV = buf.readFloat();
        float shot = buf.readFloat();
        float shotH = buf.readFloat();
        float shotV = buf.readFloat();
        return new BalanceSync(itemId, profile,
                new ReachProfile(distance, coneH, coneV),
                new ChargeProfile(canCharge, bonus, ticks),
                special,
                new KnockbackProfile(knockH, knockV),
                new ReachProfile(shot, shotH, shotV));
    }

    /** A string, written with netty's own primitives. */
    public static void encodeId(ByteBuf buf, String value) {
        writeString(buf, value);
    }

    /** The other half of {@link #encodeId}. */
    public static String decodeId(ByteBuf buf) {
        return readString(buf);
    }

    /**
     * A string, written with netty's own primitives.
     *
     * <p><b>Not {@code writeUtf}: that is Minecraft's, and this class is pure.</b> The length
     * goes first, in bytes, and the bytes are UTF-8 -- the same encoding on both legs, and a
     * length that counts bytes and not characters (a string with an accent is longer in bytes
     * than in characters, and a reader that counted characters would cut it in half).</p>
     */
    private static void writeString(ByteBuf buf, String value) {
        byte[] bytes = value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    /** The other half of {@link #writeString}. */
    private static String readString(ByteBuf buf) {
        int length = buf.readInt();
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    /** By id and not by {@code valueOf}: the name written in the file is the id. */
    static WeaponProfile profileById(String id) {
        for (WeaponProfile profile : WeaponProfile.values()) {
            if (profile.id().equals(id)) {
                return profile;
            }
        }
        return WeaponProfile.NONE;
    }

    /** By id, the same way. */
    static SpecialType specialById(String id) {
        for (SpecialType special : SpecialType.values()) {
            if (special.id().equals(id)) {
                return special;
            }
        }
        return SpecialType.NONE;
    }
}
