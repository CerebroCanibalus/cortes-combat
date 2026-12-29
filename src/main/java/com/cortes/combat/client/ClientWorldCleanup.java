package com.cortes.combat.client;

import com.cortes.combat.anim.EntityAnimationClient;

import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Lo que se tira cuando el mundo se cierra: <b>el estado de pantalla que no tiene dueno</b>.
 *
 * <h2>Por que existe, y es un bug de verdad encontrado en la auditoria</h2>
 *
 * <p>{@code CameraShake.clear()}, {@code ReactorShake.clear()} y {@code RemotePoseStates.clear()}
 * existian desde sus rondas y <b>no las llamaba nadie</b>: tres metodos de limpieza huerfanos. El
 * propio javadoc de {@code CameraShake} ya avisaba -- "que vale un {@code clear()} que nadie
 * llama" -- y era literal.</p>
 *
 * <p>Las tres consecuencias son la misma forma:</p>
 *
 * <ol>
 *   <li><b>Los impulsos de temblor no vencen entre mundos.</b> Vencen comparando contra
 *       {@code level.getGameTime()}, y un mundo nuevo la hace volver a cero: un impulso de
 *       {@code diesTick = 500} del mundo anterior queda vivo hasta el tick 500 del nuevo, o sea
 *       hasta siete horas despues si el mundo nuevo tiene la hora alta. La camara del jugador
 *       temblaria al entrar a un mundo sin que nada haya explotado.</li>
 *   <li><b>Los relojes de poses remotas quedan huerfanos.</b> Se borran con el "dejo de
 *       trackear" del server, que no llega si te vas del mundo. Las ids de entidad se reusan, asi
 *       que un mob del mundo nuevo puede heredar el reloj de uno del viejo.</li>
 *   <li><b>El HUD se queda con el estado viejo</b>: el contador de inactividad, el flash de la
 *       crosshair y el objetivo cacheado del apuntado sobreviven al cambio de mundo.</li>
 * </ol>
 *
 * <p><b>Y el evento es compartido, no gemelo</b>: el rename de la pata 1.20.1 convierte
 * {@code net.neoforged.neoforge.event.level.LevelEvent} en
 * {@code net.minecraftforge.event.level.LevelEvent}, que existe con el mismo nombre y el mismo
 * {@code getLevel()}. Una sola clase para las dos patas. (⌒‿⌒)</p>
 */
public final class ClientWorldCleanup {

    private ClientWorldCleanup() {
    }

    /**
     * Un mundo se descarga: se tira todo lo que pertenecia a ese mundo.
     *
     * <p>El filtro es por lado a proposito. {@code LevelEvent} corre en las dos puntas, y el
     * cliente que limpia su estado no puede depender de que el server haya limpiado el suyo.</p>
     */
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() == null || !event.getLevel().isClientSide()) {
            return;
        }
        CameraShake.clear();
        ReactorShake.clear();
        RemotePoseStates.clear();
        HudIdle.reset();
        CrosshairFeedback.reset();
        CombatAim.reset();
        // **Y el swing de la offhand.** Un swing abierto en el mundo anterior no es un swing de
        // este: sin esto, entrar a un mundo con el boton apretado en el otro dejaria una carga
        // de la offhand contando desde el mundo viejo.
        com.cortes.combat.client.OffhandSwing.reset();
        // **Y el preview a distancia.** Las flechas del mundo anterior no son las de este, y el
        // reloj de refresco y el mapa de posiciones arrastrarian un fantasma de otro mundo. (o_o)
        ProjectilePreview.reset();
        // **Y el estado que apaga la mira.** Un cambio de mundo con la ballesta cargada en la mano
        // no puede dejar la mira escondida en el mundo nuevo. (o_o)
        RangedAim.reset();
        // **Las dos ballestas no llevan estado que limpiar.** La tabla del boton derecho es
        // pura: se resuelve en cada apretada con las dos manos del momento. (o_o)
        // **Y el rastro.** Las posiciones del mundo anterior no son las de este. (o_o)
        ProjectileTrail.reset();
        // **Y la config que el server nos mando.** Sin esto la puerta sigue respondiendo con los
        // numeros del ultimo server en el que estuvimos, y el inventario creativo -- que no
        // tiene server -- mostraria el dano de una partida que ya termino.
        SyncedSettings.clear();
        // **Y el balance que el server nos dijo de cada item.** Los numeros del mundo anterior
        // no son los de este: el server de ahora puede tener otra config de balance, y un
        // tooltip con el alcance del otro server es un tooltip que miente.
        com.cortes.combat.net.SyncedBalance.clear();
        // **Y los infestados que este cliente conocia.** Las ids de entidad se reusan entre
        // mundos: sin esto, un mob del mundo nuevo podria heredar el tinte de sculk de uno del
        // viejo sin que ningun Warden lo haya tocado. (o_o)
        ClientInfested.clear();
        // **Y el espejo del Desfase Astral**: las ids del mundo viejo no son las de este. (o_o)
        ClientDesfase.clear();
        // **Y el control mental.** Un paseo del mundo anterior no es de este: el reloj y el id del
        // Warden quedarian apuntando a una entidad que ya no existe. (o_o)
        WardenMindClient.clear();
        // **Y las salidas de la tierra**: los ids del mundo viejo no son los de este. (o_o)
        ClientEmerging.clear();
        // **Y las animaciones por entidad**: los ids del mundo viejo no son los de este. (o_o)
        EntityAnimationClient.clear();
        // **Y el aggro del latido.** Un medidor del mundo anterior no es de este, y las ids se
        // reusan: el Warden nuevo heredaria el corazon acelerado del viejo. (o_o)
        WardenHeartbeatClient.clear();
        // **Y las fotos del debug del Warden.** Las ids del mundo viejo no son las de este y un
        // dibujo de ruta del otro mundo quedaria colgado hasta que venza. (o_o)
        WardenDebugClient.clear();
        // **Y la digestion del jugador**: el subrayado plateado del mundo anterior no es de este. (o_o)
        ClientMealState.clear();
        // **Y el amor/clase del Dia de los Inocentes**: el estado del mundo viejo no es de este. (o_o)
        com.cortes.combat.client.ClientFurFunState.clear();
    }
}
