package com.cortes.combat.reach;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Can the player actually SEE the body the swing is aiming at?
 *
 * <h2>El bug que esta clase cierra</h2>
 *
 * <p>El cono se mide <b>desde el ojo</b> contra la caja del cuerpo, y una caja del otro lado de
 * una pared sigue estando dentro del cono. La pared no tiene nada que ver con el angulo, asi que
 * el chequeo del cono -- en el cliente y en el server, que es el que cobra -- la dejaba pasar:
 * se podia matar a un zombi a traves de un muro de piedra con tal de estar mirando en su
 * direccion. El pedido del General fue el correcto: <em>"que visualmente se le pueda golpear en
 * primera persona"</em>, o sea un chequeo de linea de vista desde la camara.</p>
 *
 * <h2>Lo que NO es una pared</h2>
 *
 * <p>El mismo pedido trajo la otra mitad: "cuidado con vallas, hierba, iron bars, trampillas".
 * Una valla no tapa un cuerpo; una reja tampoco; una trampilla es una tapa; la hierba y las
 * flores ni colision tienen. La lista vive en {@link #passesThrough(BlockState)} y es una lista
 * corta a proposito: se agrega un bloque el dia que un playtest muestre que un tajo suyo tiene
 * que pasar, no el dia que alguien se acuerde de el.</p>
 *
 * <h2>Por que el rayo salta bloques en vez de cortarse en el primero</h2>
 *
 * <p>Un solo {@code Level#clip} contesta "que hay primero", y con un bloque que deja pasar la
 * respuesta todavia no es la final. Asi que se recorta: se salta la forma ENTERA del bloque que
 * dejo pasar (por su cara de salida, no por un milimetro, o se vuelve a leer la misma valla ocho
 * veces) y se vuelve a tirar el rayo desde ahi. El recorrido -- y el tope que contesta "no" --
 * vive en {@link SightPath}, que es puro; aca queda solo el rayo de verdad.</p>
 */
public final class LineOfSight {

    /** Tolerancia de una direccion nula: {@code dir.x == 0} no tiene cara que cruzar. */
    private static final double NO_DIRECTION = 1.0E-9;

    private LineOfSight() {
    }

    /**
     * Si el que pega VE al que va a pegar, desde su ojo.
     *
     * <p><b>Dos muestras, y cualquiera de las dos alcanza.</b> El punto mas cercano de la caja es
     * "la parte del cuerpo que tengo delante" y el centro es "el cuerpo". Con una sola muestra,
     * un cuerpo que asoma la cabeza por encima de una valla se perderia y el jugador no tendria
     * forma de saber que su tajo lo rechazo el hombro.</p>
     *
     * <p>El rayo va contra {@code COLLIDER} y no contra la forma visual: lo que tapa un golpe es
     * lo que tapa un cuerpo, y de los liquidos no se dice nada ({@code Fluid.NONE}).</p>
     */
    public static boolean reaches(Level level, Entity viewer, LivingEntity target) {
        if (level == null || viewer == null || target == null) {
            return false;
        }
        Vec3 eye = viewer.getEyePosition();
        AABB box = target.getBoundingBox();
        return unblocked(level, viewer, eye, nearestPoint(eye, box))
                || unblocked(level, viewer, eye, box.getCenter());
    }

    /**
     * Los bloques que un tajo atraviesa.
     *
     * <p><b>Vallas y rejas</b> ({@link CrossCollisionBlock} cubre las dos: {@code FenceBlock} y
     * {@code IronBarsBlock}), <b>puertas de valla</b>, <b>trampillas</b> y <b>vegetacion</b>
     * ({@link BushBlock}: hierba, flores, helechos, brotes). Son las cosas a traves de las que se
     * ve y por encima de las que se pega.</p>
     *
     * <p><b>Las paredes de verdad quedan afuera</b>, y las paredes de piedra de 1,5 bloques
     * ({@code WallBlock}) tambien: un muro tapa un cuerpo, y un cuerpo detras de un muro no se
     * ve. Las hojas tampoco entran: tapan la vista, aunque dejen pasar la luz. (o_o)</p>
     */
    public static boolean passesThrough(BlockState state) {
        Block block = state.getBlock();
        return block instanceof CrossCollisionBlock
                || block instanceof FenceGateBlock
                || block instanceof TrapDoorBlock
                || block instanceof BushBlock;
    }

    /** El punto de una caja mas cercano a una posicion, eje por eje. */
    public static Vec3 nearestPoint(Vec3 from, AABB box) {
        return new Vec3(
                ConeMath.closestOnAxis(from.x, box.minX, box.maxX),
                ConeMath.closestOnAxis(from.y, box.minY, box.maxY),
                ConeMath.closestOnAxis(from.z, box.minZ, box.maxZ));
    }

    /** Un rayo de verdad, de {@code from} a {@code to}, saltando lo que deja pasar. */
    private static boolean unblocked(Level level, Entity viewer, Vec3 from, Vec3 to) {
        double length = from.distanceTo(to);
        if (length < SightPath.EPSILON) {
            return true;
        }
        Vec3 direction = to.subtract(from).scale(1.0 / length);
        return SightPath.clear(length, travelled -> {
            Vec3 start = from.add(direction.scale(travelled));
            BlockHitResult hit = level.clip(new ClipContext(start, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
            if (hit.getType() != HitResult.Type.BLOCK) {
                return null;
            }
            BlockState state = level.getBlockState(hit.getBlockPos());
            double stop = travelled + start.distanceTo(hit.getLocation());
            if (!passesThrough(state)) {
                return new SightPath.Hit(stop, false);
            }
            // **Se salta la forma ENTERA del bloque**, no un milimetro: arrancar justo despues
            // del impacto deja el rayo dentro de la valla y la proxima lectura vuelve a ser la
            // misma valla -- ocho vueltas para cruzar una reja de 0,125. (o_o)
            double exit = exitDistance(level, state, hit.getBlockPos(), start, direction);
            return new SightPath.Hit(Math.max(stop, travelled + exit) + SightPath.EPSILON, true);
        });
    }

    /** A que distancia, desde {@code from}, la forma del bloque deja atras el rayo. */
    private static double exitDistance(Level level, BlockState state, BlockPos pos,
                                       Vec3 from, Vec3 direction) {
        AABB box = state.getCollisionShape(level, pos).bounds().move(pos);
        double exit = Math.max(
                axisExit(from.x, direction.x, box.minX, box.maxX),
                Math.max(axisExit(from.y, direction.y, box.minY, box.maxY),
                        axisExit(from.z, direction.z, box.minZ, box.maxZ)));
        return Math.max(0.0, exit);
    }

    /** La salida del rayo por el eje de una caja: el mayor de los dos cruces del slab. */
    private static double axisExit(double from, double direction, double min, double max) {
        if (Math.abs(direction) < NO_DIRECTION) {
            return 0.0;
        }
        return Math.max((min - from) / direction, (max - from) / direction);
    }
}
