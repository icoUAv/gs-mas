package parque;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.Duration;

public class Ticket {
    /** Em modo de simulação, 500 ms reais correspondem a 1 minuto de estadia. */
    private static final long FATOR_SIMULACAO = Duration.ofMinutes(1).toMillis() / 500;

    private static int contadorId = 1;

    private final boolean usarModoSimulacao;
    private final Tarifario tarifario;
    private final Clock relogio;

    private int id;
    private Veiculo veiculo;
    private LocalDateTime horaEntrada;
    private LocalDateTime horaSaida;
    private Duration duracao;
    private double tarifa;

    Ticket(Veiculo veiculo, Tarifario tarifario, Clock relogio) {
        this.id = contadorId++;
        this.veiculo = veiculo;
        this.tarifario = tarifario;
        this.relogio = relogio;
        this.horaEntrada = LocalDateTime.now(relogio);
        this.usarModoSimulacao = Boolean.parseBoolean(System.getProperty("parque.modoSimulacao", "false"));
    }

    void registarSaida() {
        this.horaSaida = LocalDateTime.now(relogio);
        Duration real = Duration.between(horaEntrada, horaSaida);
        this.duracao = usarModoSimulacao ? real.multipliedBy(FATOR_SIMULACAO) : real;
        this.tarifa = tarifario.calcular(duracao);
    }

    /** Duração da estadia, em minutos completos. */
    public long getDuracao() {
        verificarFechado("obter a duração");
        return duracao.toMinutes();
    }

    public double getTarifa() {
        verificarFechado("calcular a tarifa");
        return tarifa;
    }

    private void verificarFechado(String operacao) {
        if (horaSaida == null) {
            throw new IllegalStateException("Não é possível " + operacao + ": o ticket #" + id + " ainda está ativo.");
        }
    }

    public int getId() { return id; }
    public Veiculo getVeiculo() { return veiculo; }
    public LocalDateTime getHoraEntrada() { return horaEntrada; }
    public boolean estaAtivo() { return horaSaida == null; }
}
