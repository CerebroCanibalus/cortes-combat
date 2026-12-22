package com.cortes.combat.boss;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * La tabla de amenaza: <b>quien se gano la pelea</b>. (o_o)
 */
class ThreatTableTest {

private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

private static final UUID PET = UUID.fromString("00000000-0000-0000-0000-000000000002");

private static final UUID MOB = UUID.fromString("00000000-0000-0000-0000-000000000003");

@ParameterizedTest(name = "base {0} + {1} - {2} = {3}")
    @CsvSource({"0, 10, 0, 10", "10, 5, 0, 15", "10, 0, 4, 6", "10, 0, 40, 0"})
    @DisplayName("**la amenaza sube por ruido y sangra con piso en cero**")
    void threatRisesAndFloorsAtZero(int base, int gain, int decay, int expected) {
        ThreatTable table = new ThreatTable();
        table.gain(PLAYER, ThreatKind.PLAYER, null, base, 0L);
        table.gain(PLAYER, ThreatKind.PLAYER, null, gain, 0L);
        table.decay(decay);
        assertEquals(expected, table.get(PLAYER).threat(), "amenaza");
    }

@Test
    @DisplayName("**la tabla ordena por amenaza y el agregado hace que el resto pese menos**")
    void topAndAggregate() {
        ThreatTable table = new ThreatTable();
        table.gain(PLAYER, ThreatKind.PLAYER, null, 40, 10L);
        table.gain(PET, ThreatKind.PET, PLAYER, 30, 20L);
        table.gain(MOB, ThreatKind.MOB, null, 10, 30L);

        List<ThreatEntry> top = table.top(2);
        assertEquals(2, top.size(), "el tope recorta");
        assertEquals(PLAYER, top.get(0).id(), "el que mas amenaza va primero");
        assertEquals(PET, top.get(1).id(), "el segundo va despues");
        assertEquals(40 + 0.25 * (30 + 10), table.aggregate(0.25), 0.001D,
                "el maximo manda y el resto aporta una fraccion");
        assertEquals(40 + 0.25 * 30, table.playersAggregate(0.25), 0.001D,
                "el agregado de jugadores no cuenta a los mobs");
    }
}
