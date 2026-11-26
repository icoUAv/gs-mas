package parque;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Parque {

    private String nomeDoParque;
    private List<LugarEstacionamento> lugares;
    private List<Ticket> ticketsAtivos;
    private Cancela cancela;
    private Tarifario tarifario;
    private Clock relogio;

    public Parque(String nome, int capacidade) {
        this(nome, capacidade, Tarifario.fromSystemProperties());
    }

    public Parque(String nome, int capacidade, Tarifario tarifario) {
        this(nome, capacidade, tarifario, Clock.systemDefaultZone());
    }

    /** Permite injetar o relógio usado para as horas de entrada e saída (útil em testes). */
    public Parque(String nome, int capacidade, Tarifario tarifario, Clock relogio) {
        this(nome, capacidade, tarifario, relogio, new Cancela());
    }

    /** Permite injetar a cancela (útil em testes, para verificar quando é acionada). */
    Parque(String nome, int capacidade, Tarifario tarifario, Clock relogio, Cancela cancela) {
        this.nomeDoParque = nome;
        this.lugares = new ArrayList<>();
        this.ticketsAtivos = new ArrayList<>();
        this.cancela = cancela;
        this.tarifario = tarifario;
        this.relogio = relogio;
        for (int i = 1; i <= capacidade; i++) {
            lugares.add(new LugarEstacionamento(i));
        }
    }

    public Ticket registarEntrada(Veiculo veiculo) throws IllegalStateException {
        // BR-01 — veículo único
        if (temTicketAtivo(veiculo)) {
            throw new IllegalStateException("Não é possível registar a entrada: o veículo "
                    + veiculo.getMatricula() + " já se encontra no parque.");
        }
        // BR-02 — capacidade
        if (estaCheio()) {
            throw new IllegalStateException("Não é possível registar a entrada: o parque está cheio.");
        }
        Ticket ticket = new Ticket(veiculo, tarifario, relogio);
        ticketsAtivos.add(ticket);
        LugarEstacionamento lugar = procurarLugarLivre()
                .orElseThrow(() -> new IllegalStateException("Não foi possível encontrar um lugar livre."));
        lugar.ocupar(veiculo);
        cancela.abrir();
        return ticket;
    }

    public double registarSaida(Ticket ticket) throws IllegalStateException {
        // BR-03 — só tickets ativos emitidos por este parque
        if (!ticket.estaAtivo()) {
            throw new IllegalStateException("Não é possível registar a saída: o ticket #" + ticket.getId() + " já foi fechado.");
        }
        if (!ticketsAtivos.contains(ticket)) {
            throw new IllegalStateException("Não é possível registar a saída: o ticket #" + ticket.getId()
                    + " não foi emitido pelo parque \"" + nomeDoParque + "\".");
        }
        ticket.registarSaida();
        ticketsAtivos.remove(ticket);
        libertarLugar(ticket.getVeiculo());
        cancela.abrir();
        return ticket.getTarifa();
    }

    private boolean temTicketAtivo(Veiculo veiculo) {
        for (Ticket ticket : ticketsAtivos) {
            if (ticket.getVeiculo().equals(veiculo)) return true;
        }
        return false;
    }

    private Optional<LugarEstacionamento> procurarLugarLivre()  {
        for (LugarEstacionamento lugar : lugares) {
            if (!lugar.isOcupado()) return Optional.of(lugar);
        }
        return Optional.empty();
    }


    private void libertarLugar(Veiculo veiculo) {
        for (LugarEstacionamento lugar : lugares) {
            if (lugar.isOcupado() &&
                lugar.getVeiculoAtual().equals(veiculo)) {
                lugar.libertar();
                return;
            }
        }
    }

    public boolean estaCheio() {
        return lugaresDisponiveis() == 0;
    }

    public int lugaresDisponiveis() {
        int contador = 0;
        for (LugarEstacionamento lugar : lugares) {
            if (!lugar.isOcupado()) contador++;
        }
        return contador;
    }

    /** Número do lugar ocupado pelo veículo, se estiver no parque. */
    Optional<Integer> lugarDoVeiculo(Veiculo veiculo) {
        for (LugarEstacionamento lugar : lugares) {
            if (lugar.isOcupado() && lugar.getVeiculoAtual().equals(veiculo)) return Optional.of(lugar.getNumero());
        }
        return Optional.empty();
    }

    public String getNomeDoParque() { return nomeDoParque; }
}
