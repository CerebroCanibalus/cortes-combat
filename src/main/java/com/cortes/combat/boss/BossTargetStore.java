package com.cortes.combat.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/**
 * La tabla de amenaza y el lock en el NBT de la entidad: <b>sobreviven al chunk</b>. (o_o)
 *
 * <p><b>No es un mapa estatico.</b> La regla del proyecto veta el estado de gameplay compartido
 * entre entidades; esto vive en el {@code persistentData} de cada jefe, como la fase del Warden. El
 * puente lee y escribe en los momentos de muestreo y de golpe, no por tick. (o_o)</p>
 *
 * <p>Los UUID se guardan como texto a proposito: es estable entre versiones y no depende de
 * {@code NbtUtils}. La lista se poda en el puente, asi que el NBT no crece sin control. (o_o)</p>
 */
public final class BossTargetStore {

    private static final String TABLE_KEY = "cortescombat_boss_threat";
    private static final String LOCK_ID_KEY = "cortescombat_boss_lock_id";
    private static final String LOCK_UNTIL_KEY = "cortescombat_boss_lock_until";

    private BossTargetStore() {
    }

    /** La tabla guardada, o una vacia si el jefe es nuevo. (o_o) */
    public static ThreatTable read(Entity boss) {
        ThreatTable table = new ThreatTable();
        CompoundTag data = boss.getPersistentData();
        if (!data.contains(TABLE_KEY, Tag.TAG_LIST)) {
            return table;
        }
        ListTag list = data.getList(TABLE_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            ThreatEntry entry = readEntry(tag);
            if (entry != null) {
                table.put(entry);
            }
        }
        return table;
    }

    public static void write(Entity boss, ThreatTable table) {
        ListTag list = new ListTag();
        for (ThreatEntry entry : table.entries()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", entry.id().toString());
            tag.putString("kind", entry.kind().name());
            if (entry.owner() != null) {
                tag.putString("owner", entry.owner().toString());
            }
            tag.putInt("threat", entry.threat());
            tag.putLong("damage", entry.lastDamage());
            tag.putLong("seen", entry.lastSeen());
            tag.putDouble("distance", entry.distance());
            tag.putBoolean("visible", entry.visible());
            list.add(tag);
        }
        boss.getPersistentData().put(TABLE_KEY, list);
    }

    /** A quien esta lockeado el jefe, o {@code null}. (o_o) */
    public static UUID lockTarget(Entity boss) {
        String id = boss.getPersistentData().getString(LOCK_ID_KEY);
        if (id.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public static long lockUntil(Entity boss) {
        return boss.getPersistentData().getLong(LOCK_UNTIL_KEY);
    }

    public static void setLock(Entity boss, UUID target, long until) {
        CompoundTag data = boss.getPersistentData();
        data.putString(LOCK_ID_KEY, target.toString());
        data.putLong(LOCK_UNTIL_KEY, until);
    }

    public static void clearLock(Entity boss) {
        CompoundTag data = boss.getPersistentData();
        data.remove(LOCK_ID_KEY);
        data.remove(LOCK_UNTIL_KEY);
    }

    /** Se cerro la pelea: no queda ni tabla ni lock. (o_o) */
    public static void clear(Entity boss) {
        clearLock(boss);
        boss.getPersistentData().remove(TABLE_KEY);
    }

    private static ThreatEntry readEntry(CompoundTag tag) {
        String id = tag.getString("id");
        if (id.isEmpty()) {
            return null;
        }
        ThreatKind kind;
        try {
            kind = ThreatKind.valueOf(tag.getString("kind"));
        } catch (IllegalArgumentException ex) {
            return null;
        }
        String owner = tag.getString("owner");
        try {
            return new ThreatEntry(UUID.fromString(id), kind,
                    owner.isEmpty() ? null : UUID.fromString(owner),
                    tag.getInt("threat"), tag.getLong("damage"), tag.getLong("seen"),
                    tag.getDouble("distance"), tag.getBoolean("visible"));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
