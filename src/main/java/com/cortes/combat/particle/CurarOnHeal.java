package com.cortes.combat.particle;

import com.cortes.combat.CortesCombat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

/**
 * Dispara los corazones verdes cuando un jugador se cura.
 *
 * <h2>Un evento y no cuatro call sites</h2>
 *
 * <p>El mod cura en cuatro lugares -- la regeneraciÃ³n de comida, Sanguijuela, DesvÃ­o VampÃ­rico y el
 * encantamiento de oro -- y hay una quinta vÃ­a que no es nuestra: <b>las pociones, la manzana
 * dorada y la regeneraciÃ³n de vanilla</b>, mÃ¡s lo que agregue cualquier mod. Poner el efecto en los
 * cuatro call sites habrÃ­a dejado las otras vÃ­as afuera, y el jugador habrÃ­a aprendido que curarse
 * con una pociÃ³n no se ve y curarse comiendo sÃ­.</p>
 *
 * <p><b>Y el seam ya estaba elegido por el proyecto</b>: {@code AntiHealingHandler} escucha este
 * mismo evento y su javadoc dice por quÃ© -- se dispara <em>dentro</em> de {@code LivingEntity#heal},
 * con el nÃºmero todavÃ­a en la mano. Es el Ãºnico lugar donde "cuÃ¡nto se curÃ³" existe como dato.</p>
 *
 * <h2>Por quÃ© no lleva throttle</h2>
 *
 * <p>Porque <b>no hace falta y un throttle tendrÃ­a estado</b>. Ninguna vÃ­a de curaciÃ³n de vanilla
 * corre por tick: la regeneraciÃ³n del efecto es cada cincuenta ticks dividido por el amplificador, y
 * la de este mod es un punto por segundo. Un contador por jugador serÃ­a un {@code static mutable}
 * -- que el proyecto veta por nombre -- o un attachment nuevo, para proteger un caso que no existe.
 *
 * <p><b>Y si algÃºn dÃ­a aparece una cura por tick, el techo de {@link CurarReadout#MAX_HEARTS} no
 * es la defensa</b>: lo que habrÃ­a que agregar es el throttle, y este javadoc es donde estÃ¡ escrito
 * que hoy no estÃ¡.</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID)
public final class CurarOnHeal {

    private CurarOnHeal() {
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        // **SÃ³lo jugadores, por decisiÃ³n de diseÃ±o.** Un mob que se regenera con la dificultad
        // pacÃ­fica curarÃ­a todo el tiempo, y una nube de corazones sobre cada zombi le quitarÃ­a al
        // efecto lo Ãºnico que tiene: que significa algo cuando aparece.
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel server)) {
            return;
        }
        // **La instrumentacion, porque este handler cubre TODAS las vias y eso es justo lo que hay
        // que poder ver.** El diseno dice que una pocion y la comida se tienen que ver igual -- es el
        // motivo entero de elegir el evento --, asi que si el playtest ve una y no la otra, la
        // pregunta no es "cual falta" sino "cual no esta llegando", y esta linea la contesta sola:
        // imprime el monto y la vida en el momento exacto en que el juego decide que hubo una cura.
        if (com.cortes.combat.CombatTrace.on()) CortesCombat.LOGGER.info("[curar] amount={} vida={}/{}", event.getAmount(),
                player.getHealth(), player.getMaxHealth());
        CurarParticles.puff(server, player, event.getAmount());
    }
}
