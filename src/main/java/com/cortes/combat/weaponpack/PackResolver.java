package com.cortes.combat.weaponpack;

import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.weaponpack.WeaponPackSpec.Entry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La función de las cinco capas: {@code (ítem, tags, packs) -> ResolvedWeapon}.
 *
 * <p><b>El orden que el packmate aprende en una línea: el YAML manda, el tag molde es el
 * fallback.</b> Esta función es la capa 2 entera y es pura -- sin reloj, sin azar, sin estado
 * estático -- porque así se testea en JVM pelada: precedencia, campo omitido y arquetipo
 * desconocido son asserts de un archivo, no de una sesión de juego.
 *
 * <p>Los packs se pasan en orden de precedencia creciente (built-in primero, después los de
 * {@code config/} en alfabético): dentro de la lista, <b>más abajo gana</b>. Entre entradas,
 * <b>gana el más específico</b> (id/creates sobre tag) y la especificidad domina el orden -- un
 * match por id no lo tapa un match por tag posterior.
 */
public final class PackResolver {

    private PackResolver() {
    }

    /** {@code null} = el ítem no está en ningún pack: la capa 2 no opina, siguen las de abajo. */
    public static ResolvedWeapon resolve(String itemId, Collection<String> itemTags,
                                         List<WeaponPackSpec> packs) {
        return resolve(itemId, itemTags::contains, packs);
    }

    /**
     * La firma real: un predicado de tags, no una colección. El caller del juego no tiene la
     * lista de tags de un ítem -- tiene {@code stack.is(TagKey)}, que es preguntarle al bind --
     * y forzarlo a armar una colección sería inventar datos que el juego no expone.
     */
    public static ResolvedWeapon resolve(String itemId, java.util.function.Predicate<String> hasTag,
                                         List<WeaponPackSpec> packs) {
        Map<String, ArchetypeSpec> archetypes = new LinkedHashMap<>(ArchetypeSpec.builtins());
        Entry winner = null;
        String winnerOrigin = null;
        for (WeaponPackSpec pack : packs) {
            pack.archetypes().forEach(archetypes::put);
            for (Entry entry : pack.weapons()) {
                if (!entry.matches(itemId, hasTag)) {
                    continue;
                }
                // Ganar es: más específico, o igual de específico y más abajo (>= con orden de
                // iteración) -- specificity manda aunque esté arriba del todo.
                if (winner == null || entry.specificity() >= winner.specificity()) {
                    winner = entry;
                    winnerOrigin = pack.origin();
                }
            }
        }
        if (winner == null) {
            return null;
        }
        return resolve(winner, winnerOrigin, archetypes);
    }

    private static ResolvedWeapon resolve(Entry entry, String origin,
                                          Map<String, ArchetypeSpec> archetypes) {
        List<String> warnings = new ArrayList<>();
        ArchetypeSpec archetype = null;
        if (entry.archetype() != null) {
            archetype = archetypes.get(entry.archetype());
            if (archetype == null) {
                warnings.add(origin + " :: arquetipo desconocido '" + entry.archetype()
                        + "' -- se ignora; el perfil cae al tag molde");
            }
        }

        // **El arma caotica: una entrada con VARIOS arquetipos.**
        // El primero es el primario (define la identidad y el especial) y cada numero es el
        // mejor de los que tiene. Es una herramienta para el autor de un pack, no un arma del
        // mod: el que escribe el archivo diseña los stats de cada arquetipo.
        ArchetypeUnion union = null;
        if (!entry.archetypes().isEmpty()) {
            List<ArchetypeSpec> resolved = new ArrayList<>();
            for (String name : entry.archetypes()) {
                ArchetypeSpec found = archetypes.get(name);
                if (found == null) {
                    warnings.add(origin + " :: arquetipo desconocido '" + name
                            + "' en la lista de arquetipos -- se ignora");
                    continue;
                }
                resolved.add(found);
            }
            union = ArchetypeUnion.of(resolved);
        }

        WeaponProfile profile = entry.profile() != null
                ? profileById(entry.profile(), origin, warnings)
                : union != null ? union.profile()
                : archetype != null ? archetype.profile() : null;
        SpecialType special = entry.special() != null
                ? specialById(entry.special(), origin, warnings)
                : union != null ? union.special()
                : archetype != null ? archetype.special() : null;

        WeaponPackSpec.Stats stats = entry.stats();
        if (stats != null && stats.damage() != null && stats.damagePoints() != null) {
            // **Two damage fields in one entry is one number written twice, in two units.**
            // The points one wins because it is the unit the tooltip and the hit speak, and the
            // warning names the entry so the player knows which of the two numbers is ignored.
            warnings.add(origin + " :: '" + entry.identity()
                    + "' declara damage y damage_points -- gana damage_points (los puntos);"
                    + " el damage en corazones se ignora");
        }
        Boolean canCharge = stats != null && stats.canCharge() != null
                ? stats.canCharge()
                : union != null ? union.canCharge()
                : archetype != null ? archetype.canCharge() : null;

        WeaponPackSpec.Sounds sounds = entry.sounds();
        String slash = entry.slash() != null ? entry.slash()
                : archetype != null ? archetype.slash() : null;
        String pose = entry.pose() != null ? entry.pose()
                : archetype != null ? archetype.pose() : null;
        WeaponPackSpec.Display display = entry.display();

        return new ResolvedWeapon(entry.identity(), profile, special, canCharge,
                stats != null && stats.chargeBonus() != null ? stats.chargeBonus()
                        : union != null ? union.chargeBonus() : null,
                stats != null && stats.fullChargeTicks() != null ? stats.fullChargeTicks()
                        : union != null ? union.chargeTicks() : null,
                stats != null ? stats.damage() : null,
                stats != null ? stats.damagePoints() : null,
                stats != null ? stats.attackSpeed() : null,
                stats != null ? stats.maxTargets() : null,
                stats != null ? stats.durability() : null,
                entry.reach() != null ? entry.reach().distance()
                        : union != null ? union.reachDistance() : null,
                entry.cone() != null ? entry.cone()
                        : union != null && union.coneHorizontal() != null
                        ? new WeaponPackSpec.Cone(union.coneHorizontal(), union.coneVertical())
                        : null,
                entry.shot() != null ? entry.shot()
                        : union != null && union.shotDistance() != null
                        ? new WeaponPackSpec.ShotReach(union.shotDistance(),
                                union.shotHorizontal(), union.shotVertical())
                        : null,
                stats != null && stats.knockback() != null ? stats.knockback()
                        : union != null && union.knockbackHorizontal() != null
                        ? new WeaponPackSpec.Knockback(union.knockbackHorizontal(),
                                union.knockbackVertical())
                        : null,
                entry.guard(),
                slash, pose,
                sounds != null ? sounds.swing() : null,
                sounds != null ? sounds.hit() : null,
                sounds != null ? sounds.charged() : null,
                display != null ? display.name() : null,
                display != null ? display.tab() : null,
                entry.modes(),
                warnings);
    }

    /**
     * String a enum por el id del propio enum, no por {@code valueOf}: el nombre que se escribe
     * en el YAML es el id ({@code warhammer}), y los enums no implementan
     * {@code StringRepresentable} porque es clase de Minecraft. Un id desconocido es warning y
     * {@code null} -- cae a la capa siguiente, igual que un campo omitido. El loader de YAML
     * usa estos mismos dos: un solo lugar donde un id se traduce.
     */
    static WeaponProfile profileById(String id, String origin, List<String> warnings) {
        for (WeaponProfile profile : WeaponProfile.values()) {
            if (profile.id().equals(id)) {
                return profile;
            }
        }
        warnings.add(origin + " :: profile desconocido '" + id + "' -- cae al tag molde");
        return null;
    }

    static SpecialType specialById(String id, String origin, List<String> warnings) {
        for (SpecialType special : SpecialType.values()) {
            if (special.id().equals(id)) {
                return special;
            }
        }
        warnings.add(origin + " :: special desconocido '" + id + "' -- se ignora");
        return null;
    }
}
