package com.cortes.combat.client;

import com.cortes.combat.platform.CombatPackets;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.guard.GuardStats;
import com.cortes.combat.net.SpecialHeldPayload;
import com.cortes.combat.net.SpecialPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * The player's <b>use binding</b>, when it means a special instead of a guard.
 *
 * <p><b>"Use" is the binding and not the right mouse button.</b> The report that made this
 * explicit: a player who rebinds use held the arcabuz, pressed their real use key on a block,
 * and got a press that only worked facing a block plus a reload sound repeating without ever
 * loading -- because the press paths disagreed about which physical input "use" was. Reading
 * {@code options.keyUse} makes the press and vanilla's own use the same question.</p>
 *
 * <p><b>The guard is asked first and wins if it can.</b> The guard reads either hand, so a player
 * holding a halberd with a shield in the off hand presses the right button and gets a block: that
 * is what the unified guard is, and a special that stole the button from it would be a special
 * that changed behaviour by what happened to be in the other hand.</p>
 *
 * <p>With nothing to block with, the weapon's special takes it. Four of the five new families
 * cannot guard at all, and the halberd is one of them, which is the whole reason this class
 * exists: those weapons used to have a right button that raised a shield and did nothing else.</p>
 *
 * <p>Same refusals as the attack button, in the same order, because the same reasons apply: a
 * screen owns the click, eating owns the click, and a spectator owns nothing.</p>
 */
public final class SpecialInputHandler {

    /**
     * What the server was last told about the right button.
     *
     * <p>The client-side mirror of the attachment's flag, and it exists so the tick can decide
     * whether a change is worth a packet. It is reset on logout by {@link #forget()} rather than
     * left to the next join: a new session has a new window, and whatever the old one was doing is
     * not a fact about this one.</p>
     */
    private static boolean lastSentHeld;

    /**
     * Si la especial de ESTE press ya se disparo.
     *
     * <p><b>Existe porque vanilla repite el uso mientras la tecla esta abajo.</b> Leido en
     * {@code Minecraft#handleKeybinds}: cuando el jugador sostiene {@code keyUse}, cada cuatro
     * ticks vuelve a llamar {@code startUseItem}, y en un arma que no arranca un uso de item eso
     * significa un {@code useItemOn}/{@code interact} nuevo cada cuatro ticks. Sin este latch, la
     * especial se dispara cinco veces por segundo mientras el jugador mantiene apretado -- y en
     * el arcabuz eso es el sonido de recarga arrancando y cortandose en bucle, que es exactamente
     * el "spam de sonidos sin cargar" del reporte. <b>Un press es una especial.</b> (⌒‿⌒)</p>
     */
    private static boolean firedThisHold;

    private SpecialInputHandler() {
    }

    /**
     * The release, handled as its own event and not as the absence of a press.
     *
     * <p>The one thing this class must not do is send a packet per {@code MouseButton} event,
     * because that event fires on press <em>and</em> on release. One click of the right button
     * then became two: the press loaded the arcabuz, and the release -- a few hundredths of a
     * second later -- found it loaded and lit the fuse. The gun fired on its own a second after
     * being reloaded.</p>
     *
     * <p>{@code SwingInputHandler} has had the {@code getAction() == GLFW_PRESS} filter for the
     * whole life of the project. The arcabuz is the only weapon where the damage showed up, because
     * it is the only weapon where a press and a release twenty ticks apart mean two different
     * things.</p>
     */
    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (!UseInput.matchesMouse(event.getButton())) {
            return;
        }
        if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_RELEASE) {
            // El release rearma la especial: sin esto, un press dentro del mismo tick del release
            // se perderia contra el latch del hold anterior. (⌒‿⌒)
            firedThisHold = false;
            // **Y en un duelo, el release es el de la MAIN.** El boton derecho del duelo es el
            // ataque de la main, y su release es lo que cierra ese swing. Vale igual para el
            // raton y para el teclado: el boton de usar puede ser cualquiera de los dos.
            LocalPlayer released = Minecraft.getInstance().player;
            if (DuelInput.isDuel(released)) {
                OffhandSwing.release(Minecraft.getInstance());
            } else if (com.cortes.combat.hands.Gloves.isPair(released)) {
                SwingInputHandler.releaseWithTheRightButton(Minecraft.getInstance());
            }
            return;
        }
        if (event.getAction() != org.lwjgl.glfw.GLFW.GLFW_PRESS) {
            return;
        }
        press();
    }

    /**
     * La mitad de teclado del binding de usar.
     *
     * <p>Sin esto, un jugador que puso "usar" en una letra seguia disparando la especial solo por
     * el camino del mundo ({@code useItemOn}/{@code interact}) -- de ahi el "solo funciona mirando
     * un bloque" del reporte: el aire no pasa por ninguno de esos dos. (⌒‿⌒)</p>
     */
    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (!UseInput.matchesKey(event.getKey(), event.getScanCode())) {
            return;
        }
        if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_RELEASE) {
            firedThisHold = false;
            // **Y en un duelo, el release es el de la MAIN.** El boton derecho del duelo es el
            // ataque de la main, y su release es lo que cierra ese swing. Vale igual para el
            // raton y para el teclado: el boton de usar puede ser cualquiera de los dos.
            LocalPlayer released = Minecraft.getInstance().player;
            if (DuelInput.isDuel(released)) {
                OffhandSwing.release(Minecraft.getInstance());
            } else if (com.cortes.combat.hands.Gloves.isPair(released)) {
                SwingInputHandler.releaseWithTheRightButton(Minecraft.getInstance());
            }
            return;
        }
        if (event.getAction() != org.lwjgl.glfw.GLFW.GLFW_PRESS) {
            return;
        }
        press();
    }


    /**
     * The press, split out so the tick can ask the same question and reach the same answer.
     *
     * <p>{@link #reconcileWithTheButton()} answers "should the server hear about the button" every
     * tick, and on the tick the button goes down that answer is yes and the press is sent from
     * here. One place builds the packet, so a second route to it cannot disagree about the
     * refusals.</p>
     */
    private static void press() {
        Minecraft mc = Minecraft.getInstance();
        // The button can be pressed on the title screen or while a world loads, and a null
        // connection there takes the render thread with it.
        if (mc.getConnection() == null || mc.level == null) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || player.isSpectator() || player.isUsingItem()) {
            return;
        }
        // **Los dos botones juntos son la habilidad del par del Guardian.** El derecho no golpea
        // ni dispara una especial: la intencion la manda el reloj del cliente, que ve las dos
        // teclas, y el servidor es el que la cobra. (o_o)
        if (WardenSonicClient.claimsTheButtons(mc)) {
            return;
        }

        // **En un duelo el boton derecho es el ATAQUE de la MAIN.**
        //
        // <p>La regla del General: "atacar tiene prioridad sobre interactuar, para no
        // interrumpir al jugador en plena pelea". Un cofre que se abre en medio de un combate es
        // una interrupcion; un ataque es lo que el jugador pidio.</p>
        //
        // <p>Y "poner bloques siempre es prioridad": si la main tiene un bloque y el cursor
        // esta sobre una cara de un bloque, la colocacion gana y el click no es un ataque. La
        // regla que decide esto vive en {@code HandRules#decide}, y es pura.</p>
        if (DuelInput.rightButtonIsTheAttack(mc, player)) {
            // **El secundario es de la OFFHAND cuando es un duel.** El reparto del General:
            // "ataque principal -> derecha, ataque secundario -> izquierda". Y con un par de
            // guanteletes el secundario es un golpe mas, con el turno de las manos (los
            // guanteletes no son un duel: `HandRules#isDuel` lo dice).
            if (com.cortes.combat.hands.Gloves.isPair(player)) {
                SwingInputHandler.pressWithTheRightButton(mc);
            } else {
                OffhandSwing.press(mc);
            }
            return;
        }

        // **Air is the only case decided here.** Everything else waits for the world.
        //
        // Read out of `Minecraft#startUseItem` in 1.21.1: a right click resolves in three
        // possible orders and the *first* one that consumes the action ends the click.
        //
        //   1. `hitResult.getType() == ENTITY` -> `gameMode.interactAt` / `interact`. Consumes -> done.
        //   2. `hitResult.getType() == BLOCK`  -> `gameMode.useItemOn`.       Consumes -> done.
        //   3. and only if neither consumed   -> `gameMode.useItem`, which is the item's own use.
        //
        // So a crafting table, a chest, a door, a lever and a villager all take the button before
        // the item ever gets asked, and a weapon with a right click that fires anyway is spending
        // the same press twice. **And that is why the decision is not made here any more:** which
        // of the three consumed the action is a fact the world produces, not a fact the crosshair
        // can guess. Guessing needs "is this block interactive?", and there is no side-effect-free
        // way to ask that on the client -- vanilla's answer comes from running the interaction, so
        // asking meant doing, and the old guess ("every block consumes") meant a musket aimed at a
        // wall of stone was a musket aimed at nothing.
        //
        // The press then only fires on air; the other two cases come back through
        // `SpecialRightClickMixin`, which reads the result the world already produced.
        if (mc.hitResult != null
                && mc.hitResult.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            return;
        }
        afterTheWorldDeclined();
    }

    /**
     * The special, fired once the world has been given its chance at the click.
     *
     * <p>Called from {@link #press()} when the crosshair is on nothing, and from
     * {@code SpecialRightClickMixin} when the block or the entity under it did not consume the
     * action. <b>Both routes end here, and only here,</b> so the guard, the packet and the
     * predictions are decided once and cannot disagree with each other.</p>
     */
    public static void afterTheWorldDeclined() {
        if (!com.cortes.combat.client.SyncedSettings.combatRework()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.level == null) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || player.isSpectator() || player.isUsingItem()) {
            return;
        }
        // **En un duelo no hay especial.** El boton derecho es el ataque de la main, y el
        // ataque que se lanzo al press ya esta en camino: disparar la especial ademas seria
        // hacer dos cosas con un click.
        if (DuelInput.isDuel(player)
                || com.cortes.combat.hands.Gloves.isPair(player)) {
            return;
        }
        // **La comida de la offhand manda** sobre el arma o el escudo: el boton derecho es comer,
        // y la especial no se dispara encima del bocado. (o_o)
        if (DuelInput.offhandFoodHasPriority(player)) {
            return;
        }
        // Una tecla sostenida es una sola especial. Ver el javadoc del campo. (￣ε￣＠)
        if (firedThisHold) {
            return;
        }
        // **Un arma con modos alterna de stance en vez de disparar una especial.** El boton ya
        // paso la puerta del mundo (solo en aire / no usable), asi que aca hay una sola decision:
        // si el arma declara modos, el click derecho la cambia y no toca la especial. (o_o)
        if (!com.cortes.combat.platform.ItemStances.of(player.getMainHandItem()).isEmpty()) {
            com.cortes.combat.net.StanceTogglePayload toggle =
                    new com.cortes.combat.net.StanceTogglePayload(player.getMainHandItem());
            // **Se pregunta el canal antes de mandar**: contra un server con un jar anterior,
            // NeoForge tira UnsupportedOperationException en vez de ignorar el mensaje. (o_o)
            if (CombatPackets.hasChannel(toggle)) {
                CombatPackets.sendToServer(toggle);
                // **El cambio no es gratis, y el cliente lo predice.** Durante la ventana no se
                // puede atacar; ver StanceSwitch. Sin esto el brazo se moveria y el server
                // rechazaria el golpe, que es el click que no hace nada. (o_o)
                com.cortes.combat.client.SwingInputHandler.blockAttacks(
                        com.cortes.combat.stance.StanceSwitch.TICKS);
            }
            firedThisHold = true;
            return;
        }
        WeaponStats stats = WeaponStats.of(player.getMainHandItem());
        // **La puerta tiene que preguntar QUIEN da el boton, y no que dice el perfil.**
        //
        // Aca habia un `stats.special() == NONE -> return` a secas, y eso dejaba afuera a la pala
        // entera: el perfil de la pala tiene la especial en NONE **a proposito** -- se le saco el
        // SWEEP copiado en la ronda de las seis herramientas -- y el boton derecho del orbe lo da el
        // ENCANTAMIENTO, que el perfil no puede ver. Sin paquete, la rama del servidor no corre
        // nunca y el encantamiento no hace nada, que es exactamente lo que reporto el playtest.
        //
        // Es la misma forma de bug que el `return` que una vez entrego el click entero de la ropera
        // a vanilla: un gate escrito sobre la pregunta facil en vez de sobre la pregunta correcta.
        if (stats.special() == SpecialType.NONE && !orbGranted(player)) {
            return;
        }

        // The guard is asked before the special, from either hand. Anything that can block takes
        // the button, and only a player holding nothing that blocks gets the special.
        if (GuardStats.best(player).canGuard()) {
            return;
        }

        CombatPackets.sendToServer(new SpecialPayload(player.getMainHandItem()));

        // **And the button itself, before the press lands.**
        //
        // The server's reload advances on a flag this class owns, and that flag starts false. If
        // the press arrived without it, the reload would begin and then sit at fifty ticks until
        // the player let go and pressed again -- which is the "no reload time at all" bug wearing
        // a different hat.
        //
        // Setting the local mirror here too, so the tick's reconciliation sees no change and does
        // not send this a second time.
        lastSentHeld = true;
        CombatPackets.sendToServer(new SpecialHeldPayload(true));
        // Y el press queda gastado: la repeticion de vanilla no es otra intencion. (⌒‿⌒)
        firedThisHold = true;

        // The sweep's arc, predicted on the press.
        //
        // **Only this one special, and only while the weapon is actually ready.**
        //
        // The lunge and the parry are driven by the server's own state because both are more than
        // a weapon moving -- one is the body going somewhere and the other is a window the server
        // is holding open -- and drawing them on the press would show a step the server refused.
        // A sweep is a weapon travelling, so predicting it on the press is right, and that is
        // exactly what made it wrong: the sweep costs four halberd swings now, so the button is
        // pressed and refused constantly, and the arc played every single time.
        //
        // **`cooldownRatio() >= 1.0F` is the same gate the lunge's prediction already used**, and
        // `cooldownRatio` is the readiness, not the remaining cooldown: one means ready to swing.
        // Without it the client animates a swing that no enemy ever saw.
        if (stats.special() == SpecialType.MULTI_HIT && ClientCombatState.cooldownRatio() >= 1.0F) {
            ItemViewModel.onSweep();
        }

        // The lunge's animation is predicted on the press, and the prediction is only ever wrong
        // in a way that costs a packet.
        //
        // Unlike the parry -- where the server owns a five second lockout the client cannot see
        // into -- the lunge's price is the ordinary attack cooldown, which the client already has
        // synced. So it can be gated on the same number the server gates on, and if the two ever
        // disagree the player sees a step that hit nothing rather than a hit with no step. The
        // first one is recoverable and the second one is a lie about a swing the player took.
        //
        // The reason it is the client's own clock and not a packet: the step has to begin on the
        // frame of the press or the blade is extended while the player is still standing where
        // they were.
        // `cooldownRatio` is READINESS, not progress: 1 means the next swing is allowed. Gating on
        // "ready" as if it were zero is the mirror of the parameter-naming bug this project has
        // paid for once, and it made the lunge predict itself only while the ropera was on
        // cooldown -- which is exactly never, at the moment the player would use it.
        if (stats.special() == SpecialType.LUNGE && ClientCombatState.cooldownRatio() >= 1.0F) {
            ClientCombatState.startLunge();
            // **The movement happens here, on the client.** The server cannot do it: a position it
            // sets is overwritten by the movement report the client sends every tick, and a velocity
            // it sets is simply ignored for a player. Teleporting around that worked but juddered,
            // because ten to thirty discrete corrections are ten to thirty jerks. The client's own
            // physics is smooth and it already knows where the player is.
            int tier = player.getMainHandItem().getItem()
                    instanceof com.cortes.combat.item.CortesWeaponItem weapon
                    ? weapon.material().rank() : 0;
            // **Retirada: agachado, y el lunge sale para atras.**
            //
            // Se decide aca porque es donde se decide el impulso, y el cliente es quien lo da. Los
            // dos lados leen lo mismo -- el agachado esta sincronizado y el encantamiento esta en el
            // stack -- asi que no hay paquete nuevo ni un segundo reloj: es la misma pregunta
            // hecha dos veces a los mismos datos.
            boolean retreating = player.isShiftKeyDown()
                    && com.cortes.combat.enchant.CombatEnchantments.level(
                            player.level().registryAccess(), player.getMainHandItem(),
                            com.cortes.combat.enchant.CombatEnchantments.RETIRADA) > 0;
            LungeMotion.begin(player, tier, retreating);
        }
    }

    /**
     * Every tick, ask the window what the right button is doing.
     *
     * <p><b>Not the event stream, for the reason {@link SwingInputHandler} says it out loud.</b>
     * GLFW does not deliver a release when the window loses focus with a button down, and a flag
     * that only moves on events leaves the server believing a button is still held. The arcabuz's
     * reload is the thing that would hang: a gun at forty of fifty ticks, waiting for a release
     * that is never coming, until the player touched the mouse again.</p>
     */
    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        reconcileWithTheButton();
        // The arcabuz's report, drawn on the client's own tick rather than on the packet's
        // arrival: a particle wants a level, and arming on the packet and drawing on a tick
        // means the effect happens at a frame the client chose.
        ClientArcabuzShot.drawIfArmed();
    }

    /**
     * The reconciliation, separate from the subscription so {@code /cc} can call it and so the
     * decision can be reasoned about without a window.
     *
     * @return whether a packet was sent
     */
    public static boolean reconcileWithTheButton() {
        Minecraft mc = Minecraft.getInstance();

        // **La tecla de usar, no el boton derecho.** Ver UseInput: el binding es lo que mueve el
        // item y lo que el jugador aprieta; el raton es solo su valor por defecto. Y sigue
        // preguntando el dispositivo, porque un release perdido al perder foco dejaria la recarga
        // esperando para siempre. (μ_μ)
        boolean down = UseInput.isDown();
        if (!down) {
            // La tecla se solto (o la pantalla la consumio): el proximo press es una especial
            // nueva. (μ_μ)
            firedThisHold = false;
        }

        if (mc.getConnection() == null || mc.level == null || mc.player == null) {
            // Nothing to talk to. The mirror is cleared rather than kept, because the window it
            // described belongs to a session that has ended, and a stale true here would swallow
            // the first press of the next one.
            lastSentHeld = false;
            return false;
        }

        if (!InputLiveness.shouldSendHeldChange(lastSentHeld, down)) {
            return false;
        }
        lastSentHeld = down;
        CombatPackets.sendToServer(new SpecialHeldPayload(down));
        return true;
    }

    /**
     * Si el arma en mano tiene un boton derecho que <b>el perfil no declara</b>.
     *
     * <p>Hoy es uno solo: el orbe de la pala, que lo da el encantamiento. El perfil de la pala dice
     * {@code NONE} y dice la verdad -- una pala sin el encantamiento no tiene especial --, asi que la
     * pregunta "tiene especial" no alcanza para decidir si el boton se manda.</p>
     *
     * <p><b>Se pregunta el nivel del encantamiento y no el tipo de item</b>, porque el nivel ya
     * implica el tipo: {@code supported_items} del encantamiento es el tag del molde de la pala, asi
     * que un item que no puede llevarlo devuelve cero solo. Una segunda condicion sobre el tipo seria
     * una copia de esa regla en otro archivo, y dos copias de "esto puede" es como el cliente y el
     * servidor terminan contestando distinto.</p>
     */
    private static boolean orbGranted(LocalPlayer player) {
        if (player.level() == null) {
            return false;
        }
        return com.cortes.combat.enchant.CombatEnchantments.level(
                player.level().registryAccess(), player.getMainHandItem(),
                com.cortes.combat.enchant.CombatEnchantments.PALA_ANTIMATERIAL) > 0;
    }
}
