#!/usr/bin/env python3
"""Suelta una tabla con los stats actuales de todas las armas del mod.

Lee los valores hardcoded (espejo de WeaponFamily/WeaponTables/ArcabuzStats).
Correr:  python tools/stats.py
"""
MATERIAL_BONUS = {
    "Madera": 0.0, "Piedra": 1.0, "Cobre": 0.5, "Hierro": 2.0,
    "Oro": 0.0, "Diamante": 3.0, "Netherite": 4.0, "Guardian": 5.0,
}

FAMILIES = [
    # (nombre, base, speed, charge, reach, h_angle, v_angle, kb_h, kb_v, special)
    ("Ropera", 6.5, 2.0, "sin carga", 3.6, 13, 16, 0.16, 0.03, "Lunge"),
    ("Alabarda", 5.0, 0.616, "0.6x / 36t", 5.0, 60, 35, 0.45, 0.14, "Multi-hit"),
    ("Martillo", 3.25, 1.05, "0.6x / 32t", 3.4, 36, 36, 0.55, 0.30, "Escalada"),
    ("Daga", 1.0, 2.8, "sin carga", 2.9, 49, 31, 0.14, 0.03, "-"),
    ("Shotel", 2.0, 1.8, "1.0x / 20t", 2.3625, 75, 25, 0.38, 0.06, "Parry"),
    ("Guantes", 0.5, 4.25, "sin carga", 2.8, 30, 25, 0.20, 0.04, "Combo x4"),
]

VANILLA = [
    ("Espada", "vanilla-1.0", 1.6, "-", "-", "-", "-", "-", "-", "rebalance -1.0"),
    ("Hacha", "vanilla-1.5", 0.85, "2.0x / 66t", 3.4, 35, 25, 0.34, 0.08, "rebalance -1.5"),
    ("Azada", "vanilla+1.5", "vanilla", "sin carga", 3.2, 60, 50, 0.06, 0.01, "Multi-hit 6"),
    ("Maza", 14.0, 0.54, "sin carga", 3.4, 30, 40, 0.30, 0.10, "rebalance ->14"),
    ("Tridente", "vanilla x1.25", "vanilla x0.9", "0.5x / 25t", 5.3, 15, 25, 0.30, 0.12, "+25% dmg"),
    ("Arcabuz", 6.0, 1.4, "sin carga", 2.6, 46, 35, 1.10, 0.18, "disparo x3"),
    ("Arco", "x0.80 plena", "carga 16t", "12t draw", "-", "-", "-", "-", "-", "x1.25 vuelo"),
]

def ticks(speed):
    return round(20.0 / speed, 1) if isinstance(speed, (int, float)) else speed

print("=" * 110)
print("ARMAS DEL MOD (familias)  --  daño final = 1 + familia + material (x0.8 en guantes)")
print("=" * 110)
hdr = ("Familia", "Base", "Vel (ticks)", "Carga", "Alcance", "Cono H/V", "KB H/V", "Especial")
print(f"{hdr[0]:10} {hdr[1]:>6} {hdr[2]:>11} {hdr[3]:>12} {hdr[4]:>8} {hdr[5]:>9} {hdr[6]:>9} {hdr[7]}")
for name, base, speed, charge, reach, ha, va, kbh, kbv, spec in FAMILIES:
    dmg_guante = base * 0.8 if name == "Guantes" else base
    print(f"{name:10} {base:>6.2f} {speed:>5.2f}({ticks(speed):>4}) {charge:>12} {reach:>8.2f} {ha:>4}/{va:<4} {kbh:>4.2f}/{kbv:<4.2f} {spec}")

print()
print("Daño por material (ej. Ropera de Netherite = 1 + 6.5 + 4.0 = 11.5):")
print("  " + "  ".join(f"{m}={b}" for m, b in MATERIAL_BONUS.items()))

print()
print("=" * 110)
print("VANILLA REAJUSTADAS")
print("=" * 110)
print(f"{'Arma':10} {'Daño':>14} {'Vel':>10} {'Carga':>12} {'Alcance':>8} {'Cono H/V':>9} {'KB H/V':>9} {'Nota'}")
for name, dmg, speed, charge, reach, ha, va, kbh, kbv, note in VANILLA:
    print(f"{name:10} {str(dmg):>14} {str(speed):>10} {charge:>12} {str(reach):>8} {str(ha):>4}/{str(va):<4} {str(kbh):>4}/{str(kbv):<4} {note}")

print()
print("Guantes: sin durabilidad, apilan x2, damageFactor 0.8 aplicado al total.")
print("Martillo: escalada sin tope en ventana de 4s. Shotel parry devuelve solo el golpe parriado.")