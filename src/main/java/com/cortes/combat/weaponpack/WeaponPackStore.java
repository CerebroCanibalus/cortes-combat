package com.cortes.combat.weaponpack;

import com.cortes.combat.CortesCombat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import com.cortes.combat.platform.ResourceIds;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * La tabla en memoria: los packs ya parseados, y la puerta por la que {@code WeaponStats.of()}
 * los consulta.
 *
 * <p><b>Tabla en memoria y no componentes sobre stacks vivos</b>: escribir un componente en el
 * stack que la mano lleva reemplaza el {@code ItemStack} del cliente y mueve el arma mientras se
 * asienta. El resolver es puro y testeado; esta clase es sÃƒÆ’Ã‚Â³lo el adaptador al juego -- un
 * fast-path, un {@code stack.is} por tag y nada mÃƒÆ’Ã‚Â¡s.
 *
 * <p><b>Fast-path primero</b>: sin entradas de usuario (la instalaciÃƒÆ’Ã‚Â³n tÃƒÆ’Ã‚Â­pica no tiene packs),
 * {@link #resolve} devuelve {@code null} antes de tocar un registro, asÃƒÆ’Ã‚Â­ que el costo de este
 * sistema para quien no lo usa es una lectura de dos campos volÃƒÆ’Ã‚Â¡tiles.
 */
public final class WeaponPackStore {

    private static final TagKey<Item> INVALID_TAG =
            TagKey.create(Registries.ITEM, ResourceIds.mc("empty"));

    private static volatile List<WeaponPackSpec> packs = List.of();
    /** Sin ninguna entrada de arma en ningÃƒÆ’Ã‚Âºn pack: el fast-path de {@link #resolve}. */
    private static volatile boolean empty = true;
    private static final Map<String, TagKey<Item>> TAG_CACHE = new ConcurrentHashMap<>();

    /**
     * La id de cada item como string, <b>cacheada</b>.
     *
     * <p>{@code resolve} corre por frame en el HUD y por golpe en el combate, y
     * {@code BuiltInRegistries.ITEM.getKey(item).toString()} <b>asignaba un string por
     * consulta</b>. El registro es finito y las ids no cambian en una sesion, asi que el mapa no
     * crece despues del primer pase por cada item: un {@code ConcurrentHashMap} de unas pocas
     * miles de entradas y cero asignaciones por consulta.</p>
     */
    private static final Map<Item, String> ITEM_IDS = new ConcurrentHashMap<>();

    private WeaponPackStore() {
    }

    /** Lo que `/cc reload` reporta. {@code null} = no se pudo cargar (el log nombra la causa). */
    public record Summary(int packs, int entries, int warnings) {
    }

    /** Built-in + {@code config/cortescombat/weapons/*.yaml}, en orden de precedencia. */
    public static synchronized Summary reload() {
        WeaponPackLoader.Result result;
        try {
            result = WeaponPackLoader.loadAll(
                    FMLPaths.CONFIGDIR.get().resolve(CortesCombat.MODID).resolve("weapons"));
        } catch (RuntimeException e) {
            // Un loader roto no tumbara el mod: se queda sin packs y el mensaje nombra la causa.
            CortesCombat.LOGGER.error("[weaponpack] no se pudo cargar: {}", e.getMessage());
            return null;
        }
        for (String warning : result.warnings()) {
            CortesCombat.LOGGER.warn("[weaponpack] {}", warning);
        }
        for (String error : result.errors()) {
            CortesCombat.LOGGER.error("[weaponpack] {}", error);
        }
        TAG_CACHE.clear();
        packs = result.packs();
        empty = packs.stream().allMatch(pack -> pack.weapons().isEmpty());
        int entries = packs.stream().mapToInt(pack -> pack.weapons().size()).sum();
        CortesCombat.LOGGER.info("[weaponpack] {} packs, {} entradas de arma", packs.size(), entries);
        return new Summary(packs.size(), entries, result.allMessages().size());
    }

    /** {@code true} cuando ningÃƒÆ’Ã‚Âºn pack declara un arma: el fast-path. */
    public static boolean isEmpty() {
        return empty;
    }

    /**
     * Los packs parseados, en orden de precedencia. SÃƒÆ’Ã‚Â³lo lo consume
     * {@link WeaponPackItems} en el {@code RegisterEvent} -- la lista se lee durante el
     * registro y no cambia despuÃƒÆ’Ã‚Â©s, asÃƒÆ’Ã‚Â­ que viaja como copia inmutable.
     */
    public static List<WeaponPackSpec> packs() {
        return packs;
    }

    /**
     * Los modos (stances) que declara <b>cualquier</b> entrada que matchee el stack, o {@code null}.
     * (o_o)
     *
     * <p><b>Por que no alcanza con el ganador de {@link #resolve}.</b> Las stances son opt-in y
     * viajan en su propia entrada del YAML, pero el balance escribe un archivo por arma con
     * entradas por id -- mas especificas que el tag de la alabarda -- y <b>esas entradas no
     * declaran {@code modes}</b>. Buscar solo en el ganador dejaba a la alabarda con la tabla
     * horneada y su YAML muerto. Esta pregunta recorre todas las entradas que matchean y devuelve
     * la primera que si declara modos, con la misma regla de especificidad del resto.</p>
     */
    public static WeaponPackSpec.Modes modesFor(ItemStack stack) {
        if (empty || stack == null || stack.isEmpty()) {
            return null;
        }
        String id = ITEM_IDS.computeIfAbsent(stack.getItem(),
                item -> BuiltInRegistries.ITEM.getKey(item).toString());
        WeaponPackSpec.Modes best = null;
        int bestSpecificity = -1;
        // Los packs vienen en precedencia creciente: al reves, empata a favor del ultimo.
        for (int p = packs.size() - 1; p >= 0; p--) {
            for (WeaponPackSpec.Entry entry : packs.get(p).weapons()) {
                if (entry.modes() == null || entry.modes().isEmpty()) {
                    continue;
                }
                if (!entry.matches(id, tag -> {
                    TagKey<Item> key = tagKey(tag);
                    return key != INVALID_TAG && stack.is(key);
                })) {
                    continue;
                }
                if (entry.specificity() > bestSpecificity) {
                    best = entry.modes();
                    bestSpecificity = entry.specificity();
                }
            }
            if (bestSpecificity >= 2) {
                break;
            }
        }
        return best;
    }

    /**
     * La capa 2 contra un stack concreto, o {@code null} si ningÃƒÆ’Ã‚Âºn pack habla de este ÃƒÆ’Ã‚Â­tem.
     *
     * <p>Los tags se resuelven con {@code stack.is} -- preguntarle al bind de datos, no inventar
     * una colecciÃƒÆ’Ã‚Â³n de membresÃƒÆ’Ã‚Â­as que el juego no expone -- y cada tag se parsea una vez y se
     * cachea. Un tag malformado en el YAML queda como {@link #INVALID_TAG}: avisa una vez y
     * nunca matchea, en vez de tirar un {@code ResourceLocation} por swing.
     */
    public static ResolvedWeapon resolve(ItemStack stack) {
        if (empty || stack == null || stack.isEmpty()) {
            return null;
        }
        String id = ITEM_IDS.computeIfAbsent(stack.getItem(),
                item -> BuiltInRegistries.ITEM.getKey(item).toString());
        return PackResolver.resolve(id, tag -> {
            TagKey<Item> key = tagKey(tag);
            return key != INVALID_TAG && stack.is(key);
        }, packs);
    }

    /**
     * Lo mismo que {@link #resolve} pero <b>sin los archivos que escribe el generador</b>.
     *
     * <p><b>Existe porque el generador se abstenÃƒÆ’Ã‚Â­a de su propia salida.</b> La regla "un item que
     * un pack ya contesta no genera linea" es correcta para los packs del usuario, y es un
     * desastre para los {@code auto-*.yaml}: al regenerar, el store todavÃƒÆ’Ã‚Â­a tiene cargada la
     * version vieja, todos los items aparecen "ya contestados", y el archivo nuevo sale casi
     * vacÃƒÆ’Ã‚Â­o. Medido en el server de prueba: un pack de 170 entradas quedÃƒÆ’Ã‚Â³ en 1. (ÃƒÅ½Ã‚Â¼_ÃƒÅ½Ã‚Â¼)</p>
     *
     * <p>Solo lo llama {@code AutoPackGenerator}; el gameplay sigue usando {@link #resolve}.</p>
     */
    public static ResolvedWeapon resolveForGeneration(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        List<WeaponPackSpec> authored = packs.stream()
                .filter(pack -> !AutoPackYaml.isAutoGenerated(pack.origin()))
                .toList();
        if (authored.isEmpty()) {
            return null;
        }
        String id = ITEM_IDS.computeIfAbsent(stack.getItem(),
                item -> BuiltInRegistries.ITEM.getKey(item).toString());
        return PackResolver.resolve(id, tag -> {
            TagKey<Item> key = tagKey(tag);
            return key != INVALID_TAG && stack.is(key);
        }, authored);
    }

    private static TagKey<Item> tagKey(String tag) {
        return TAG_CACHE.computeIfAbsent(tag, raw -> {
            try {
                return TagKey.create(Registries.ITEM, ResourceLocation.parse(raw));
            } catch (RuntimeException e) {
                CortesCombat.LOGGER.warn("[weaponpack] tag malformado '{}' -- nunca matchea", raw);
                return INVALID_TAG;
            }
        });
    }
}
