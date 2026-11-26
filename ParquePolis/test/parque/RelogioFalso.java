package parque;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Relógio controlado pelos testes: o tempo só avança quando se chama {@link #avancar(Duration)}. */
class RelogioFalso extends Clock {

    private Instant agora;
    private final ZoneId zona;

    RelogioFalso() {
        this(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
    }

    private RelogioFalso(Instant inicio, ZoneId zona) {
        this.agora = inicio;
        this.zona = zona;
    }

    void avancar(Duration tempo) {
        agora = agora.plus(tempo);
    }

    @Override public ZoneId getZone() { return zona; }
    @Override public Clock withZone(ZoneId zone) { return new RelogioFalso(agora, zone); }
    @Override public Instant instant() { return agora; }
}
