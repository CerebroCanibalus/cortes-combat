package com.cortes.combat.weaponpack;

import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponTables;
import com.cortes.combat.weaponpack.WeaponPackSpec.Entry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las diez cosas que la capa 2 puede prometer, afirmadas en JVM pelada.
 *
 * <p>Lo que no se testea acá -- y no debe intentarse -- es el parseo de SnakeYAML (fase 2) y el
 * puente a componentes (fase 3): esto es la función pura que decide la precedencia, y la
 * precedencia es exactamente lo que un packmate no puede adivinar.
 */
class PackResolverTest {

private static WeaponPackSpec pack(String origin, Entry... entries) {
        return new WeaponPackSpec(origin, List.of(entries), Map.of());
    }

private static Entry byTag(String tag, String archetype) {
        return new Entry(null, null, tag, archetype, null, null, null, null, null,
                null, null, null, null, null, null);
    }

private static Entry byId(String id, String archetype) {
        return new Entry(null, id, null, archetype, null, null, null, null, null,
                null, null, null, null, null, null);
    }

/** Los nueve built-in cargan la identidad del tipo, no la cultura. */
    @Test
    void theNineBuiltinsCarryTheirIdentity() {
        Map<String, ArchetypeSpec> arch = ArchetypeSpec.builtins();
        assertEquals(9, arch.size(), "nueve tipos, ni uno más");

        assertEquals(SpecialType.LUNGE, arch.get("rapier").special(),
                "la ropera es su arquetipo: lunge es la identidad");
        assertEquals(SpecialType.NONE, arch.get("spear").special(),
                "**la lanza NO hereda el lunge de la ropera** -- placeholder de versiones futuras");
        assertEquals(SpecialType.PARRY, arch.get("sabre").special(), "el sable parryea");
        // **La invariante, no el número: el arquetipo no puede discrepar del perfil que mapea.**
        // Afirmaba `SWEEP`, y `SWEEP` es el bug: un leftover del rework de la pala que ningún
        // handler mira (`SpecialHandler`/`SpecialInputHandler` sólo ramifican con `MULTI_HIT`), y
        // el especial del arquetipo es justo el que se usa cuando la entrada del pack no declara
        // el suyo. Declararlo ahí daba un click derecho muerto, en silencio. Preguntarle a la
        // tabla del perfil es lo que convierte esto de "un número correcto hoy" en "no puede
        // volver a desincronizarse".
        assertEquals(WeaponTables.special(WeaponProfile.HALBERD), arch.get("polearm").special(),
                "el asta barre con el especial que la alabarda REALMENTE corre (multi_hit), no "
                        + "con el valor muerto del enum");

        ArchetypeSpec hammer = arch.get("hammer");
        assertEquals(WeaponProfile.WARHAMMER, hammer.profile(), "molde warhammer");
        assertEquals(Boolean.FALSE, hammer.canCharge(),
                "**la carga de la nuestra no es gratis**: el martillo ajeno no la hereda");

        // Los limpios: mecánica especial no gratis, y números heredados del molde (null).
        for (String type : List.of("dagger", "sword", "mace", "axe")) {
            assertEquals(SpecialType.NONE, arch.get(type).special(), type + " sin especial");
            assertNull(arch.get(type).canCharge(), type + " hereda la carga del molde");
        }
        assertNull(hammer.slash(), "los assets del arquetipo son null: el genérico es del sistema");
    }

/** Un match por id no lo tapa un match por tag que esté más abajo: especificidad manda. */
    @Test
    void specificityBeatsOrder() {
        Entry tagEntry = new Entry(null, null, "mymod:knives", "dagger",
                null, new WeaponPackSpec.Stats(3.0F, null, null, null, null, null, null, null, null),
                null, null, null, null, null, null, null, null, null);
        Entry idEntry = new Entry(null, "mymod:ruby", null, "dagger",
                null, new WeaponPackSpec.Stats(7.0F, null, null, null, null, null, null, null, null),
                null, null, null, null, null, null, null, null, null);

        ResolvedWeapon resolved = PackResolver.resolve("mymod:ruby", List.of("mymod:knives"),
                List.of(pack("a.yaml", idEntry, tagEntry)));
        assertNotNull(resolved, "matcheó");
        assertEquals(7.0F, resolved.damage(),
                "el id está ARRIBA del tag en el archivo y aun así gana: specificity > orden");
        assertEquals("id=mymod:ruby", resolved.source());
    }

/** A igualdad de especificidad, gana el que está más abajo -- y el pack posterior manda. */
    @Test
    void onATieTheLowerOneWins() {
        Entry first = new Entry(null, null, "t", "dagger", null,
                new WeaponPackSpec.Stats(1.0F, null, null, null, null, null, null, null, null),
                null, null, null, null, null, null, null, null, null);
        Entry second = new Entry(null, null, "t", "sword", null,
                new WeaponPackSpec.Stats(2.0F, null, null, null, null, null, null, null, null),
                null, null, null, null, null, null, null, null, null);

        ResolvedWeapon sameFile = PackResolver.resolve("x", List.of("t"),
                List.of(pack("a.yaml", first, second)));
        assertEquals("sword", sameFile.profile().id(), "más abajo gana dentro del archivo");

        WeaponPackSpec early = pack("a.yaml", first);
        WeaponPackSpec late = pack("b.yaml", second);
        ResolvedWeapon acrossPacks = PackResolver.resolve("x", List.of("t"), List.of(early, late));
        assertEquals("sword", acrossPacks.profile().id(),
                "el archivo alfabéticamente posterior pisa al anterior");
    }
}
