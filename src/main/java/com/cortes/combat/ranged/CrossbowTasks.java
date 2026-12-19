package com.cortes.combat.ranged;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>El reloj de las tareas diferidas de la ballesta.</b>
 *
 * <p><b>{@code server.tell(new TickTask(tick, r))} NO programa para ese tick.</b> En vanilla el
 * {@code TickTask} solo guarda el tick para el limite de "3 ticks tarde": si el servidor tiene
 * tiempo libre, {@code MinecraftServer.shouldRun} lo corre <em>ya mismo</em> (verificado en el
 * fuente de 21.1.250). Por eso la rafaga salia toda de golpe y el totem se consumia en un tick.
 * Este es el reloj de verdad: una lista de tareas y una llamada por tick desde
 * {@code ServerTickEvent}. (o_o)</p>
 */
public final class CrossbowTasks {

    private record Task(MinecraftServer server, int due, Runnable action) {
    }

    private static final List<Task> TASKS = new ArrayList<>();

    private CrossbowTasks() {
    }

    /** Agenda una accion para dentro de {@code delayTicks} ticks del servidor. (o_o) */
    public static void after(ServerLevel level, int delayTicks, Runnable action) {
        MinecraftServer server = level.getServer();
        TASKS.add(new Task(server, server.getTickCount() + Math.max(1, delayTicks), action));
    }

    /** Corre las tareas vencidas de este servidor y olvida las de un servidor que murio. (o_o) */
    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        List<Runnable> due = null;
        for (int i = TASKS.size() - 1; i >= 0; i--) {
            Task task = TASKS.get(i);
            if (task.server() != server) {
                if (task.server().isStopped()) {
                    TASKS.remove(i);
                }
                continue;
            }
            if (task.due() <= now) {
                TASKS.remove(i);
                if (due == null) {
                    due = new ArrayList<>();
                }
                due.add(task.action());
            }
        }
        if (due != null) {
            for (Runnable action : due) {
                action.run();
            }
        }
    }
}
