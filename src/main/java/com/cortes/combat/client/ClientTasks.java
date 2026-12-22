package com.cortes.combat.client;

import com.cortes.combat.anim.EntityAnimationClient;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Client-side per-tick work that is not input.
 *
 * <p>Kept separate from the input handler so that "something happened this tick" and "a button
 * changed state" do not end up in the same class.</p>
 */
public final class ClientTasks {

    private ClientTasks() {
    }

    /** Una vez por sesion: que banderas de depuracion quedaron puestas. (o_o) */
    private static boolean announced;

    /**
     * Anuncia las banderas del HUD al entrar al mundo, una sola vez. (o_o)
     *
     * <p><b>Existe porque una bandera apagada cuesta una ronda entera.</b> Un playtest reporto
     * "la postura no cambia el cono ni la mira" y los numeros estaban bien en los tres sitios: el
     * widget salia por {@code !hudVisible()} y nadie lo sabia, porque la bandera se prende y se
     * apaga con un comando que se ejecuta una vez y no deja rastro. Esta linea lo deja en el log
     * del arranque, que es donde se mira cuando algo no aparece.</p>
     */
    private static void announceFlagsOnce() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            // Fuera del mundo: la proxima entrada vuelve a anunciar.
            announced = false;
            return;
        }
        if (announced) {
            return;
        }
        announced = true;
        com.cortes.combat.CortesCombat.LOGGER.info(
                "[cc] banderas: hud={} cono={} trace={} (se cambian con /cc gui, /cc cone, /cc trace)",
                ClientDebugFlags.hudVisible(), ClientDebugFlags.coneVisible(),
                com.cortes.combat.CombatTrace.on());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        announceFlagsOnce();
        // Aviso unico si otro mod se queda con el viewmodel de primera persona. (o_o)
        ViewmodelOwner.tick(Minecraft.getInstance());
        // Ahead of the feedback tick, so a flash that arrived this tick is already counted as
        // one tick old and decays on schedule rather than sitting at full strength for an extra
        // frame.
        CombatAim.update();
        // **El preview de las armas a distancia**, con su propio reloj de dos ticks. Va aca y no
        // en un render event porque simula el path y lanza particulas: una vez cada dos ticks, no
        // una vez por frame. Ver `ProjectilePreview` para el contrato. (^_^)
        ProjectilePreview.tick(Minecraft.getInstance());
        // **Y el estado que apaga la mira.** Los tres hechos (arco tensandose, ballesta cargada,
        // arcabuz listo) se leen una vez por tick y el HUD lo pregunta por frame: leer tres slots
        // sesenta veces por segundo es trabajo que no cambia nada. (o_o)
        RangedAim.tick(Minecraft.getInstance());
        // **Y el rastro de las flechas.** Una marca por tick sobre el segmento recorrido, con el
        // color que dice de quien es y que lleva. Ver `ProjectileTrail`. (o_o)
        ProjectileTrail.tick(Minecraft.getInstance());
        // **Y el aviso del Warden.** El pecho que late durante la telegrafia: el servidor manda el
        // ataque y los ticks que le quedan cada cinco, el cliente lo temporiza aca. (o_o)
        WardenTellClient.tick(Minecraft.getInstance());
        // **Y la musica del Warden.** Dos pistas en loop con crossfade segun el estado de los
        // Wardens cercanos. Ver `WardenMusicClient`. (o_o)
        WardenMusicClient.tick(Minecraft.getInstance());
        // **Y su latido.** Tira los agros de Wardens que ya no existen: el mapa por id solo crece y
        // las ids se reusan entre mundos. Ver `WardenHeartbeatClient`. (o_o)
        WardenHeartbeatClient.tick(Minecraft.getInstance());
        // **El movimiento propio del jugador**, en los bordes: es lo que el Warden siente
        // cuando te le pegas a caminar. Ver `WardenMoveClient`. (o_o)
        WardenMoveClient.tick(Minecraft.getInstance());
        // **Y la digestion del jugador**: el reloj local del subrayado plateado baja un tick por
        // tick si el servidor deja de mandar. (o_o)
        ClientMealState.tick();
        // **Y el control mental.** El reloj del cliente se suelta solo si el servidor deja de
        // mandar: la duracion real la manda el paquete y el server. (o_o)
        WardenMindClient.tick(Minecraft.getInstance());
        // **Y la salida de la tierra de los infestados**, con su reloj de render. (o_o)
        ClientEmerging.tick(Minecraft.getInstance());
        // **Y la marca visible del Desfase Astral**: el enjambre astral del cuerpo marcado. (o_o)
        ClientDesfase.tick(Minecraft.getInstance());
        DesfaseAura.tick(Minecraft.getInstance());
        // **Y las animaciones por entidad de la libreria**, con el mismo reloj. (o_o)
        EntityAnimationClient.tick(Minecraft.getInstance());
        // **Every other player's clock, once per game tick.**
        //
        // Before the local body's pose, and for the same reason that one is last: the pose is read
        // from the clock's frame, so the frame has to have been advanced first. Each remote runs the
        // same `ViewModelMotion` from the state the server sent it, driven here rather than where
        // the packet arrived -- a packet is a moment, and the animation is every tick after it.
        //
        // **It is not the local player.** `ItemViewModel.MOTION` is that one, and stepping it from
        // two places would draw the local swing at double speed for the person doing it and at
        // normal speed for everybody watching.
        RemotePoseStates.tick();
        // **El sonido de una carga de boton derecho, siguiendo el estado y no el evento.** Arranca
        // con la carga y se CORTA cuando la carga se corta, que es la mitad del aviso: un sonido que
        // sigue despues de soltar dice lo contrario de lo que paso. Ver `SpecialChargeAudio`.
        SpecialChargeAudio.tick(net.minecraft.client.Minecraft.getInstance());
        // The sabre's second cut is heard eight ticks after the first, and 1.21.1 cannot schedule a
        // sound, so the delay is held here.
        DelayedSounds.tick();
        // The lunge has no tick here any more. It used to sit in this list setting the player's
        // velocity once per frame from a decaying curve, which meant the client owned the movement
        // tick by tick and the player had no steering against it. It is now one `push` at the press
        // and then the game's own physics, so there is nothing to advance.
        CrosshairFeedback.onTick(ClientCombatState.aiming());
        // **La mira tiene reloj propio y LARGO; las barras van por HudIdle con el suyo, corto.**
        // La mira se enciende al mirar, atacar, minar y recibir/dar un golpe de combate. Las
        // barras comparten los mismos criterios MENOS minar. El dano se clasifica en el server
        // (CombatDamage), asi que la caida y el ahogamiento no encienden nada. (^o^)
        CrosshairPresence.configure(com.cortes.combat.config.ClientConfig.crosshairLookTicks(),
                com.cortes.combat.config.ClientConfig.crosshairImpactTicks());
        boolean mining = SwingInputHandler.onBlock() && SwingInputHandler.buttonDownForDebug();
        // **`combatAiming` y no `aiming`.** Apuntar con una ballesta cargada reporta "aiming" para
        // siempre, y con eso el reloj de la mira no expiraba nunca: el preview de la ballesta se
        // dibujaba fuera de combate. Los golpes y mirar un blanco de mele siguen contando. (o_o)
        CrosshairPresence.onTick(CombatAim.combatAiming(), mining);
        // **El arma de la mano: se le pregunta al server como pelea.**
        // El tooltip pregunta cuando el mouse pasa por encima, pero el HUD (los corchetes de
        // cooldown, la barra de carga) lee los numeros del arma en la mano en cada frame, y en
        // un server con otra config de balance esos numeros serian los del cliente, no los
        // del server. La pregunta se hace una vez por item: la cache recuerda lo que ya se
        // pregunto y lo que esta en camino.
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null) {
            BalanceAsk.ask(mc.player.getMainHandItem());
            BalanceAsk.ask(mc.player.getOffhandItem());
        }
        // **El reloj de inactividad de las BARRAS, con la misma definicion en las dos patas.**
        // Cuenta lo mismo que la mira (mirar, atacar, golpear, recibir un golpe de combate)
        // MENOS minar, y con un timeout mucho mas corto. No cuenta caminar ni girar: si contara,
        // las barras nunca se irian. (o_O)
        HudIdle.onTick(ClientCombatState.aiming()
                || ClientCombatState.chargeRatio() > 0.0F
                || ClientCombatState.specialCharge() > 0.0F
                || HudActivity.combat());
        // Advances the local charge, which the meter and the viewmodel both read.
        //
        // SwingInputHandler.tick reconciles its own swing against the physical button, because it
        // is the one that has to read `holding` before anything else does. The guard's flag has no
        // such ordering constraint, so it is reconciled here instead of inside its own tick.
        GuardInputHandler.reconcileWithTheButton();
        // Before the viewmodel reads it: the lockout bump is edge triggered, so it has to be
        // counting down and not still holding the number the last packet gave it.
        ClientCombatState.tickParry();
        ClientCombatState.tickLunge();
        // **El golpe sonico, ANTES del tick del swing.** El boton izquierdo se rinde mientras la
        // habilidad carga, y esa puerta la lee el propio `SwingInputHandler` en su reintento: si
        // este reloj avanzara despues, el reintento veria el estado del tick anterior y el jugador
        // se pegaria un punetazo cada dos ticks con los dos botones apretados. (o_o)
        WardenSonicClient.tick(net.minecraft.client.Minecraft.getInstance());
        SwingInputHandler.tick();
        // **Y el de la offhand.** El duelo tiene su propia maquina y su propio reloj de carga:
        // el ataque de la segunda arma cuenta sus propios ticks, como los de la main.
        com.cortes.combat.client.OffhandSwing.tick();
        // **After the swing handler**, and that order is the whole thing: the body's poses read
        // the viewmodel's frame, so the frame has to have been advanced first. Putting this above
        // `SwingInputHandler.tick` would draw the arms one tick behind the weapon, which on a
        // three-second axe charge is a charge bar and an arm that disagree for three seconds.
        com.cortes.combat.thirdperson.BodyPoseDispatcher.tick(Minecraft.getInstance().player);
        // **El zumbido de una flecha que pasa al lado.** Escanea cada tres ticks y no cada tick, por
        // la leccion del reactor -- ver `ArrowWhizz`.
        ArrowWhizz.tick(Minecraft.getInstance());
        // Last, because it clears the verdict on the press: vanilla can run the attack path more
        // than once in a tick, and every one of those has to see the same verdict. Clearing it
        // anywhere earlier would let the second of them through to a free vanilla attack.
        SwingInputHandler.endTick();
        // **Las banderas de actividad viven un tick.** Se limpian al final, despues de que
        // HudIdle ya las leyó; si se limpiaran antes, un golpe que llega por la red nunca
        // alcanzaria a encender las barras. (o_O)
        HudActivity.endTick();
    }
}
