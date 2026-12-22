#!/usr/bin/env python3
"""Suelta una tabla con los stats actuales de todas las armas del mod.

Lee los valores hardcoded (espejo de WeaponFamily/WeaponTables/ArcabuzStats).
Correr:  python tools/stats.py
"""
MATERIAL_BONUS = {
    "Madera": 0.0, "Piedra": 1.0, "Cobre": 0.5, "Hierro": 2.0,
    "Oro": 0.0, "Diamante": 3.0, "Netherite": 4.0, "Guardian": 5.0,
}

# Usos puros del tier (WeaponMaterial.uses), antes del factor de familia.
MATERIAL_USES = {
    "Madera": 59, "Piedra": 131, "Cobre": 320, "Hierro": 250,
    "Oro": 190, "Diamante": 1561, "Netherite": 2031, "Guardian": 2200,
}

FAMILIES = [
    # (nombre, base, speed, charge, reach, h_angle, v_angle, kb_h, kb_v, special, durability_factor)
    ("Ropera", 7.0, 2.0, "sin carga", 3.96, 13.65, 16.8, 0.08, 0.015, "Lunge", 0.80),
    ("Alabarda", 5.0, 0.616, "0.6x / 36t", 5.0, 60, 35, 0.45, 0.14, "Multi-hit", 1.25),
    ("Martillo", 3.25, 1.05, "0.6x / 32t", 3.4, 36, 36, 0.55, 0.30, "Escalada", 1.50),
    ("Daga", 1.5, 2.8, "sin carga", 3.335, 36.75, 23.25, 0.098, 0.021, "-", 0.60),
    ("Shotel", 1.5, 1.5, "1.0x / 17t", 2.3625, 75, 25, 0.399, 0.063, "Parry", 0.90),
    ("Guantes", 0.5, 4.25, "sin carga", 2.8, 30, 25, 0.20, 0.04, "Combo x4", 0.70),
]

FAMILY_MATERIALS = {
    "Ropera": ["Piedra", "Cobre", "Hierro", "Oro", "Diamante", "Netherite"],
    "Alabarda": ["Piedra", "Cobre", "Hierro", "Oro", "Diamante", "Netherite"],
    "Martillo": ["Cobre", "Hierro", "Oro", "Diamante", "Netherite"],
    "Daga": ["Madera", "Piedra", "Cobre", "Hierro", "Oro", "Diamante", "Netherite"],
    "Shotel": ["Piedra", "Cobre", "Hierro", "Oro", "Diamante", "Netherite"],
    "Guantes": ["Madera", "Hierro", "Oro", "Diamante", "Netherite", "Guardian"],
}

VANILLA = [
    ("Espada", "vanilla-1.0", 1.6, "-", "-", "-", "-", "-", "-", "rebalance -1.0"),
    ("Hacha", "vanilla-1.5", 0.85, "2.0x / 60t", 3.06, 17.5, 12.5, 0.34, 0.08, "rebalance -1.5"),
    ("Pala", "vanilla-0.5", "vanilla", "0.4x / 28t", 3.3, 42, 36, 1.5015, 0.1716, "rebalance -0.5"),
    ("Azada", "vanilla+1.5", "vanilla", "sin carga", 3.36, 54, 45, 0.06, 0.01, "Multi-hit 6"),
    ("Maza", 14.0, 0.54, "sin carga", 3.4, 30, 40, 0.30, 0.10, "rebalance ->14"),
    ("Tridente", "vanilla x1.25", "vanilla x0.9", "0.5x / 25t", 5.3, 15, 25, 0.30, 0.12, "+25% dmg"),
    ("Arcabuz", 6.0, 1.4, "sin carga", 2.6, 46, 35, 1.10, 0.18, "disparo x3"),
    ("Arco", "x0.80 plena", "carga 16t", "12t draw", "-", "-", "-", "-", "-", "x1.25 vuelo"),
]

def ticks(speed):
    return round(20.0 / speed, 1) if isinstance(speed, (int, float)) else speed

def uses(family, material):
    factor = next(row[10] for row in FAMILIES if row[0] == family)
    if factor == 0.0:
        return 0
    # Math.round de Java: medio punto para arriba, no el redondeo bancario de Python. (o_o)
    return max(1, int(MATERIAL_USES[material] * factor + 0.5))

print("=" * 110)
print("ARMAS DEL MOD (familias)  --  daño final = 1 + familia + material (x0.8 en guantes)")
print("=" * 110)
hdr = ("Familia", "Base", "Vel (ticks)", "Carga", "Alcance", "Cono H/V", "KB H/V", "Especial")
print(f"{hdr[0]:10} {hdr[1]:>6} {hdr[2]:>11} {hdr[3]:>12} {hdr[4]:>8} {hdr[5]:>9} {hdr[6]:>9} {hdr[7]}")
for name, base, speed, charge, reach, ha, va, kbh, kbv, spec, factor in FAMILIES:
    print(f"{name:10} {base:>6.2f} {speed:>5.2f}({ticks(speed):>4}) {charge:>12} {reach:>8.4f} {ha:>5}/{va:<5} {kbh:>4.3f}/{kbv:<4.3f} {spec}")

print()
print("Daño por material (ej. Ropera de Netherite = 1 + 7.0 + 4.0 = 12.0):")
print("  " + "  ".join(f"{m}={b}" for m, b in MATERIAL_BONUS.items()))

print()
print("=" * 110)
print("DURABILIDAD POR FAMILIA (factor sobre los usos del tier, redondeado)")
print("=" * 110)
print(f"{'Familia':10} {'Factor':>7}  " + "  ".join(f"{m:>9}" for m in ["Madera", "Piedra", "Cobre", "Hierro", "Oro", "Diamante", "Netherite", "Guardian"]))
for name, *_rest, factor in FAMILIES:
    row = []
    for material in ["Madera", "Piedra", "Cobre", "Hierro", "Oro", "Diamante", "Netherite", "Guardian"]:
        if material in FAMILY_MATERIALS[name]:
            row.append(str(uses(name, material)))
        else:
            row.append("—")
    print(f"{name:10} {factor:>7.2f}  " + "  ".join(f"{v:>9}" for v in row))

print()
print("=" * 110)
print("VANILLA REAJUSTADAS")
print("=" * 110)
print(f"{'Arma':10} {'Daño':>14} {'Vel':>10} {'Carga':>12} {'Alcance':>8} {'Cono H/V':>9} {'KB H/V':>9} {'Nota'}")
for name, dmg, speed, charge, reach, ha, va, kbh, kbv, note in VANILLA:
    print(f"{name:10} {str(dmg):>14} {str(speed):>10} {charge:>12} {str(reach):>8} {str(ha):>4}/{str(va):<4} {str(kbh):>4}/{str(kbv):<4} {note}")

print()
print("Guantes: durabilidad x0.70 (mas que la daga y menos que la ropera), apilan x2 por getMaxStackSize(ItemStack), la receta da 2, damageFactor 0.8 sobre el total.")
print("Martillo: escalada sin tope en ventana de 4s. Shotel parry devuelve solo el golpe parriado.")
