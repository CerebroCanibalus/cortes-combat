package com.cortes.combat.furfun;

import java.util.List;

/**
 * Las cuatro clases del Día de los Inocentes: Chud, Bogus, Pingus y Tripalopus. (o_o)
 *
 * <p>Cada una da stats propios (amor máximo, daño, velocidad, armadura) y un arma única del
 * mod: se entrega al elegir la clase y no se craftea. (^o^)</p>
 */
public enum HeroClass {

    /** El clásico: aguanta más besos, pega más fuerte y camina lento. (o_o) */
    CHUD("chud", "cortescombat:iron_martillo", null, 0, 2, 1.0, -0.10, 0.0),

    /** El escurridizo: se llena de amor rapidísimo pero corre. (^o^) */
    BOGUS("bogus", "cortescombat:diamond_daga", null, 0, -2, 0.0, 0.15, 0.0),

    /** El tirador: sale con el arcabuz y ocho firestones. (⌒‿⌒) */
    PINGUS("pingus", "cortescombat:arcabuz", "cortescombat:firestone", 8, 0, -0.5, 0.0, 0.0),

    /** El tanque: catorce corazones de amor, mucha armadura y alabarda lenta. (￣ε￣＠) */
    TRIPALOPUS("tripalopus", "cortescombat:iron_alabarda", null, 0, 4, 2.0, -0.20, 2.0);

    private final String id;
    private final String weaponId;
    private final String extraId;
    private final int extraCount;
    private final int loveBonus;
    private final double attackBonus;
    private final double speedBonus;
    private final double armorBonus;

    HeroClass(String id, String weaponId, String extraId, int extraCount,
              int loveBonus, double attackBonus, double speedBonus, double armorBonus) {
        this.id = id;
        this.weaponId = weaponId;
        this.extraId = extraId;
        this.extraCount = extraCount;
        this.loveBonus = loveBonus;
        this.attackBonus = attackBonus;
        this.speedBonus = speedBonus;
        this.armorBonus = armorBonus;
    }

    public String id() {
        return id;
    }

    /** El arma única del mod que recibe la clase. (o_o) */
    public String weaponId() {
        return weaponId;
    }

    /** El segundo item (munición), o {@code null}. (o_o) */
    public String extraId() {
        return extraId;
    }

    public int extraCount() {
        return extraCount;
    }

    /** Corazones de amor de más (o de menos) sobre la base. (o_o) */
    public int loveBonus() {
        return loveBonus;
    }

    public double attackBonus() {
        return attackBonus;
    }

    public double speedBonus() {
        return speedBonus;
    }

    public double armorBonus() {
        return armorBonus;
    }

    public String nameKey() {
        return "hero.cortescombat." + id;
    }

    public String descKey() {
        return "hero.cortescombat." + id + ".desc";
    }

    /** La clase con ese id, o {@code null} si no existe. (o_o) */
    public static HeroClass byId(String id) {
        if (id == null) {
            return null;
        }
        for (HeroClass hero : values()) {
            if (hero.id.equals(id)) {
                return hero;
            }
        }
        return null;
    }

    public static List<String> ids() {
        return java.util.Arrays.stream(values()).map(HeroClass::id).toList();
    }
}
