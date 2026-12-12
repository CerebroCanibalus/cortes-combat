package com.cortes.combat.boss;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * La tabla de amenaza de un jefe: <b>una entrada por candidato</b>. (o_o)
 *
 * <p><b>Reemplaza al "mas cercano".</b> El jefe ya no pregunta quien esta al lado: pregunta quien
 * se gano la pelea. El ruido suma, el dano suma y deja marca, la tabla se ordena, decae y poda; el
 * target sale del tope. Es un mapa comun y no un campo estatico: vive en el NBT de la entidad (el
 * puente lo serializa) y se limpia con ella. (o_o)</p>
 *
 * <p><b>{@link #aggregate(double)} es para la fase, no para el target.</b> El escalon de jefe sigue
 * abriendo con el medidor de siempre: el maximo manda y el resto aporta una fraccion, asi ocho
 * jugadores no llenan la barra ocho veces mas rapido. (o_o)</p>
 */
public final class ThreatTable {

    /** Comparador estable: amenaza descendente, despues el ultimo visto, despues el UUID. (o_o) */
    private static final Comparator<ThreatEntry> ORDER =
            Comparator.comparingInt(ThreatEntry::threat).reversed()
                    .thenComparing(Comparator.comparingLong(ThreatEntry::lastSeen).reversed())
                    .thenComparing(ThreatEntry::id);

    private final Map<UUID, ThreatEntry> entries = new LinkedHashMap<>();

    /** La entrada de un candidato, o {@code null} si el escaneo todavia no lo vio. (o_o) */
    public ThreatEntry get(UUID id) {
        return entries.get(id);
    }

    /** Reemplaza una entrada entera (el puente la usa al reclasificar una mascota). (o_o) */
    public void put(ThreatEntry entry) {
        entries.put(entry.id(), entry);
    }

    /** Suma amenaza por ruido o reparto: <b>no marca golpe</b>. (o_o) */
    public void gain(UUID id, ThreatKind kind, UUID owner, int amount, long now) {
        ThreatEntry entry = entries.get(id);
        entries.put(id, entry == null
                ? new ThreatEntry(id, kind, owner, Math.max(0, amount), 0L, now, 0.0D, false)
                : entry.withGain(amount, now));
    }

    /** Suma amenaza por dano y deja la marca del ultimo golpe. (o_o) */
    public void damage(UUID id, ThreatKind kind, UUID owner, int amount, long now) {
        ThreatEntry entry = entries.get(id);
        entries.put(id, entry == null
                ? new ThreatEntry(id, kind, owner, Math.max(0, amount), now, now, 0.0D, false)
                : entry.withDamage(amount, now));
    }

    /** El escaneo encontro al candidato: distancia y linea de vista; la amenaza no se toca. (o_o) */
    public void observe(UUID id, ThreatKind kind, UUID owner, double distance, boolean visible,
                        long now) {
        ThreatEntry entry = entries.get(id);
        entries.put(id, entry == null
                ? new ThreatEntry(id, kind, owner, 0, 0L, now, Math.max(0.0D, distance), visible)
                : entry.withRange(distance, visible, now));
    }

    /** Un paso de sangrado: todas las entradas bajan con piso en cero. (o_o) */
    public void decay(int amount) {
        int step = Math.max(0, amount);
        if (step == 0) {
            return;
        }
        entries.replaceAll((id, entry) -> entry.withThreat(entry.threat() - step));
    }

    /**
     * Saca lo que ya no amenaza ni se ve: <b>menos del piso y sin aparecer hace {@code expiry}</b>.
     * (o_o)
     *
     * <p>No poda por amenaza sola: un candidato con mucha amenaza sigue aunque este lejos, porque
     * volver a la pelea tiene que costar. Poda al que se fue y no aporta. (o_o)</p>
     */
    public void prune(int minThreat, long expiryTicks, long now) {
        entries.values().removeIf(entry ->
                entry.threat() < minThreat && now - entry.lastSeen() > expiryTicks);
    }

    /** Las entradas ordenadas por amenaza; {@code limit} menor o igual a cero devuelve todas. (o_o) */
    public List<ThreatEntry> top(int limit) {
        List<ThreatEntry> sorted = entries.values().stream().sorted(ORDER).toList();
        if (limit <= 0 || limit >= sorted.size()) {
            return sorted;
        }
        return sorted.subList(0, limit);
    }

    /** La entrada que manda, o {@code null} si la tabla esta vacia. (o_o) */
    public ThreatEntry top() {
        return entries.isEmpty() ? null : top(1).get(0);
    }

    /**
     * El medidor de la fase: <b>el maximo manda y el resto aporta una fraccion</b>. (o_o)
     *
     * <p>Sin la fraccion, un grupo de ocho abriria la fase dos con la suma de todos y la pelea
     * empezaria antes de que el jugador lea el rugido. Sin el maximo, cuatro jugadores quietos
     * pesarian mas que el que esta peleando. (o_o)</p>
     */
    public double aggregate(double restShare) {
        return aggregateOf(top(0), restShare);
    }

    /**
     * El agregado de <b>jugadores y sus mascotas</b>: los mobs no abren la pelea. (o_o)
     *
     * <p>Un esqueleto que le pega al jefe suma amenaza como candidato a target, pero no puede
     * llenar el medidor de jugador ni disparar la fase 2. (o_o)</p>
     */
    public double playersAggregate(double restShare) {
        return aggregateOf(top(0).stream()
                .filter(entry -> entry.kind() != ThreatKind.MOB).toList(), restShare);
    }

    private static double aggregateOf(List<ThreatEntry> sorted, double restShare) {
        if (sorted.isEmpty()) {
            return 0.0D;
        }
        double max = sorted.get(0).threat();
        double rest = 0.0D;
        for (int i = 1; i < sorted.size(); i++) {
            rest += sorted.get(i).threat();
        }
        return max + Math.max(0.0D, restShare) * rest;
    }

    /** Saca una entrada (por ejemplo, al soltar el control mental de un jugador). (o_o) */
    public void remove(UUID id) {
        entries.remove(id);
    }

    /** Una copia de las entradas, para guardar o para los tests. (o_o) */
    public Collection<ThreatEntry> entries() {
        return List.copyOf(entries.values());
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        entries.clear();
    }
}
