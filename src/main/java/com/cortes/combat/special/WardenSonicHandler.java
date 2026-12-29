package com.cortes.combat.special;

import com.cortes.combat.attack.AttackCooldown;
import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.hands.Gloves;
import com.cortes.combat.net.WardenSonicStatePayload;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.state.ChargeState;
import com.cortes.combat.state.WardenSonic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El golpe sonico del par de guanteletes del Guardian: el servidor que lo carga, lo dispara y lo
 * cobra. (o_o)
 *
 * <h2>La habilidad, en una frase</h2>
 *
 * <p>Los dos botones a la vez cargan durante cinco segundos con el jugador frenado; al llenarse,
 * el pecho escupe un haz sonico durante cinco segundos que pega muy fuerte y seguido; y despues el
 * par queda treinta segundos enfriandose. El precio se paga en tiempo quieto, no en un recurso.</p>
 *
 * <h2>El haz pega a pulsos, y por que</h2>
 *
 * <p><b>Porque el juego da diez ticks de invulnerabilidad por golpe y el haz dura cien.</b> Un
 * dano por tick aplicaria uno de cada cuatro, y el jugador veria un ataque que "a veces" pega. Se
 * pega cada cinco ticks, que es lo que el diseno de las armas a distancia ya habia decidido para
 * el Colimador por la misma razon. Entre pulso y pulso no hay ningun truco: se limpia
 * {@code invulnerableTime} antes de cada golpe, igual que hace el doble corte del shotel.</p>
 *
 * <h2>El dano es del tipo del Warden</h2>
 *
 * <p>{@code minecraft:sonic_boom} y no un tipo propio, y es a proposito: ese tipo esta en
 * {@code bypasses_armor}, {@code bypasses_enchantments} y por lo tanto en {@code bypasses_shield}.
 * O sea que la armadura no lo ve, los encantamientos de proteccion no lo ven y la guardia del mod
 * tampoco lo puede parar -- exactamente el ataque que no se bloquea, que es lo que la habilidad
 * tiene que ser. (^_^)</p>
 */
public final class WardenSonicHandler {

    /**
     * Una linea por arranque y por rechazo, con el mismo espiritu que el {@code [arcabuz] held=}.
     *
     * <p>Un playtest que reporta "no pasa nada" no puede distinguir tres cosas: que los dos botones
     * no se apretaron juntos, que el par no era del Guardian, o que el paquete no llego. El borde
     * del arranque y un rechazo por segundo (no por paquete) nombran las tres. (o_o)</p>
     */
    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger("cortescombat");

    /**
     * Las lineas de diagnostico de esta clase, detras de {@code CombatTrace.on()} (/cc trace o
     * debug = true). Nacieron incondicionales para el playtest y en un servidor publico el borde
     * de cada press se vuelve consola que nadie pidio. (o_o)
     */
    private static void diag(String message, Object... args) {
        if (com.cortes.combat.CombatTrace.on()) {
            LOG.info(message, args);
        }
    }


    /** Radio del haz. Un cuerpo, no un cono: se apunta con la mirada. */
    private static final double BEAM_RADIUS = 1.15D;

    /**
     * Cada cuántos ticks se dibuja una tanda de chispas del haz.
     *
     * <p><b>Dos y no uno.</b> Cada tanda son varias chispas por muestra y cada chispa vive nueve
     * ticks: dibujar por tick llenaría el aire de cientos de partículas para decir lo mismo. A
     * medio segundo por segundo el chorro se lee continuo porque lo que se mueve es la chispa, no
     * la fuente. (o_o)</p>
     */
    private static final int BEAM_DRAW_TICKS = 2;

    /**
     * Ticks entre championes de temblor. Uno al abrir el haz y uno por segundo de los cinco.
     *
     * <p>Ver {@code ShakeKind.SONIC_BEAM}: es un estado, no un golpe, y por eso se repite. (o_o)</p>
     */
    private static final int SHAKE_TICKS = 20;

    /** Escalones de la cinta del haz, en bloques. */
    private static final double BEAM_RING_STEP = 1.25D;

    /**
     * El estruendo del haz, armado por id.
     *
     * <p><b>{@code createVariableRangeEvent} y no una constante del registro</b>: los sonidos de
     * un mod viven en su {@code sounds.json}, no en {@code BuiltInRegistries.SOUND_EVENT}, y
     * preguntarle al registro por el nombre devuelve null para siempre. Es la misma leccion que
     * {@code CombatSounds#event} ya tiene escrita. (o_o)</p>
     */
    private static final net.minecraft.sounds.SoundEvent BEAM_SOUND =
            com.cortes.combat.sound.CombatSounds.event("cortescombat:sonic_beam");

    /**
     * La grabacion del dueno, reusada en el FIN DEL HAZ a un pitch bajo.
     *
     * <p><b>La grabacion es el aviso de "habilidad lista", y ese aviso vive en el cliente</b>
     * ({@code WardenSonicClient}), porque el reloj del castigo es del dueno. Aca se usa la misma
     * grabacion por un pedido explicito: "para cuando acaba el rayo el sonido quedaria bien en un
     * pitch bajo". El cierre del haz es un golpe grave y apagado, no el aviso agudo de la recarga.
     * La carga, en cambio, es el {@code entity.warden.sonic_charge} de vanilla a pitch alto. (o_o)</p>
     */
    private static final net.minecraft.sounds.SoundEvent RELOAD_SOUND =
            com.cortes.combat.sound.CombatSounds.event("cortescombat:warden_guante_charge");

    /** El pitch de la carga del Warden: mas agudo que el de vanilla, para que se sienta propio. */
    private static final float CHARGE_PITCH = 1.25F;

    /** El cierre del haz: la misma grabacion, hundida, para que suene a "se apago". (o_o) */
    private static final float BEAM_END_PITCH = 0.72F;

    /** La chispa del haz, leida en el momento: el registro todavia no existia al cargar la clase. */
    private static net.minecraft.core.particles.SimpleParticleType particle() {
        return com.cortes.combat.registry.ModParticleTypes.SONIC_BEAM.get();
    }

    /** Ticks de la lentitud que se refresca mientras se carga. */
    private static final int SLOWNESS_TICKS = 10;

    /** Amplificador de la lentitud: II, que es la mitad de la velocidad. */
    private static final int SLOWNESS_AMPLIFIER = 1;

    private WardenSonicHandler() {
    }

    /**
     * El cliente dice si los dos botones estan abajo. El servidor reconcilia.
     *
     * <p><b>Idempotente a proposito.</b> El cliente repite el mensaje mientras los botones estan
     * apretados, y eso es lo que hace que el enfriamiento que termina con los botones ya abajo
     * arranque sola la carga siguiente. Un mensaje repetido no hace nada si la fase no da.</p>
     */
    public static void setBothHeld(ServerPlayer player, boolean bothHeld) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        WardenSonic state = CombatState.wardenSonic(player);
        if (!bothHeld) {
            if (!state.charging()) {
                return;
            }
            diag("[sonico] carga cortada");
            CombatState.setWardenSonic(player, WardenSonic.IDLE);
            sync(player, WardenSonic.IDLE);
            return;
        }
        if (!state.ready() || !Gloves.isWardenPair(player)) {
            // Se repite cada veinte ticks: el cliente manda la intencion cada cuatro mientras los
            // dos botones estan abajo, y cuatro lineas por segundo no las lee nadie. (o_o)
            if (player.tickCount % 20 == 0) {
                diag("[sonico] rechazo: fase={} listo={} par={} main={} off={}",
                        state.phase(), state.ready(), Gloves.isWardenPair(player),
                        idOf(player.getMainHandItem()), idOf(player.getOffhandItem()));
            }
            return;
        }
        diag("[sonico] carga abierta");
        // **Una sola carga viva a la vez.** La misma exclusividad que la especial del boton
        // derecho: la carga del golpe y la de la especial se apagan cuando arranca esta, o el
        // jugador queda con tres relojes encendidos y una sola barra.
        AttackCooldown.cancelHitCharges(player);
        CombatState.setSpecialCharge(player, ChargeState.EMPTY);
        WardenSonic started = state.started();
        CombatState.setWardenSonic(player, started);
        sync(player, started);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.WARDEN_SONIC_CHARGE,
                SoundSource.PLAYERS, 1.0F, CHARGE_PITCH);
    }

    /**
     * Un tick del reloj, con sus efectos. Server side only.
     *
     * <p>El orden de abajo importa y es el mismo que el del resto del ticker: se corta lo que ya no
     * existe (el par se fue de las manos), se avanza, se anuncia y recien despues se cobra el pulso
     * de este tick. Un estado que se avanzo y no se anuncio es una pose que se queda atras.</p>
     */
    public static void tick(ServerPlayer player) {
        WardenSonic state = CombatState.wardenSonic(player);
        if (state.isIdle()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        // El par se fue de una mano: la CARGA se corta. El haz no: ya salio del pecho y el
        // jugador pago los cinco segundos. (o_o)
        if (state.charging() && !Gloves.isWardenPair(player)) {
            CombatState.setWardenSonic(player, WardenSonic.IDLE);
            sync(player, WardenSonic.IDLE);
            return;
        }
        WardenSonic next = state.tick();
        CombatState.setWardenSonic(player, next);
        // **Se anuncia el cambio de fase y un latido por segundo, no cada tick.** El cliente que
        // ya adopto la fase la tickea solo (el reloj es el mismo numero), asi que mandar el
        // contador veinte veces por segundo durante treinta de castigo serian doce mil paquetes
        // para decir lo mismo. El latido es para el que EMPIEZA a mirar a mitad del ataque.
        boolean phaseChanged = next.phase() != state.phase();
        if (next.firing() && !state.firing()) {
            // El unico momento del haz que vale una linea: el arranque. (o_o)
            diag("[sonico] haz");
        }
        if (next.cooling() && state.firing()) {
            // El haz se apago: arranca el castigo, y la misma grabacion del aviso suena hundida. (o_o)
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    RELOAD_SOUND, SoundSource.PLAYERS, 1.0F, BEAM_END_PITCH);
        }
        if (phaseChanged || next.ticks() % 20 == 0) {
            sync(player, next);
        }
        if (next.charging()) {
            applySlowness(player);
            if (ServerConfig.particles() && player.tickCount % 4 == 0) {
                Vec3 chest = chest(player);
                level.sendParticles(ParticleTypes.SCULK_SOUL,
                        chest.x, chest.y, chest.z, 2, 0.25D, 0.25D, 0.25D, 0.0D);
            }
        }
        if (!next.firing()) {
            return;
        }
        if (!state.firing()) {
            // El primer tick del haz: el estruendo. **Nuestro archivo y no el del Warden**: el
            // pedido fue un sonido propio, con almas gritando de fondo, no el boom de vanilla.
            // (o_o)
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    BEAM_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        Beam beam = beam(player, level);
        if (next.pulsesThisTick()) {
            pulse(player, level, beam);
        }
        // **El temblor va con el reloj del haz, no con el pulso de dano.** Uno al abrirlo y uno
        // por segundo: lo siente el que lo hace y los que estan a su alrededor, que es el pedido.
        // (o_o)
        if (next.ticks() % SHAKE_TICKS == 0) {
            com.cortes.combat.fx.Shake.around(level,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    com.cortes.combat.fx.ShakeKind.SONIC_BEAM);
        }
        if (ServerConfig.particles() && next.ticks() % BEAM_DRAW_TICKS == 0) {
            drawBeam(level, beam);
        }
    }

    /** El id del item en el registro, para la linea de rechazo. (o_o) */
    private static String idOf(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "vacio";
        }
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Si este jugador tiene la habilidad andando, para las puertas del combate. */
    public static boolean isActive(Entity entity) {
        return entity != null && !CombatState.wardenSonic(entity).isIdle();
    }

    /** Una sesion nueva no hereda una habilidad a medio cargar. Misma regla que la guardia. */
    public static void clear(ServerPlayer player) {
        CombatState.setWardenSonic(player, WardenSonic.IDLE);
    }

    // --- el haz ------------------------------------------------------------------------------

    /** De donde sale el haz: el pecho, no los ojos. */
    private static Vec3 chest(ServerPlayer player) {
        return player.getEyePosition().subtract(0.0D, 0.35D, 0.0D)
                .add(player.getLookAngle().scale(0.35D));
    }

    /**
     * El trazo del haz de este tick: del pecho a la mirada, cortado en el primer bloque.
     *
     * <p><b>Los bloques cortan y eso es la contra del arma.</b> El haz no atraviesa una pared, asi
     * que la respuesta a "me va a borrar" es cobertura, no distancia. Mismo contrato que el
     * Colimador del diseno de armas a distancia.</p>
     */
    private static Beam beam(ServerPlayer player, ServerLevel level) {
        Vec3 from = chest(player);
        Vec3 to = from.add(player.getLookAngle().scale(ServerConfig.wardenSonicRange()));
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            to = hit.getLocation();
        }
        return new Beam(from, to);
    }

    /** Un pulso de dano sobre todo lo que el haz toca. */
    private static void pulse(ServerPlayer player, ServerLevel level, Beam beam) {
        float damage = ServerConfig.wardenSonicDamage();
        if (damage <= 0.0F) {
            return;
        }
        net.minecraft.world.damagesource.DamageSource source =
                com.cortes.combat.registry.ModDamageTypes.sonicBoom(player);
        AABB search = new AABB(beam.from(), beam.to()).inflate(BEAM_RADIUS + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search)) {
            if (target == player || !target.isAlive() || target.isSpectator()) {
                continue;
            }
            if (target.getBoundingBox().inflate(BEAM_RADIUS)
                    .clip(beam.from(), beam.to()).isEmpty()) {
                continue;
            }
            // **La inmunidad del golpe anterior se limpia.** El haz pega cada cinco ticks y la
            // ventana del juego son diez: sin esto, uno de cada tres pulsos no existiria.
            target.invulnerableTime = 0;
            target.hurt(source, damage);
            if (ServerConfig.particles()) {
                level.sendParticles(particle(),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D,
                        target.getZ(), 6, 0.3D, 0.3D, 0.3D, 0.06D);
            }
        }
    }

    /** La cinta de particulas del haz, para que se vea de donde a donde va. */
    private static void drawBeam(ServerLevel level, Beam beam) {
        Vec3 delta = beam.to().subtract(beam.from());
        double length = delta.length();
        if (length < 0.2D) {
            return;
        }
        Vec3 step = delta.scale(1.0D / length);
        for (double travelled = 0.5D; travelled < length; travelled += BEAM_RING_STEP) {
            Vec3 at = beam.from().add(step.scale(travelled));
            // **UNA por tramo, y el ancho lo pone el cuadro.** El pedido fue exactamente eso: con
            // cuatro por escalon el haz se leia como una nube y tapaba lo que estaba adelante.
            // Una onda de 1,15 bloques cada 1,25 bloques no deja hueco, asi que el tubo se ve
            // igual de ancho con un cuarto de las particulas. (o_o)
            level.sendParticles(particle(), at.x, at.y, at.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
        }
    }

    /**
     * La lentitud de la carga.
     *
     * <p><b>Se refresca cada tick y se apaga sola.</b> Con diez ticks de duracion, el efecto se
     * va un cuarto de segundo despues de soltar: no hace falta limpiarlo a mano y no hay forma de
     * que quede pegado si el paquete de "solté" se pierde.</p>
     */
    private static void applySlowness(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                SLOWNESS_TICKS, SLOWNESS_AMPLIFIER, true, false, false));
    }

    /** El estado viaja a los que miran; al dueno solo cuando no es la carga que el predice. */
    private static void sync(ServerPlayer player, WardenSonic state) {
        WardenSonicStatePayload payload = new WardenSonicStatePayload(
                player.getId(), state.phase().ordinal(), state.ticks());
        CombatPackets.sendToPlayersTrackingEntity(player, payload);
        if (!state.charging()) {
            CombatPackets.sendToPlayer(player, payload);
        }
    }

    /** El trazo de este tick. */
    private record Beam(Vec3 from, Vec3 to) {
    }
}
