package com.cortes.combat.client;

import com.cortes.combat.net.ColimadorBeamPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Los haces del Colimador que el cliente tiene para dibujar, uno por jugador. (o_o)
 *
 * <p><b>Vencen solos a los 250 ms.</b> El servidor manda uno por tick mientras el haz sale; si
 * el paquete de apagado se pierde, el trazo se va igual en un cuarto de segundo. Un haz que
 * sobrevive al jugador que lo disparaba es un rayo fantasma. (^_^)</p>
 */
public final class ColimadorBeamClient {

    /** Lo que vive un haz sin noticias: cinco ticks. (o_o) */
    private static final long TTL_MS = 250L;

    /** Un trazo: origen, destino, medio ancho y la ultima vez que se supo de el. (o_o) */
    public record Beam(int owner, double fx, double fy, double fz,
                       double tx, double ty, double tz, float width, long lastSeen) {
    }

    private static final Map<Integer, Beam> BEAMS = new HashMap<>();

    private ColimadorBeamClient() {
    }

    /** Un paquete del servidor: un trazo nuevo, o el apagado si el ancho es cero. (o_o) */
    public static void accept(ColimadorBeamPayload payload) {
        if (payload.width() <= 0.0F) {
            BEAMS.remove(payload.owner());
            return;
        }
        BEAMS.put(payload.owner(), new Beam(payload.owner(),
                payload.fx(), payload.fy(), payload.fz(),
                payload.tx(), payload.ty(), payload.tz(),
                payload.width(), System.currentTimeMillis()));
    }

    /** Los haces vivos ahora mismo; los vencidos se descartan en el camino. (o_o) */
    public static List<Beam> active() {
        long now = System.currentTimeMillis();
        BEAMS.values().removeIf(beam -> now - beam.lastSeen() > TTL_MS);
        return new ArrayList<>(BEAMS.values());
    }

    public static void clear() {
        BEAMS.clear();
    }
}
