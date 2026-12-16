package com.cortes.combat.core.weapon;

import java.util.EnumMap;
import java.util.Map;

/**
 * The rules of the two hands, written once.
 *
 * <p><b>Why a table and not a question per call site.</b> There were three questions hiding
 * in "which hand does what", and each of them was going to be answered at a different place:
 * the guard asked whether the off hand may block, the swing asked which hand attacks, and the
 * animation asked whether the off hand is busy. Three copies of the same table is three
 * places where the answer can drift, and the shape of that drift is the worst kind: one
 * place says "the off hand is free" while the other says "it is occupied", and the player
 * sees a shield that does nothing.</p>
 *
 * <p><b>The table is keyed by profile, because the profile is the mould.</b> The halberd is
 * two handed whether it is wood or netherite, and a pack that wants a two handed weapon
 * declares the profile that is two handed. Nothing in here reads an item or a registry:
 * it is pure, and a bare JVM test can walk every rule.</p>
 */
public final class HandRules {

    private HandRules() {
    }

    /**
     * The speed both weapons lose while two of them are being fought at once.
     *
     * <p><b>A factor, and not a flat number of ticks.</b> The two weapons of a dual pair are
     * not the same weapon: a sword and a warhammer have different tempos, and a flat penalty
     * would be enormous on one and invisible on the other. A factor moves both of them by
     * the same proportion, which is what "both hands are busy" actually means.</p>
     *
     * <p><b>The number is a first guess and it is one number.</b> It is here, in one place,
     * so the playtest that tunes it changes one line and not three call sites.</p>
     */
    public static final float DUAL_SPEED_FACTOR = 0.75F;

    /**
     * The policy of a profile.
     *
     * <p><b>The table is explicit and it is complete on purpose.</b> An enum switch with a
     * default would be shorter, but then adding a profile would silently get the wrong
     * hands, and the wrong hands is invisible: a two handed weapon that does not take the
     * second hand still blocks with the off hand, and the player cannot tell why.</p>
     *
     * <p>The three lists are the General's, and they are not the obvious ones:</p>
     *
     * <ul>
     *   <li><b>Two handed:</b> the halberd and the arcabuz. The halberd is a polearm and the
     *       arcabuz is a firearm: both are handled with two hands. <b>The mace is not here</b>
     *       and it used to be: see its row in {@link #policies()} for why it went back to one
     *       hand.</li>
     *   <li><b>Dual:</b> the sword, the sabre, the warhammer and the axe. These are the ones
     *       that can be fought with in either hand.</li>
     *   <li><b>Everything else is single:</b> the bare fist, the dagger, the pickaxe, the
     *       shovel and the trident. The dagger is the interesting one: it is fast
     *       and light, and it stays single because the dual mode is not "light weapons",
     *       it is "one weapon in each hand". <b>La hoz (HOE) se paso a las de dos manos</b>:
     *       su slash horizontal alterna de lado con las dos manos, asi que ocupa la offhand
     *       como la alabarda. (o_o)</li>
     * </ul>
     */
    /**
     * El arco: <b>dos manos</b>, y no esta en la tabla de perfiles porque no es un perfil.
     *
     * <p>Un arco no pelea: no tiene cono, ni alcance de mele, ni carga de golpe, asi que no puede
     * ser un {@code WeaponProfile} sin mentir sobre lo que es. Pero si ocupa las dos manos -- la
     * derecha tensa y la izquierda sostiene -- y eso es una pregunta de manos, no de perfil. La
     * respuesta vive aca, con la tabla, y {@code Hands} la consulta por clase de item. (o_o)</p>
     *
     * <p><b>La ballesta NO.</b> Una ballesta se carga con una mano y se dispara con una: el
     * diseno pide poder llevar dos, y por eso su politica es la de todo lo que no es un arma. (^_^)</p>
     */
    public static final HandPolicy BOW = HandPolicy.TWO_HANDED;

    /**
     * El Colimador: <b>dos manos</b>, como el arcabuz, y por la misma razon -- no tiene perfil
     * de arma, asi que su politica vive al lado de la tabla y {@code Hands} la consulta por
     * clase de item. El taladro se sostiene con las dos manos y el brazo izquierdo va en el
     * astil. (o_o)
     */
    public static final HandPolicy COLIMADOR = HandPolicy.TWO_HANDED;

    private static final Map<WeaponProfile, HandPolicy> POLICIES = policies();

    private static Map<WeaponProfile, HandPolicy> policies() {
        Map<WeaponProfile, HandPolicy> map = new EnumMap<>(WeaponProfile.class);
        map.put(WeaponProfile.HALBERD, HandPolicy.TWO_HANDED);
        map.put(WeaponProfile.ARCABUZ, HandPolicy.TWO_HANDED);
        // **La maza volvio a ser de una mano, y el motivo es una sinergia que no es de este mod.**
        // Con las dos manos ocupadas la offhand no puede llevar una carga de viento, y la maza es
        // el arma que el juego base diseno alrededor de saltar y de la carga de viento: una maza
        // que ocupa las dos manos le apaga el combo entero a quien la usa como Mojang la penso.
        // Deja de ser "la maza es pesada" y pasa a ser "la maza se pelea con una mano y la otra
        // lleva el impulso". (o_o)
        map.put(WeaponProfile.MACE, HandPolicy.SINGLE);

        map.put(WeaponProfile.SWORD, HandPolicy.DUAL);
        map.put(WeaponProfile.SABRE, HandPolicy.DUAL);
        map.put(WeaponProfile.WARHAMMER, HandPolicy.DUAL);
        map.put(WeaponProfile.AXE, HandPolicy.DUAL);
        // The gloves are dual, and the reason is the same as the sword's: they are fought with
        // in either hand. What they add on top is that the pair takes turns (see
        // {@link #cyclesHands}), which is why their policy is written down here instead of
        // being a special case in the duel.
        map.put(WeaponProfile.GUANTES, HandPolicy.DUAL);

        map.put(WeaponProfile.NONE, HandPolicy.SINGLE);
        map.put(WeaponProfile.UNARMED, HandPolicy.SINGLE);
        map.put(WeaponProfile.PICKAXE, HandPolicy.SINGLE);
        map.put(WeaponProfile.SHOVEL, HandPolicy.SINGLE);
        // **La hoz ahora se maneja con las dos manos.** Su slash horizontal alterna de lado y
        // el diseno la paso a arma de dos manos: ocupa la offhand igual que la alabarda. (o_o)
        map.put(WeaponProfile.HOE, HandPolicy.TWO_HANDED);
        map.put(WeaponProfile.TRIDENT, HandPolicy.SINGLE);
        map.put(WeaponProfile.DAGGER, HandPolicy.SINGLE);
        return map;
    }

    /**
     * The hands of a profile. Unknown profiles are single, which is the answer that does not
     * take a hand away from anybody.
     */
    public static HandPolicy policyOf(WeaponProfile profile) {
        if (profile == null) {
            return HandPolicy.SINGLE;
        }
        return POLICIES.getOrDefault(profile, HandPolicy.SINGLE);
    }

    /**
     * Whether the profile is fought with in either hand.
     *
     * <p><b>The question the call sites ask, so they do not name the constants.</b> "Is this a
     * dual weapon" is a rule of this class; a call site that answers it by comparing against
     * {@code HandPolicy.DUAL} is a second opinion about the table, and the guard that says
     * the table lives in one place exists exactly to catch that.</p>
     */
    public static boolean isDual(WeaponProfile profile) {
        return policyOf(profile) == HandPolicy.DUAL;
    }

    /**
     * Whether the weapon takes both hands.
     *
     * <p><b>La misma forma que {@link #isDual}, y por el mismo motivo.</b> Un call site que
     * compara contra {@code HandPolicy.TWO_HANDED} tiene su propia opinion sobre la tabla, y
     * la tabla tiene que estar escrita una sola vez: el day que a weapon se agrege a una y no
     * a la otra, dos mitades del juego discreparon en silencio.</p>
     */
    public static boolean isTwoHanded(WeaponProfile profile) {
        return isTwoHanded(policyOf(profile));
    }

    /**
     * Whether these hands are the ones of a weapon of two hands.
     *
     * <p><b>La pregunta con una politica y no con un perfil</b>, para el lado que ya tiene la
     * politica en la mano (el item de la offhand, el de la main) y no necesita volver a
     * resolver el perfil.</p>
     */
    public static boolean isTwoHanded(HandPolicy policy) {
        return policy != null && policy.occupiesOffhand();
    }

    /**
     * Whether the off hand is busy because of what the main hand holds.
     *
     * <p><b>The question the indicator asks and the duel asks.</b> A two handed weapon in the
     * main hand means the off hand is holding the other half of it, and nothing else can be
     * there: it does not guard and it does not fight.</p>
     */
    public static boolean offhandOccupied(HandPolicy mainPolicy) {
        return mainPolicy != null && mainPolicy.occupiesOffhand();
    }

    /**
     * Whether the off hand may be the source of the block.
     *
     * <p><b>The rule the General asked for: the off hand's block is disabled when the main
     * hand is not blockable.</b> Three facts in, one answer out, and each of them is a
     * different reason:</p>
     *
     * <ul>
     *   <li>A two handed weapon <b>occupies</b> the off hand. There is no second hand
     *       free, so a shield there is a shield that does nothing.</li>
     *   <li>A main hand that is <b>not fighting</b> (empty, a block, a piece of bread) does
     *       not stand in the way. The classic kit -- shield in the off hand, nothing in the
     *       main -- still covers, because the rule is about the two hands disagreeing, not
     *       about the main hand being empty.</li>
     *   <li>A main hand that is <b>fighting but cannot block itself</b> does not vouch for
     *       a block. The guard is one posture with one cost, and a player holding an axe and
     *       a shield would get a full three point cover that the axe cannot even take part
     *       in -- which is exactly the free block the unified guard was built to prevent.</li>
     * </ul>
     *
     * @param mainPolicy   the hands of the main hand's weapon
     * @param mainFights   whether the main hand's weapon is a weapon at all
     * @param mainCanGuard whether the main hand's item is worth a guard of its own
     */
    public static boolean offhandMayBlock(HandPolicy mainPolicy, boolean mainFights,
                                           boolean mainCanGuard) {
        if (offhandOccupied(mainPolicy)) {
            return false;
        }
        if (!mainFights) {
            return true;
        }
        return mainCanGuard;
    }

    /**
     * Whether the player is fighting with two weapons at once.
     *
     * <p><b>Both hands have to be dual.</b> A dual weapon in one hand and a shield in the
     * other is the ordinary kit, and it is not a duel: the off hand is covering, which is a
     * posture that stops you from swinging.</p>
     */
    public static boolean dualMode(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return mainPolicy == HandPolicy.DUAL && offPolicy == HandPolicy.DUAL;
    }

    /**
     * The speed factor that applies to the weapons in these hands.
     *
     * <p><b>One while there is one weapon, less while there are two.</b> The factor is the
     * same for both hands: the cost of a duel is that both weapons are slower, and it is
     * the same cost because the hands are busy in the same way.</p>
     */
    public static float speedFactor(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return dualMode(mainPolicy, offPolicy) ? DUAL_SPEED_FACTOR : 1.0F;
    }

    /**
     * Whether the off hand's weapon can attack.
     *
     * <p><b>The question the General asked, y la respuesta tiene dos partes.</b> El arma de la
     * offhand ataca solo si **es un arma** y **es dual**: un bloque, una antorcha o un escudo en
     * la offhand no atacan jamas. La primera parte es la invariante del proyecto ("lo que no
     * pelea no pelea") y la segunda es la de las manos: un arma de una mano no se pelea con la
     * otra.</p>
     */
    public static boolean offhandIsWeapon(WeaponProfile offProfile) {
        return offProfile != null
                && com.cortes.combat.item.WeaponKinds.fights(offProfile)
                && policyOf(offProfile) == HandPolicy.DUAL;
    }

    /**
     * Whether the two hands are duelling.
     *
     * <p><b>Las dos tienen que ser duales y pelear.</b> Una espada y un escudo es el kit de
     * siempre, no un duelo: la offhand esta cubriendo, y cubrir es una postura que prohibe
     * golpear.</p>
     *
     * <p><b>Y un par de guantes NO es un duelo.</b> El duelo reparte los botones: izquierda para
     * la offhand, derecha para la main. Los guantes reparten las <em>manos</em>: los dos botones
     * pegan y las manos se turnan. Son dos maneras distintas de usar las dos manos, y por eso el
     * par de guantes tiene su propia pregunta ({@link #glovePair}) y no se camufla de duelo.</p>
     */
    public static boolean isDuel(WeaponProfile mainProfile, WeaponProfile offProfile) {
        if (glovePair(mainProfile, offProfile)) {
            return false;
        }
        return offhandIsWeapon(offProfile)
                && mainProfile != null
                && com.cortes.combat.item.WeaponKinds.fights(mainProfile)
                && HandPolicy.DUAL == policyOf(mainProfile);
    }

    /**
     * Whether these two hands are a pair of gloves.
     *
     * <p><b>Los dos lados tienen que ser guantes.</b> Un guante en la main y un escudo en la
     * offhand no es un par: es un guante y un escudo, y el guante pelea solo. La regla es
     * simetrica a proposito -- no es "la main es un guante", es "las dos manos son guantes",
     * porque lo que cambia es el reparto del trabajo entre las dos manos.</p>
     */
    public static boolean glovePair(WeaponProfile mainProfile, WeaponProfile offProfile) {
        return mainProfile == WeaponProfile.GUANTES && offProfile == WeaponProfile.GUANTES;
    }

    /**
     * Lo que frena a <b>un guante sin su pareja</b>.
     *
     * <p><b>El arma es el PAR, y medio par no es medio arma: es una mano con chapa.</b> Con un
     * guante solo el jugador no reparte las manos, no tiene turno y no tiene remate, pero se
     * quedaba con la velocidad del par -- cuatro coma dos cinco de attack speed, la mas rapida del
     * juego -- y eso convertia "me falta la mitad" en "tengo la mejor arma a media potencia". El
     * reporte del playtest fue exacto: "cuando llevas un solo guante golpeas muy rapido".</p>
     *
     * <p><b>0,55 es casi el doble de ticks entre golpes.</b> Multiplica la velocidad, asi que por
     * debajo de uno <b>frena</b> -- la trampa que el proyecto ya pago una vez con la espada. Ocho o
     * nueve ticks contra los cinco del par: mas lento que una daga, que es la escala correcta para
     * un arma que perdio la razon por la que existe.</p>
     */
    public static final float LONE_GLOVE_FACTOR = 0.55F;

    /**
     * El freno de un guante suelto: uno cuando las dos manos son guantes, o cuando la pregunta no
     * es sobre un guante.
     *
     * <p><b>Simetrica y sobre los dos perfiles</b> porque las dos manos pasan por aca: la main la
     * pregunta con el perfil de la offhand y la offhand al reves. Un metodo que solo mirara "la
     * mano que golpea" dejaria el guante de la izquierda corriendo a la velocidad del par. (o_o)</p>
     */
    public static float loneGloveFactor(WeaponProfile here, WeaponProfile other) {
        if (here != WeaponProfile.GUANTES || other == WeaponProfile.GUANTES) {
            return 1.0F;
        }
        return LONE_GLOVE_FACTOR;
    }

    /**
     * Si el F sobre un stack de guantes <b>parte el stack</b> en vez de moverlo entero. (o_o)
     *
     * <p><b>La regla de comodidad: un par se pone con un solo F.</b> Los guantes apilan de a dos
     * -- es media pareja, no un par -- asi que el swap vanilla manda <em>los dos</em> a la offhand
     * y el jugador termina con una mano cargada y la otra vacia, que es justo lo que no queria. Con
     * la offhand libre, un F lleva uno y deja el otro en la main: el jugador queda con la pareja
     * puesta en un toque.</p>
     *
     * <p>Sin offhand libre no se parte: si hay un escudo ahi, mover un guante lo desplazaria y eso
     * es una perdida silenciosa disfrazada de comodidad. En ese caso el swap es el de siempre.</p>
     *
     * <p>Puro y con numeros: la clase no toca el juego y un test de JVM pelada lo camina.</p>
     *
     * @param mainCount     cuantos guantes hay en la main
     * @param offhandEmpty  si la offhand esta vacia (hay lugar para el otro)
     */
    public static boolean splitsGloveSwap(int mainCount, boolean offhandEmpty) {
        return offhandEmpty && mainCount > 1;
    }

    /**
     * Whether these hands may charge a swing.
     *
     * <p><b>Un duelo no carga.</b> Cargar es un compromiso: el jugador sostiene el golpe y paga
     * con tiempo. Con las dos manos peleando no queda mano con la que sostener nada, asi que las
     * dos armas pegan plano. El precio que el duelo ya cobraba era el tempo (0.75); esto es el
     * otro lado de la misma moneda.</p>
     *
     * <p><b>La pregunta es de la tabla y no de un llamador.</b> El dano del server, la barra del
     * cliente, el viento del viewmodel y el FOV preguntan lo mismo; una respuesta escrita cuatro
     * veces es la forma exacta en que la barra y el dano terminan contando cosas distintas.</p>
     *
     * @param mainProfile the hands of the main hand's weapon
     * @param offProfile  the hands of the off hand's weapon
     */
    public static boolean chargeAllowed(WeaponProfile mainProfile, WeaponProfile offProfile) {
        return !isDuel(mainProfile, offProfile);
    }

    /**
     * Whether this weapon's hand is decided by the weapon and not by the button.
     *
     * <p><b>Los guantes y solo los guantes.</b> Todas las demas armas reparten las manos por
     * boton (el duelo) o las toman por la politica (una de dos manos). Los guantes eligen la
     * mano <em>turno por turno</em>, y por eso el server -- no el boton -- decide cual de las dos
     * golpea.</p>
     *
     * <p>La pregunta vive aqui y no en un {@code if} del cliente: el duel, la guarda y el
     * viewmodel preguntan lo mismo, y tres respuestas distintas a "quien golpea" son tres
     *ermanos que se contradicen.</p>
     */
    public static boolean cyclesHands(WeaponProfile profile) {
        return profile == WeaponProfile.GUANTES;
    }

    /**
     * What a press of the use button does.
     *
     * <p><b>Cuatro salidas y una sola pregunta.</b> Es el arbitration que el General pidio, y
     * vive aqui para que ni el cliente ni el server lo decidan por su cuenta.</p>
     */
    public enum PressOutcome {
        /** The press attacks. */
        ATTACK,
        /** The press interacts with the block under the cursor: placing, opening, pressing. */
        BLOCK_INTERACTION,
        /** The press uses the item in hand: eating, drinking, drawing. */
        ITEM_USE,
        /** The press is nobody's: vanilla owns it. */
        VANILLA
    }

    /**
     * The arbitration of a press, in the order the General asked for.
     *
     * <p><b>1. Poner bloques SIEMPRE es prioridad.</b> Un bloque bajo la mira se coloca, aunque
     * la offhand tenga un arma: el jugador que quiere colocar esta colocando, y un golpe que se
     * come la colocacion es un bug que se siente como "el juego me ignoro".</p>
     *
     * <p><b>2. Atacar tiene prioridad sobre interactuar.</b> En plena pelea, el boton es un
     * ataque; que el item en la mano tambien se pueda usar es un detalle, no una intencion del
     * jugador. Es lo contrario de "atacar mientras comes", que es una interrupcion.</p>
     *
     * <p><b>3. Y lo demas es de vanilla.</b></p>
     *
     * @param blockInteraction whether the press would interact with the block under the cursor
     * @param itemUse          whether the press would use the item in hand
     * @param canAttack        whether an attack is possible at all
     */
    public static PressOutcome decide(boolean blockInteraction, boolean itemUse,
                                       boolean canAttack) {
        if (blockInteraction) {
            return PressOutcome.BLOCK_INTERACTION;
        }
        if (canAttack) {
            return PressOutcome.ATTACK;
        }
        if (itemUse) {
            return PressOutcome.ITEM_USE;
        }
        return PressOutcome.VANILLA;
    }

    /**
     * Whether the off hand may hold an item while the main hand holds this one.
     *
     * <p><b>Dos preguntas, y las dos son de la tabla.</b> La primera: el arma de la main ocupa
     * la offhand (una alabarda se maneja con las dos manos, asi que no hay segunda mano libre
     * para un escudo). La segunda: <b>un arma de dos manos no va en la offhand</b>, porque
     * necesita las dos manos y en la offhand solo tiene una: un arma de dos manos en la
     * izquierda es un arma a la que le falta la mitad.</p>
     *
     * <p><b>Y lo que no esta en la offhand esta bien: la regla es sobre el arma, no sobre el
     * slot.</b> Una antorcha o un bloque en la offhand no molestan; lo que molesta es el arma
     * que se pelea con dos manos.</p>
     *
     * @param mainPolicy the hands of the main hand's weapon
     * @param offPolicy  the hands of the item that wants to go in the off hand
     */
    public static boolean offhandAccepts(HandPolicy mainPolicy, HandPolicy offPolicy) {
        if (offPolicy == HandPolicy.TWO_HANDED) {
            return false;
        }
        return !offhandOccupied(mainPolicy);
    }

    /**
     * Whether the swap of the two hands is legal.
     *
     * <p><b>La pregunta es sobre el estado DESPUES.</b> El swap intercambia las dos manos, asi
     * que lo que hay que mirar no es lo que hay ahora sino lo que habria: si la main tiene una
     * alabarda y la offhand un escudo, el swap dejaria la alabarda en la offhand, que es un arma
     * a la que le falta la mitad, y el escudo en la main, que es un arma que no pelea.</p>
     *
     * <p>Y el caso que de verdad molesta: una alabarda en la main y un escudo en la offhand no
     * son un estado legal (la alabarda ocupa la offhand), asi que el swap tampoco lo es.</p>
     */
    public static boolean swapIsLegal(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return offhandAccepts(offPolicy, mainPolicy);
    }

    /**
     * Whether the off hand's weapon can attack.
     *
     * <p><b>The gate of the off hand attack, and it asks two questions.</b> The weapon has
     * to be a dual one, and the main hand has to have left the off hand alone.</p>
     */
    public static boolean offhandCanAttack(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return !offhandOccupied(mainPolicy) && offPolicy != null && offPolicy.canFightInOffhand();
    }
}
