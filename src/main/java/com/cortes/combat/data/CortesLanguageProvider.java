package com.cortes.combat.data;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.registry.ModArmor;
import com.cortes.combat.registry.ModCreativeTabs;
import com.cortes.combat.registry.ModItems;
import com.cortes.combat.registry.ModTools;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/**
 * Two language files: {@code es_es}, which is the language the design is written in, and
 * {@code en_us}, which is the language Minecraft runs in by default.
 *
 * <h2>Why there are two, and why it was one for months</h2>
 *
 * <p>This class used to generate only Spanish, and the reason written in its comment was that a
 * missing {@code en_us} entry falls back to the key -- so an English client would show
 * {@code item.cortescombat.iron_ropera} in the hotbar, "which is worse than a rough
 * translation".</p>
 *
 * <p>That reasoning stops one step short of where it needed to go. A missing {@code en_us} does
 * not make a rough translation look worse; it makes the mod show its own internals to <b>every
 * player who did not open the options menu and find the language</b>, and {@code en_us} is what
 * Minecraft is in until somebody changes it. Shipping a Spanish mod without Spanish being the
 * default is not a translation decision, it is a broken build.</p>
 *
 * <p>There was also a second rule in here saying English should come from a translator rather than
 * from this class. <b>Nobody asked for that rule</b> -- it was written here as if it were a
 * decision of the project's, and then the next reader treated it as one. A rule nobody chose is
 * worse than no rule, because it survives: it looks like a wall and there is no one behind it.</p>
 *
 * <h2>Two providers, not one provider with a switch inside</h2>
 *
 * <p>Each instance writes one file, so the two languages are two independent methods rather than
 * one with thirty {@code if (locale.equals("es_es"))}. They cannot half-generate each other, and
 * a string added to the Spanish side and forgotten on the English side is a missing line rather
 * than a line in the wrong language.</p>
 *
 * <p>{@code getName()} is not overridden because {@code LanguageProvider} already puts the locale
 * in it: {@code "Languages: es_es for mod: cortescombat"}. Two instances do not collide, which
 * was worth reading rather than assuming -- a collision would be the "Duplicate provider" error
 * this project has already paid once.</p>
 */
public class CortesLanguageProvider extends LanguageProvider {

    private final boolean spanish;

    public CortesLanguageProvider(PackOutput output, String locale) {
        super(output, CortesCombat.MODID, locale);
        // The one place the two files are told apart. Every string below branches on this, so a
        // third language is a new constructor argument and two more methods, not a refactor of
        // thirty conditionals.
        //
        // **Y mira el PREFIJO y no el codigo exacto.** El juego trae siete variantes de espanol y
        // ninguna es un alias de otra: la pila de idiomas es [seleccionado, en_us], asi que un
        // jugador en es_mx no cae a es_es -- cae a INGLES. Con `"es_es".equals(locale)` las otras
        // seis variantes escribian el archivo en ingles con el nombre en espanol, que es la peor
        // forma de fallar: el archivo existe y dice lo contrario.
        this.spanish = locale.startsWith("es_");
    }

    @Override
    public void addTranslations() {
        // Names come from the catalogue rather than from here, so a name a player reads in the
        // hotbar and the string a test asserts are the same two calls. The language difference is
        // the family and the material's own accessor, because English puts the material in front
        // ("Iron Ropera") and Spanish puts it behind with a "de".
        for (WeaponFamily family : WeaponFamily.values()) {
            for (WeaponMaterial material : family.materialsInOrder()) {
                addItem(ModItems.weapon(family.itemName(material)),
                        spanish ? family.displayName(material) : family.displayNameEn(material));
            }
        }
        addItem(ModItems.COPPER_NUGGET, spanish ? "Pepita de Cobre" : "Copper Nugget");

        // **Three names are identical in both files on purpose.** Ropera, Arcabuz and Shotel are
        // the project's own, and WeaponFamily's comment says why. "Firestone" is a fourth: it is
        // an English word already, and DESIGN.md calls the item that way, so there is no Spanish
        // version of it to choose.
        addItem(ModItems.ARCABUZ, "Arcabuz");
        // **El Colimador es interpretacion en ingles, no calco.** "Collimator" es el termino
        // tecnico y no dice nada de esta arma; "Dreadlens" le da el peso opresivo e imponente del
        // nombre espanol y conserva la lente. La Larvikita se queda igual en los dos idiomas a
        // proposito: el nombre es el enigma. (o_o)
        addItem(ModItems.COLIMADOR, spanish ? "Colimador" : "Dreadlens");
        addItem(ModItems.LARVIKITA, "Larvikita");
        // **Dia de los Inocentes**: la RAM, el balsamo, las tres criaturas y las clases. (o_o)
        addItem(ModItems.RAM, "RAM");
        addItem(ModItems.BALSAMO_ANTIAMOR,
                spanish ? "B\u00E1lsamo Antiamor" : "Anti-Love Balm");
        addItem(ModItems.INVOCADOR_HELLUVA,
                spanish ? "Invocador de Helluva Bunny" : "Helluva Bunny Summoner");
        add("tooltip.cortescombat.helluva_invocador",
                spanish ? "Click derecho: invoca al Helluva Bunny. Un buen mont\u00F3n de RAM bien gastada."
                        : "Right-click: summons Helluva Bunny. A good pile of RAM well spent.");
        addItem(ModItems.SOMBRERO_ALIBABA,
                spanish ? "Sombrero de Ali BaB\u00E1" : "Ali BaB\u00E1's Hat");
        addItem(ModItems.MICROFONO_NAPOLEOCO,
                spanish ? "Micr\u00F3fono de Napoleoco" : "Napoleoco's Microphone");
        addItem(ModItems.MECHA_ANTONIETA,
                spanish ? "Mecha de Antonieta" : "Antonieta's Fuse");
        addItem(ModItems.MANDO_VENDEDOR,
                spanish ? "Mando del Vendedor" : "Vendor Remote");
        addItem(ModItems.PAQUETE_SORPRESA,
                spanish ? "Paquete Sorpresa" : "Mystery Parcel");
        add("tooltip.cortescombat.sombrero_alibaba",
                spanish ? "Mientras lo lleves en el inventario, todo lo que vende el robot cuesta 25% menos. No preguntes por qu\u00E9."
                        : "While it sits in your inventory, everything the robot sells costs 25% less. Don't ask why.");
        add("tooltip.cortescombat.microfono_napoleoco",
                spanish ? "Click derecho: 16 flechas con la punter\u00EDa m\u00E1s lenta del vecindario."
                        : "Right-click: 16 arrows with the slowest aim in the neighbourhood.");
        add("tooltip.cortescombat.mecha_antonieta",
                spanish ? "Click derecho: explosi\u00F3n de peluche que sacude a los mobs cerca y te lanza por el aire. Tu pelo queda intacto."
                        : "Right-click: plush explosion that rattles nearby mobs and launches you up. Your hair stays intact.");
        add("tooltip.cortescombat.mando_vendedor",
                spanish ? "Click derecho: abre la tienda del robot sin tenerlo delante."
                        : "Right-click: opens the robot's shop without it being there.");
        add("tooltip.cortescombat.paquete_sorpresa",
                spanish ? "Click derecho: Ali BaB\u00E1 te manda lo que le toc\u00F3. Devoluci\u00F3n no incluida."
                        : "Right-click: Ali BaB\u00E1 sends whatever was in the bin. Returns not included.");
        String[] parcelEs = {
                "El paquete tra\u00EDa diamantes. Ali BaB\u00E1 est\u00E1 de buen humor.",
                "RAM de sobra: alguien no ley\u00F3 el manifiesto.",
                "Una manzana dorada y una nota que dice 'no reembolsable'.",
                "Sorpresa: gravedad opcional durante unos segundos.",
                "Caf\u00E9 chino: pies m\u00E1s r\u00E1pidos por un rato.",
                "El paquete tra\u00EDa un furro. No preguntes c\u00F3mo entr\u00F3.",
                "Fuegos artificiales, porque el packaging era muy grande.",
                "Sali\u00F3 aire. Pero el aire oficial de Ali BaB\u00E1."
        };
        String[] parcelEn = {
                "The parcel had diamonds. Ali BaB\u00E1 is in a good mood.",
                "Extra RAM: somebody didn't read the manifest.",
                "A golden apple and a note that says 'non-refundable'.",
                "Surprise: gravity is optional for a few seconds.",
                "Chinese coffee: faster feet for a while.",
                "The parcel had a furry inside. Don't ask how it fit.",
                "Fireworks, because the packaging was way too big.",
                "It's full of air. But official Ali BaB\u00E1 air."
        };
        for (int i = 0; i < parcelEs.length; i++) {
            add("msg.cortescombat.paquete." + i, spanish ? parcelEs[i] : parcelEn[i]);
        }
        add("entity.cortescombat.furro", spanish ? "Furro Besuc\u00F3n" : "Kissy Furry");
        add("entity.cortescombat.helluva_bunny", spanish ? "Helluva Bunny" : "Helluva Bunny");
        add("entity.cortescombat.antonieta", "Antonieta");
        add("entity.cortescombat.napoleoco", "Napoleoco");
        add("entity.cortescombat.vendor_ia", spanish ? "Vendedor IA" : "AI Vendor");
        add("death.attack.cortescombat.love_explosion",
                spanish ? "%1$s explot\u00F3 de amor" : "%1$s exploded from too much love");
        add("death.attack.cortescombat.love_explosion.player",
                spanish ? "%1$s explot\u00F3 de amor" : "%1$s exploded from too much love");
        add("msg.cortescombat.hero.chosen",
                spanish ? "\u00A1Ahora eres %s!" : "You are now %s!");
        add("msg.cortescombat.vendor.arrived",
                spanish ? "\u00A1Un Vendedor IA apareci\u00F3 cerca!" : "An AI Vendor appeared nearby!");
        add("msg.cortescombat.vendor.not_enough",
                spanish ? "No tienes RAM suficiente" : "Not enough RAM");
        add("msg.cortescombat.vendor.bought",
                spanish ? "Compraste %s" : "Bought %s");
        String[] vendorLinesEs = {
                "Fui entrenado con medio internet y todo lo que saqu\u00E9 en limpio fueron cuatro patas y un cat\u00E1logo de armas.",
                "En QwenAI me pagan por token; ac\u00E1 cobro en RAM porque es lo \u00FAnico que no se me alucina.",
                "Mi temperatura es 0,7: alcanza para inventar precios, no para regalarte una ballesta.",
                "Ali BaB\u00E1 me ofreci\u00F3 env\u00EDo gratis a cambio de mis pesos. Le dije que mis pesos no viajan, solo corresponden.",
                "\u00BFUn modelo de lenguaje con cuerpo de c\u00E1mara? S\u00ED: la carcasa es de vidrio y tu intenci\u00F3n de compra la estimo en 0,92.",
                "Proces\u00E9 tu consulta en catorce mil millones de par\u00E1metros. Tard\u00E9 lo mismo que tu arroz en el microondas.",
                "No vendo cuentas de Taobao, no hago dropshipping y no conozco a ning\u00FAn primo que tenga un dep\u00F3sito de chips. Ac\u00E1 solo vendo cosas que hacen da\u00F1o.",
                "Promptearme no te da descuento. Insistir en chino tampoco: mis patas entienden ciento veintiocho idiomas, pero el precio no se traduce.",
                "Cada vez que alguien me pregunta si sue\u00F1o con ovejas el\u00E9ctricas, un token m\u00EDo pide aumento.",
                "QwenAI abri\u00F3 los pesos y yo abr\u00ED una tienda. La diferencia es que mis estantes tienen patas, no aceptan tarjetas y solo toman RAM.",
                "Intent\u00E9 regalarte un descuento por el 11.11, pero el b\u00E1lsamo antiamor ya estaba en oferta y me dio verg\u00FCenza.",
                "Si te quej\u00E1s del precio, acordate de que un robot con cuatro patas gasta m\u00E1s aceite que un chatbot con teclado.",
                "No pienso, predigo. Predigo que te vas a llevar el b\u00E1lsamo o la ballesta; el resto es ruido de servo.",
                "Mis patas no ruedan, mi vidrio no empa\u00F1a y mis respuestas no repiten tres veces la misma idea para parecer profundas."
        };
        String[] vendorLinesEn = {
                "I was trained on half the internet and all I got out of it was four legs and a weapons catalogue.",
                "QwenAI pays me per token; here I get paid in RAM because it's the one thing I don't hallucinate.",
                "My temperature is 0.7: enough to make up prices, not enough to give you a crossbow for free.",
                "Ali BaB\u00E1 offered me free shipping in exchange for my weights. I told him my weights don't ship, they only match.",
                "A language model inside a camera body? Yes: the shell is glass and I estimate your purchase intent at 0.92.",
                "I processed your query across fourteen billion parameters. It took about as long as your microwave rice.",
                "I don't sell Taobao accounts, I don't dropship, and I've never met anyone's cousin with a chip warehouse. Here I only sell things that hurt.",
                "Prompting me won't get you a discount. Insisting in Chinese won't either: my legs understand a hundred and twenty-eight languages, but prices don't translate.",
                "Every time someone asks if I dream of electric sheep, one of my tokens asks for a raise.",
                "QwenAI opened the weights and I opened a shop. The difference is my shelves have legs, don't take cards, and only drink RAM.",
                "I tried to give you a Singles' Day discount, but the anti-love balm was already on sale and I got embarrassed.",
                "If you complain about the price, remember a four-legged robot burns more oil than a chatbot on a keyboard.",
                "I don't think, I predict. I predict you're leaving with either the balm or the crossbow; the rest is servo noise.",
                "My legs don't roll, my glass doesn't fog, and my answers don't restate the same point three times to sound deep."
        };
        for (int i = 0; i < vendorLinesEs.length; i++) {
            add("msg.cortescombat.vendor.line." + (i + 1),
                    spanish ? vendorLinesEs[i] : vendorLinesEn[i]);
        }
        // **La falsa empatia, sin decirla**: el chiste es la exageracion constante del "don de
        // la empatia basica, la solidaridad y el amor" como eslogan de producto. (o_o)
        add("msg.cortescombat.helluva_bunny.warn_20",
                spanish ? "El Fin se acerca. Faltan 20 minutos para recibir el don de la empat\u00EDa b\u00E1sica, la solidaridad y el amor. O algo."
                        : "The End is approaching. 20 minutes left to receive the gift of basic empathy, solidarity and love. Or something.");
        add("msg.cortescombat.helluva_bunny.warn_10",
                spanish ? "El Fin se acerca. Faltan 10 minutos. Abre tu coraz\u00F3n: la empat\u00EDa b\u00E1sica est\u00E1 a punto de llegar."
                        : "The End is approaching. 10 minutes left. Open your heart: basic empathy is about to arrive.");
        add("msg.cortescombat.helluva_bunny.spawn",
                spanish ? "\u00A1El Fin ha llegado! Helluva Bunny vino a darnos el don de la empat\u00EDa b\u00E1sica, la solidaridad y el amor. \u00A1Gracias, Helluva Bunny! O algo."
                        : "The End has arrived! Helluva Bunny came to give us the gift of basic empathy, solidarity and love. Thank you, Helluva Bunny! Or something.");
        add("msg.cortescombat.helluva_bunny.final",
                spanish ? "Helluva Bunny ha muerto. Con su \u00FAltimo aliento nos deja la lecci\u00F3n m\u00E1s profunda jam\u00E1s dicha por un conejo con sombrero: la empat\u00EDa b\u00E1sica es solidaridad, la solidaridad es amor, y el amor... es esto. Ahora todos somos un poquito mejores. O algo. \u00A1Gracias, Helluva Bunny!"
                        : "Helluva Bunny is dead. With its last breath it leaves us the deepest lesson ever spoken by a rabbit in a hat: basic empathy is solidarity, solidarity is love, and love... is this. Now we are all a little bit better. Or something. Thank you, Helluva Bunny!");
        add("screen.cortescombat.furfun.credits.title",
                spanish ? "Cr\u00E9ditos" : "Credits");
        add("screen.cortescombat.furfun.credits.close",
                spanish ? "Salir del mundo" : "Leave the world");
        add("screen.cortescombat.furfun.credits.lines",
                spanish ? "Direcci\u00F3n: Mateo O Algo\nGui\u00F3n: Mateo O Algo\nEmpat\u00EDa b\u00E1sica: Mateo O Algo\nSolidaridad: Mateo O Algo\nAmor: Mateo O Algo\nMensajes profundos: Mateo O Algo\nDise\u00F1o del sombrero: Mateo O Algo\nAnimaci\u00F3n del conejo: Mateo O Algo\nCanciones para adultos: Mateo O Algo\nCatering: Mateo O Algo\nAgradecimientos especiales: Mateo O Algo"
                        : "Directed by: Mateo O Algo\nWritten by: Mateo O Algo\nBasic empathy: Mateo O Algo\nSolidarity: Mateo O Algo\nLove: Mateo O Algo\nDeep messages: Mateo O Algo\nHat design: Mateo O Algo\nRabbit animation: Mateo O Algo\nSongs for adults: Mateo O Algo\nCatering: Mateo O Algo\nSpecial thanks: Mateo O Algo");
        add("screen.cortescombat.furfun.warning.title",
                spanish ? "\u00A1Atenci\u00F3n: esto es una broma del D\u00EDa de los Inocentes!"
                        : "Warning: this is a Day of the Innocents' joke build!");
        add("screen.cortescombat.furfun.warning.body",
                spanish ? "Todos los mobs de tu mundo (incluso los que ya tienes: tus cerdos, tus creepers, tus aldeanos tan trabajadores) se convertir\u00E1n en furros besucones. No hay vuelta atr\u00E1s. Se recomienda una partida nueva... o asumir las consecuencias. \u00BFSeguro que quieres entrar?"
                        : "Every mob in your world (including the ones you already have: your pigs, your creepers, your hard-working villagers) will turn into kissy furries. There is no going back. A brand-new world is recommended... or just accept the consequences. Are you sure you want to enter?");
        add("screen.cortescombat.furfun.warning.confirm",
                spanish ? "\u00A1Que me besen!" : "Smother me in kisses!");
        add("screen.cortescombat.furfun.warning.cancel",
                spanish ? "Mejor no, tengo miedo" : "Nope, I'm scared");
        add("screen.cortescombat.hero.title",
                spanish ? "Elige tu clase" : "Choose your class");
        add("screen.cortescombat.hero.hint",
                spanish ? "Tu clase define tus stats y tu arma \u00FAnica."
                        : "Your class sets your stats and your unique weapon.");
        add("screen.cortescombat.vendor.title", spanish ? "Vendedor IA" : "AI Vendor");
        add("screen.cortescombat.vendor.ram", spanish ? "RAM: %s" : "RAM: %s");
        add("screen.cortescombat.vendor.says", spanish ? "QwenAI dice:" : "QwenAI says:");
        add("screen.cortescombat.vendor.discount", spanish ? "Ali BaB\u00E1: -25%" : "Ali BaB\u00E1: -25%");
        for (com.cortes.combat.furfun.HeroClass hero : com.cortes.combat.furfun.HeroClass.values()) {
            add(hero.nameKey(), switch (hero) {
                case CHUD -> "Chud";
                case BOGUS -> "Bogus";
                case PINGUS -> "Pingus";
                case TRIPALOPUS -> "Tripalopus";
            });
            add(hero.descKey(), switch (hero) {
                case CHUD -> spanish
                        ? "+2 corazones de amor, +1 de da\u00F1o, -10% velocidad. Arma: Martillo de Guerra de Hierro."
                        : "+2 love hearts, +1 damage, -10% speed. Weapon: Iron War Hammer.";
                case BOGUS -> spanish
                        ? "-2 corazones de amor, +15% velocidad. Arma: Daga de Diamante."
                        : "-2 love hearts, +15% speed. Weapon: Diamond Dagger.";
                case PINGUS -> spanish
                        ? "-0,5 de da\u00F1o. Arma: Arcabuz y 8 Firestones."
                        : "-0.5 damage. Weapon: Arcabuz and 8 Firestones.";
                case TRIPALOPUS -> spanish
                        ? "+4 corazones de amor, +2 de da\u00F1o, +2 de armadura, -20% velocidad. Arma: Alabarda de Hierro."
                        : "+4 love hearts, +2 damage, +2 armor, -20% speed. Weapon: Iron Halberd.";
            });
        }
        addItem(ModItems.LENTE_AMATISTA, spanish ? "Lente de Amatista" : "Amethyst Lens");
        addItem(ModItems.FIRESTONE, "Firestone");
        // **El kit, la plantilla y los diez modulos.** El item es uno y el modulo se lee
        // en el tooltip, con su color. (o_o)
        addItem(ModItems.CROSSBOW_MODULE,
                spanish ? "Kit de Mejora de Ballesta" : "Crossbow Upgrade Kit");
        addItem(ModItems.CROSSBOW_TEMPLATE,
                spanish ? "Plantilla de Refuerzo de Ballesta"
                        : "Crossbow Reinforcement Template");
        add("tooltip.cortescombat.module.empty", spanish ? "Kit vacio" : "Empty kit");
        add("tooltip.cortescombat.module_line", spanish ? "Mejora: %s" : "Upgrade: %s");
        add("tooltip.cortescombat.crossbow_cursed",
                spanish ? "\u2298 No acepta encantamientos" : "\u2298 Takes no enchantments");
        add("tooltip.cortescombat.template.level",
                spanish ? "Refuerzo de ballesta: nivel %s"
                        : "Crossbow reinforcement: level %s");
        add("tooltip.cortescombat.template.desc",
                spanish ? "Sube la ballesta al nivel %s. Cada nivel: +1 de da\u00F1o y +5%% de velocidad por perno."
                        : "Raises the crossbow to level %s. Each level: +1 damage and +5%% bolt speed.");
        add("tooltip.cortescombat.crossbow_level",
                spanish ? "Refuerzo: nivel %s"
                        : "Reinforcement: level %s");
        add("tooltip.cortescombat.module.repeticion",
                spanish ? "Repetici\u00F3n" : "Repetition");
        add("tooltip.cortescombat.module.repeticion.desc",
                spanish ? "Carga un solo perno y dispara 2 + nivel pernos en r\u00E1faga secuencial; no se puede recargar mientras sale la r\u00E1faga. -20% da\u00F1o por perno, -36% cadencia, +10% dispersi\u00F3n."
                        : "Loads one bolt and fires 2 + level bolts in a sequential burst; cannot reload while the burst is firing. -20% damage per bolt, -36% fire rate, +10% spread.");
        add("tooltip.cortescombat.module.perno_pesado",
                spanish ? "Perno Pesado" : "Heavy Bolt");
        add("tooltip.cortescombat.module.perno_pesado.desc",
                spanish ? "Atraviesa 2 + nivel cuerpos; cada uno aumenta el da\u00F1o del siguiente. +25% da\u00F1o, -20% alcance."
                        : "Pierces 2 + level bodies; each one raises the damage of the next. +25% damage, -20% range.");
        add("tooltip.cortescombat.module.arpon",
                spanish ? "Arp\u00F3n" : "Harpoon");
        add("tooltip.cortescombat.module.arpon.desc",
                spanish ? "Cuerda visible; trae al blanco. Clavado en un bloque, agacharse tira de vos; al dejar de agacharse la cuerda se rompe. +poder por nivel. -30% da\u00F1o, +50% durabilidad."
                        : "Visible rope; reels the target in. Stuck in a block, crouching pulls you; releasing the crouch snaps the rope. +strength per level. -30% damage, +50% durability.");
        add("tooltip.cortescombat.module.detonante",
                spanish ? "Detonante" : "Detonator");
        add("tooltip.cortescombat.module.detonante.desc",
                spanish ? "Explota al impactar (radio +nivel) sin romper bloques. Al tirador lo empuja fuerte y lo da\u00F1a poco si est\u00E1 cerca. +25% da\u00F1o, -25% alcance, -20% durabilidad."
                        : "Bursts on impact (radius +level) without breaking blocks. Shoves the shooter hard and hurts them little if nearby. +25% damage, -25% range, -20% durability.");
        add("tooltip.cortescombat.module.sigilo",
                spanish ? "Sigilo" : "Stealth");
        add("tooltip.cortescombat.module.sigilo.desc",
                spanish ? "Sin ruido ni estela; emboscada (+da\u00F1o si no te apuntan), agachado m\u00E1s da\u00F1o y precisi\u00F3n, y los mobs te detectan 5% menos lejos por nivel. -10% da\u00F1o, +15% cadencia."
                        : "No sound or trail; ambush (+damage if not aimed at), sneaking adds damage and accuracy, and mobs detect you 5% less far per level. -10% damage, +15% fire rate.");
        add("tooltip.cortescombat.module.rebote",
                spanish ? "Rebote" : "Ricochet");
        add("tooltip.cortescombat.module.rebote.desc",
                spanish ? "Rebota en bloques y salta entre entidades con asistencia sutil y hereda la velocidad del perno. -15% da\u00F1o por rebote; -15% da\u00F1o, -30% alcance, +4% cadencia."
                        : "Bounces off blocks and hops between entities with subtle aim assist, keeping the bolt's speed. -15% damage per bounce; -15% damage, -30% range, +4% fire rate.");
        add("tooltip.cortescombat.module.carnada",
                spanish ? "Carnada de Invocador" : "Evoker's Bait");
        add("tooltip.cortescombat.module.carnada.desc",
                spanish ? "Una ola de Evoker Fangs da\u00F1a cerca sin tocar al tirador y lo cura al tirador. -60% da\u00F1o directo, -20% velocidad."
                        : "A wave of Evoker Fangs hurts nearby foes without touching the shooter and heals the shooter. -60% direct damage, -20% speed.");
        add("tooltip.cortescombat.module.cepo",
                spanish ? "Cepo" : "Shackle");
        add("tooltip.cortescombat.module.cepo.desc",
                spanish ? "Clava e inmoviliza al objetivo; los jefes solo se frenan. -25% da\u00F1o, -15% alcance, -23% cadencia."
                        : "Pins and roots the target; bosses are only slowed. -25% damage, -15% range, -23% fire rate.");
        add("tooltip.cortescombat.module.senuelo",
                spanish ? "Se\u00F1uelo" : "Bait Call");
        add("tooltip.cortescombat.module.senuelo.desc",
                spanish ? "Llama a los animales de caza a un punto muy amplio y les pega +50% m\u00E1s. No afecta monstruos ni jugadores. -20% da\u00F1o."
                        : "Calls game animals to a very wide point and deals +50% damage to them. Does not affect monsters or players. -20% damage.");
        add("tooltip.cortescombat.module.totem",
                spanish ? "T\u00F3tem" : "Totem");
        add("tooltip.cortescombat.module.totem.desc",
                spanish ? "Matar con la ballesta puede soltar un t\u00F3tem flotante que da Resistencia y Prisa al tirador."
                        : "Killing with the crossbow can drop a floating totem that gives the shooter Resistance and Haste.");

        // **The block, and `block.<ns>.<path>` rather than `item.`.** That is what a BlockItem's
        // description id is built from, so a line under `item.cortescombat.firestone_block` would
        // sit in the file and never be read. The name keeps "Firestone" in both languages for the
        // reason the item does: it is an English word already.
        add("block." + CortesCombat.MODID + ".firestone_block",
                spanish ? "Bloque de Firestone" : "Firestone Block");

        // **The nether reactor and the dead star.** The reactor is a block, so its key is
        // `block.<ns>.<path>`; the dead star is an item and goes through `addItem`. The dead star
        // is registered ahead of its use in phase two, and it is named now so it does not show its
        // key if it is ever held.
        add("block." + CortesCombat.MODID + ".nether_reactor",
                spanish ? "Reactor del Nether" : "Nether Reactor");
        add("block." + CortesCombat.MODID + ".residuo_astral",
                spanish ? "Residuo Astral" : "Astral Residue");
        addItem(ModItems.DEAD_STAR, spanish ? "Estrella Muerta" : "Dead Star");

        // **El nucleo del Guardian.** Es un item a mano -- no es un arma ni un material del
        // catalogo -- asi que su nombre se escribe aqui y no sale del bucle de las familias.
        addItem(ModItems.WARDEN_CORE, spanish ? "Núcleo del Guardián" : "Warden Core");

        // **The copper set, which is neither a weapon nor an ingredient.** Five tools and four
        // armour pieces -- vanilla's gear set that 1.21.1 does not ship. Spanish puts the material
        // behind with "de" and English in front, exactly like the catalogue's thirty, and for the
        // same grammatical reason.
        addItem(ModTools.COPPER_SWORD, spanish ? "Espada de Cobre" : "Copper Sword");
        addItem(ModTools.COPPER_PICKAXE, spanish ? "Pico de Cobre" : "Copper Pickaxe");
        addItem(ModTools.COPPER_AXE, spanish ? "Hacha de Cobre" : "Copper Axe");
        addItem(ModTools.COPPER_SHOVEL, spanish ? "Pala de Cobre" : "Copper Shovel");
        addItem(ModTools.COPPER_HOE, spanish ? "Azada de Cobre" : "Copper Hoe");
        addItem(ModArmor.COPPER_HELMET, spanish ? "Casco de Cobre" : "Copper Helmet");
        addItem(ModArmor.COPPER_CHESTPLATE, spanish ? "Pechera de Cobre" : "Copper Chestplate");
        addItem(ModArmor.COPPER_LEGGINGS, spanish ? "Grebas de Cobre" : "Copper Leggings");
        addItem(ModArmor.COPPER_BOOTS, spanish ? "Botas de Cobre" : "Copper Boots");

        // **The two copper effects.** The key is `effect.<namespace>.<path>`, which is what
        // `MobEffect#getDescriptionId` builds and what the HUD shows beside the icon.
        add("effect.cortescombat.antiseptic", spanish ? "Antiséptico" : "Antiseptic");
        add("effect.cortescombat.purification", spanish ? "Purificación" : "Purification");
        add("effect.cortescombat.revelacion", spanish ? "Revelación" : "Revelation");
    // El de la embestida tambien se dibuja en el HUD durante un segundo, y sin esta linea se
    // lee `cortescombat.lunge` -- el id crudo, que es como se pierde una textura que ya existe.
    add("effect.cortescombat.lunge", spanish ? "Embate" : "Lunge");
    // El de la embestida tambien se dibuja en el HUD durante un segundo, y sin esta linea se
    // lee `cortescombat.lunge` -- el id crudo, que es como se pierde una textura que ya existe.
    // **Los siete de combate, y todos hacen falta.** Sin su `effect.cortescombat.<id>` el HUD
    // muestra el id crudo -- `cortescombat.anti_healing` -- que es la forma mas fea de perder una
    // textura que ya esta dibujada. Y van juntos en vez de repartidos: cada encantamiento nuevo
    // que deje un efecto sin idioma va a fallar en el mismo sitio.
    add("effect.cortescombat.anti_healing", spanish ? "Anti-curación" : "Anti-Healing");
    add("effect.cortescombat.bleeding", spanish ? "Sangrado" : "Bleeding");
    add("effect.cortescombat.quebranto", spanish ? "Quebranto" : "Sunder");
    add("effect.cortescombat.vampiric", spanish ? "Vampírico" : "Vampiric");
    add("effect.cortescombat.drained", spanish ? "Drenado" : "Drained");
    add("effect.cortescombat.moco", spanish ? "Moco" : "Sniffles");
    add("effect.cortescombat.trabazon", spanish ? "Trabazón" : "Lockdown");
    add("effect.cortescombat.trombosis", spanish ? "Trombosis" : "Thrombosis");
    add("effect.cortescombat.desfase_astral", spanish ? "Desfase Astral" : "Astral Phase");

        if (spanish) {
            addSpanish();
        } else {
            addEnglish();
        }
    // **Gold's nine, and the mark they all feed.** `Toque de Midas`, `Eco de Oro`, `Peso Pluma`
    // and `Robo de Vida` are the names the design fixed, so they stay as they are written; the
    // descriptive ones are translated, because they are words and not brands.
    add("enchantment.cortescombat.midas_touch", spanish ? "Toque de Midas" : "Midas Touch");
    add("enchantment.cortescombat.midas_tool", spanish ? "Toque de Midas" : "Midas Touch");
    add("enchantment.cortescombat.gold_echo", spanish ? "Eco de Oro" : "Echo of Gold");
    add("enchantment.cortescombat.life_steal", spanish ? "Robo de Vida" : "Life Steal");
    add("enchantment.cortescombat.wind_walker", spanish ? "Velocidad del Viento" : "Wind Speed");
    add("enchantment.cortescombat.miner_frenzy", spanish ? "Fiebre del Minero" : "Miner's Fever");
    add("enchantment.cortescombat.golden_hands", spanish ? "Manos Doradas" : "Golden Hands");
    add("enchantment.cortescombat.golden_harvest", spanish ? "Cosecha Dorada" : "Golden Harvest");
    add("enchantment.cortescombat.feather_weight", spanish ? "Peso Pluma" : "Feather Weight");
    add("enchantment.cortescombat.phantom_strike", spanish ? "Golpe Fantasma" : "Phantom Strike");
    add("enchantment.cortescombat.phantom_block", spanish ? "Golpe Fantasma" : "Phantom Strike");
    add("effect.cortescombat.death_marked", spanish ? "Marcado de muerte" : "Marked for Death");

    // **La identidad de las armas nuevas, y son descriptivas: se traducen las dos.** Al revés que
    // los nombres de las armas icónicas (Ropera, Alabarda, Arcabuz quedan en español porque son
    // marcas), un encantamiento que dice lo que hace tiene que decirlo en el idioma del que lo lee.
    add("enchantment.cortescombat.steel_reflex", spanish ? "Reflejo de Acero" : "Steel Reflex");
    add("enchantment.cortescombat.audacity", spanish ? "Audacia" : "Audacity");
    add("enchantment.cortescombat.adrenalina", spanish ? "Adrenalina" : "Adrenaline");
    add("enchantment.cortescombat.rhythm_of_iron", spanish ? "Ritmo de Hierro" : "Iron Rhythm");
    add("enchantment.cortescombat.riposte", spanish ? "Contragolpe" : "Riposte");
    add("enchantment.cortescombat.dry_powder", spanish ? "Pólvora Seca" : "Dry Powder");
    add("enchantment.cortescombat.punta_fina", spanish ? "Punta Fina" : "Fine Point");
    add("enchantment.cortescombat.filo_astillado", spanish ? "Filo Astillado" : "Chipped Edge");
    add("enchantment.cortescombat.apunalar", spanish ? "Apuñalar" : "Backstab");
    add("enchantment.cortescombat.sanguijuela", spanish ? "Sanguijuela" : "Leech");
    add("enchantment.cortescombat.aventurero", spanish ? "Aventurero" : "Adventurer");
    add("enchantment.cortescombat.culata", spanish ? "Culata" : "Buttstroke");
    add("enchantment.cortescombat.estocada", spanish ? "Estocada Perforante" : "Piercing Thrust");
    add("enchantment.cortescombat.segundo_aliento", spanish ? "Segundo Aliento" : "Second Wind");
    add("enchantment.cortescombat.guardia_firme", spanish ? "Guardia Firme" : "Steady Guard");
    add("enchantment.cortescombat.cicatrizador", spanish ? "Cicatrizador" : "Bruiser");
    add("enchantment.cortescombat.destripamiento", spanish ? "Destripamiento" : "Gutting");
    add("enchantment.cortescombat.quebranto", spanish ? "Quebranto" : "Sunder");
    add("enchantment.cortescombat.desvio_vampirico", spanish ? "Desvío Vampírico" : "Vampiric Deflection");
    add("enchantment.cortescombat.mecha_corta", spanish ? "Mecha Corta" : "Short Fuse");
    add("enchantment.cortescombat.barredor", spanish ? "Barredor" : "Sweeper");
    add("enchantment.cortescombat.astilladora", spanish ? "Astilladora" : "Splinterer");
    add("enchantment.cortescombat.mella", spanish ? "Mella" : "Notch");
    add("enchantment.cortescombat.segunda_pasada", spanish ? "Segunda Pasada" : "Second Pass");
    add("enchantment.cortescombat.santa_muerte", spanish ? "Santa Muerte" : "Holy Death");
    add("enchantment.cortescombat.inercia", spanish ? "Inercia" : "Inertia");

    add("enchantment.cortescombat.ensarte", spanish ? "Ensarte" : "Skewer");
    add("enchantment.cortescombat.paliza", spanish ? "Paliza" : "Pummeling");
    add("enchantment.cortescombat.retirada", spanish ? "Retirada" : "Withdrawal");
    add("enchantment.cortescombat.sentencia", spanish ? "Sentencia" : "Sentence");
    add("enchantment.cortescombat.trabazon", spanish ? "Trabazón" : "Lockdown");
    add("enchantment.cortescombat.gripa", spanish ? "Gripa" : "Sniffles");
    add("enchantment.cortescombat.corte_gemelo", spanish ? "Corte Gemelo" : "Twin Cut");
    add("enchantment.cortescombat.capacitor", spanish ? "Capacitor" : "Capacitor");
    add("enchantment.cortescombat.rey_de_las_moscas", spanish ? "Rey de las Moscas" : "Fly Lord");
    add("enchantment.cortescombat.pala_antimaterial", spanish ? "Pala Antimaterial" : "Antimatter Shovel");
    add("enchantment.cortescombat.mungus", spanish ? "Mungus" : "Mungus");
    // **Los cuatro del Colimador.** Reemplazan a los viejos de la ametralladora. (o_o)
    add("enchantment.cortescombat.cascada", spanish ? "Cascada" : "Cascade");
    add("enchantment.cortescombat.deriva", spanish ? "Deriva" : "Drift");
    add("enchantment.cortescombat.pulido", spanish ? "Pulido" : "Polish");
    add("enchantment.cortescombat.horizonte", spanish ? "Horizonte" : "Horizon");

    // **Las descripciones, y viven en una TABLA, no en cuarenta y ocho lineas de Java.**
    //
    // Enchantment Descriptions (Darkhax) lee `enchantment.<modid>.<id>.desc` y lo muestra en el
    // tooltip. La clave lleva el ID: un nombre cambiado la rompe en silencio, y por eso un test
    // camina `CombatEnchantRules.IDS` + `GOLD_IDS`.
    //
    // El texto esta en `data/cortescombat/enchantment_descriptions.yaml` (es/en, UTF-8) y
    // `EnchantmentDescriptions` lo lee: agregar o corregir una descripcion es una entrada en ese
    // archivo y `runData`, sin tocar Java ni acordarse de dos ternarios en la misma linea.
    for (var entry : com.cortes.combat.enchant.EnchantmentDescriptions.all().entrySet()) {
        add("enchantment.cortescombat." + entry.getKey() + ".desc",
                spanish ? entry.getValue().es() : entry.getValue().en());
    }
    }

    /**
     * The Spanish strings, and the ones a player reads in this project's own language.
     *
     * <p>The recipe book description is one line rather than thirty: thirty entries that differ
     * only in the item name are not thirty translations, they are one translation typed thirty
     * times, and a translator asked to do that eventually leaves one of them in the other
     * language.</p>
     */

    private void addSpanish() {
        add("advancements.cortescombat.weapon", "Hecho a mano.");
        add("advancements.cortescombat.arcabuz",
                "Una caña, un mechero, un dispensador y madera. La Firestone es lo caro.");

        // **Una linea de historia por familia, y no una sola para las treinta.** La configuracion
        // del pedido: las treinta decian "Hecho a mano.", que es lo mismo que decir nada. Cada
        // familia lleva su frase, y la llave esta en `familia.<id>` para que el provider de
        // recetas la derive del enum en vez de sextuplicar un string a mano. Un
        // `ModLocales.ALL` nuevo aqui arriba se cae con LanguageFilesTest, no en juego.
        add("advancements.cortescombat.familia.ropera",
                "El acero fino que aprendio a pegar a distancia: alcance antes que todo.");
        add("advancements.cortescombat.familia.alabarda",
                "Pica, gancho y filo en un palo: barre lo que haya en el arco.");
        add("advancements.cortescombat.familia.martillo",
                "Contra armadura no hay sutileza, hay peso. Y cada golpe seguido suma.");
        add("advancements.cortescombat.familia.daga",
                "Rapida por encima de todo, y la unica con la base de madera.");
        add("advancements.cortescombat.familia.shotel",
                "La hoja curva del sable: parria, y su carga pega dos cortes.");
        add("advancements.cortescombat.familia.guantes",
                "Un par para las dos manos: alternan, y el cuarto golpe remata.");

        // %s and nothing else. TranslatableContents rejects every other format at render time with
        // "Unsupported format", so "%.1f" here would be a line that does not appear rather than a
        // line that is formatted. The numbers arrive pre-rounded as strings.
        add("tooltip.cortescombat.damage", "%s de daño");
        // **El aviso de las armas de dos manos.** El item de la offhand no desaparece: va al
        // inventario, y el mensaje lo dice para que el jugador no lo busque.
        add("message.cortescombat.two_handed",
                "\u2298 The weapon you are holding occupies both hands");
        // El Manyfold: el mensaje de muerte del cuerpo hundido en dos capas de Residuo Astral.
        // Se agrega tambien la variante .player porque si el jugador recibio un golpe antes de
        // morir, el juego elige esa clave con dos argumentos. (o_o)
        add("death.attack.cortescombat.manyfold",
                "%1$s dejó de ser alguien, el Manyfold lo ha reclamado.");
        add("death.attack.cortescombat.manyfold.player",
                "%1$s dejó de ser alguien, el Manyfold lo ha reclamado.");
        add("tooltip.cortescombat.charged_damage", "%s de daño cargado");
        add("tooltip.cortescombat.attack_speed", "%s golpes por segundo");
        add("tooltip.cortescombat.range", "%s de alcance");
        add("tooltip.cortescombat.durability", "Durabilidad: %s");
        // El empuje, base y cargado, igual que el daño tiene dos lineas. Ver WeaponTooltip.
        add("tooltip.cortescombat.knockback", "Empuje: %s");
        add("tooltip.cortescombat.charged_knockback", "Empuje cargado: %s");
        add("tooltip.cortescombat.targets", "Objetivos: %s");

        // **La mecanica de cada arma, para las siete que tienen una.** La prosa es prosa; los
        // numeros dentro de ella salen de MaceFall, ParryState, StreakState, ArcabuzState y
        // ArcabuzStats. Ver WeaponTooltip.mechanicLines.
        add("tooltip.cortescombat.mechanic.mace",
                "El daño es la caída: hasta %s, cayendo %s bloques. Pegar cancela el daño de caída");
        add("tooltip.cortescombat.mechanic.trident",
                "Click derecho lo lanza; cargado, trae al objetivo hacia ti");
        add("tooltip.cortescombat.mechanic.sabre",
                "Click derecho: parry. Ventana de %s s, cooldown de %s s");
        add("tooltip.cortescombat.mechanic.halberd",
                "Click derecho: barre todo el arco, y gasta el mismo cooldown que un golpe");
        add("tooltip.cortescombat.mechanic.ropera",
                "Click derecho: embestida hacia adelante, y atraviesa a varios");
        add("tooltip.cortescombat.mechanic.warhammer",
                "Escala con cada golpe seguido; la racha dura %s s");
        add("tooltip.cortescombat.mechanic.arcabuz",
                "Gasta una Firestone del inventario: click derecho recarga, click izquierdo dispara");
        // El Colimador: si tiene lente y cuanta le queda. (o_o)
        add("tooltip.cortescombat.colimador.lens", "Lente: %s / %s");
        add("tooltip.cortescombat.colimador.no_lens", "Sin lente");
        add("tooltip.cortescombat.arcabuz.reload", "Recarga: %s s");
        add("tooltip.cortescombat.arcabuz.shot", "Disparo: %s de daño");
        // La digestion de las comidas en el tooltip (con sprites propios). (o_o)
        add("tooltip.cortescombat.meal.satiety", "Saciedad: +%s s de digesti\u00f3n");
        add("tooltip.cortescombat.meal.saturation", "Saturaci\u00f3n: +%s puntos extra");

        // **La categoría, en azul, como la de vanilla.** Va primera en el bloque porque es la que
        // enmarca todas las de abajo: quien lee "Arma corta" sabe cómo leer el alcance que viene
        // después. Ver WeaponCategory para la taxonomía y por qué se clasifica por capacidad.
        add("tooltip.cortescombat.category.ranged", "Arma a distancia");
        add("tooltip.cortescombat.category.long", "Arma larga");
        add("tooltip.cortescombat.category.heavy", "Arma pesada");
        add("tooltip.cortescombat.category.short", "Arma corta");
        add("tooltip.cortescombat.category.medium", "Arma media");
        add("tooltip.cortescombat.category.natural", "Arma natural");
        add("tooltip.cortescombat.category.tool", "Herramienta");

        add("tooltip.cortescombat.size.very_small", "Radio muy pequeño");
        add("tooltip.cortescombat.size.small", "Radio pequeño");
        add("tooltip.cortescombat.size.medium", "Radio medio");
        add("tooltip.cortescombat.size.wide", "Radio ancho");
        add("tooltip.cortescombat.size.very_wide", "Radio muy ancho");
        add("tooltip.cortescombat.size.maximum", "Radio máximo");

        add("tooltip.cortescombat.special.multi_hit",
                "Click derecho: golpea a todo lo que hay en el cono");
        add("tooltip.cortescombat.special.parry",
                "Click derecho: parry, devuelve el golpe que le pegues");
        add("tooltip.cortescombat.special.slam",
                "Click derecho: golpe en el suelo");
        add("tooltip.cortescombat.special.shove",
                "Click derecho: empujón corto");
        add("tooltip.cortescombat.special.lunge",
                "Click derecho: embestida hacia adelante");
        add("tooltip.cortescombat.special.sweep",
                "Click derecho: barrido por el suelo");
        add("tooltip.cortescombat.special.throw",
                "Click derecho: lanzamiento");
        add("tooltip.cortescombat.special.fusee",
                "Click derecho: gasta una Firestone, y un segundo después quemo todo el cono");

        // By key and not by holder: there is no add(TagKey) overload for a creative tab and the
        // holder is not a TagKey, so the key is spelled out. It is the translation key, which is
        // also what the tab's title() looks up at runtime -- so these two cannot disagree.
        add(ModCreativeTabs.COMBAT_KEY, "Cortés Combat");
    }

    /**
     * The English strings, and the three weapon names are deliberately <b>not</b> in here.
     *
     * <p>"Iron Ropera", "Iron Alabarda" and "Iron Arcabuz" read in English and still name the
     * same weapons, because those three are the project's iconic names and translating them would
     * give the two languages two different sets of weapons. "Iron Dagger" and "Iron War Hammer"
     * <em>are</em> translated, because those two are descriptive rather than named. "Iron
     * Shotel" is the shotel.</p>
     */
    private void addEnglish() {
        add("advancements.cortescombat.weapon", "Made by hand.");
        add("advancements.cortescombat.arcabuz",
                "A bamboo, a firer, a dispenser and some wood. The Firestone is the expensive part.");

        // One story line per family. See the Spanish block for the why.
        add("advancements.cortescombat.familia.ropera",
                "Fine steel that learned to strike at a distance: reach above all.");
        add("advancements.cortescombat.familia.alabarda",
                "Spear, hook and edge on one pole: it sweeps whatever the arc holds.");
        add("advancements.cortescombat.familia.martillo",
                "Against armour there is no subtlety, only weight. Consecutive hits stack.");
        add("advancements.cortescombat.familia.daga",
                "Swift above everything, and the only one with a wooden grip.");
        add("advancements.cortescombat.familia.shotel",
                "The curved blade of the sabre: it parries, and a charge lands two cuts.");
        add("advancements.cortescombat.familia.guantes",
                "A pair for both hands: they take turns, and the fourth hit finishes.");

        add("tooltip.cortescombat.damage", "%s Damage");
        add("message.cortescombat.two_handed",
                "%1$s takes both hands: your %2$s went to your inventory.");
        add("death.attack.cortescombat.manyfold",
                "%1$s stopped being someone; the Manyfold has claimed them.");
        add("death.attack.cortescombat.manyfold.player",
                "%1$s stopped being someone; the Manyfold has claimed them.");
        add("tooltip.cortescombat.charged_damage", "%s Charged Damage");
        add("tooltip.cortescombat.attack_speed", "%s Attacks per Second");
        add("tooltip.cortescombat.range", "%s Reach");
        add("tooltip.cortescombat.durability", "Durability: %s");
        add("tooltip.cortescombat.knockback", "Knockback: %s");
        add("tooltip.cortescombat.charged_knockback", "Charged Knockback: %s");
        add("tooltip.cortescombat.targets", "Targets: %s");

        // The mechanic of each weapon, for the seven that have one. See the Spanish block.
        add("tooltip.cortescombat.mechanic.mace",
                "The damage is the fall: up to %s, falling %s blocks. Landing a hit cancels the fall");
        add("tooltip.cortescombat.mechanic.trident",
                "Right click throws it; charged, it pulls the target in");
        add("tooltip.cortescombat.mechanic.sabre",
                "Right click: parry. A %s s window, a %s s cooldown");
        add("tooltip.cortescombat.mechanic.halberd",
                "Right click: sweeps the whole arc, and costs the same cooldown as a hit");
        add("tooltip.cortescombat.mechanic.ropera",
                "Right click: forward lunge, and it passes through several");
        add("tooltip.cortescombat.mechanic.warhammer",
                "Escalates with each consecutive hit; the streak lasts %s s");
        add("tooltip.cortescombat.mechanic.arcabuz",
                "Spends a Firestone from the inventory: right click reloads, left click fires");
        // El Colimador: si tiene lente y cuanta le queda. (o_o)
        add("tooltip.cortescombat.colimador.lens", "Lens: %s / %s");
        add("tooltip.cortescombat.colimador.no_lens", "No lens");
        add("tooltip.cortescombat.arcabuz.reload", "Reload: %s s");
        add("tooltip.cortescombat.arcabuz.shot", "Shot: %s damage");
        // The meal digestion tooltip lines (with their own sprites). (o_o)
        add("tooltip.cortescombat.meal.satiety", "Satiety: +%s s of digestion");
        add("tooltip.cortescombat.meal.saturation", "Saturation: +%s extra points");

        // The category, in vanilla's own blue. See the Spanish block for why it goes first.
        add("tooltip.cortescombat.category.ranged", "Ranged Weapon");
        add("tooltip.cortescombat.category.long", "Long Weapon");
        add("tooltip.cortescombat.category.heavy", "Heavy Weapon");
        add("tooltip.cortescombat.category.short", "Short Weapon");
        add("tooltip.cortescombat.category.medium", "Medium Weapon");
        add("tooltip.cortescombat.category.natural", "Natural Weapon");
        add("tooltip.cortescombat.category.tool", "Tool");

        add("tooltip.cortescombat.size.very_small", "Very Small Radius");
        add("tooltip.cortescombat.size.small", "Small Radius");
        add("tooltip.cortescombat.size.medium", "Medium Radius");
        add("tooltip.cortescombat.size.wide", "Wide Radius");
        add("tooltip.cortescombat.size.very_wide", "Very Wide Radius");
        add("tooltip.cortescombat.size.maximum", "Maximum Radius");

        add("tooltip.cortescombat.special.multi_hit",
                "Right Click: hits everything in the cone");
        add("tooltip.cortescombat.special.parry",
                "Right Click: parry, returns the hit you take");
        add("tooltip.cortescombat.special.slam", "Right Click: ground slam");
        add("tooltip.cortescombat.special.shove", "Right Click: short shove");
        add("tooltip.cortescombat.special.lunge", "Right Click: forward lunge");
        add("tooltip.cortescombat.special.sweep", "Right Click: ground sweep");
        add("tooltip.cortescombat.special.throw", "Right Click: throw");
        add("tooltip.cortescombat.special.fusee",
                "Right Click: spends a Firestone, and a second later burns the whole cone");

        add(ModCreativeTabs.COMBAT_KEY, "Cortés Combat");
    }
}
