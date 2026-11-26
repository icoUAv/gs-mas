package parque;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ParqueTest {

    private static final double DELTA = 1e-9;

    private RelogioFalso relogio;
    private CancelaEspia cancela;
    private Parque parque;

    private final Veiculo a = new Veiculo("AA-11-AA");
    private final Veiculo b = new Veiculo("BB-22-BB");
    private final Veiculo c = new Veiculo("CC-33-CC");
    private final Veiculo d = new Veiculo("DD-44-DD");

    @BeforeEach
    void setUp() {
        System.clearProperty("parque.modoSimulacao"); // os testes usam tempo real (do relógio falso)
        relogio = new RelogioFalso();
        cancela = new CancelaEspia();
        Tarifario tarifario = new Tarifario(0.50, Duration.ofMinutes(15), Duration.ofMinutes(5), 20.00);
        parque = new Parque("Parque de Teste", 3, tarifario, relogio, cancela);
    }

    @Test
    @DisplayName("Uma entrada válida emite um ticket ativo, ocupa um lugar e aciona a cancela")
    void entradaValida() {
        Ticket ticket = parque.registarEntrada(a);

        assertTrue(ticket.estaAtivo());
        assertEquals(a, ticket.getVeiculo());
        assertEquals(2, parque.lugaresDisponiveis());
        assertEquals(1, cancela.getAcionamentos());
    }

    @Nested
    @DisplayName("BR-01 — Veículo único")
    class VeiculoUnico {

        @Test
        @DisplayName("Recusa a entrada de um veículo com ticket ativo")
        void recusaDuplicado() {
            parque.registarEntrada(a);

            IllegalStateException e = assertThrows(IllegalStateException.class, () -> parque.registarEntrada(a));
            assertTrue(e.getMessage().contains(a.getMatricula()));
            assertEquals(2, parque.lugaresDisponiveis(), "a tentativa recusada não pode ocupar lugar");
        }

        @Test
        @DisplayName("A recusa não emite ticket (não consome um ID)")
        void recusaNaoConsomeId() {
            Ticket primeiro = parque.registarEntrada(a);
            assertThrows(IllegalStateException.class, () -> parque.registarEntrada(a));

            Ticket seguinte = parque.registarEntrada(b);

            assertEquals(primeiro.getId() + 1, seguinte.getId());
        }

        @Test
        @DisplayName("A recusa não aciona a cancela")
        void recusaNaoAcionaCancela() {
            parque.registarEntrada(a);
            int antes = cancela.getAcionamentos();

            assertThrows(IllegalStateException.class, () -> parque.registarEntrada(a));

            assertEquals(antes, cancela.getAcionamentos());
        }

        @Test
        @DisplayName("Identifica o veículo pela matrícula, não pela instância")
        void mesmaMatriculaOutraInstancia() {
            parque.registarEntrada(a);

            assertThrows(IllegalStateException.class, () -> parque.registarEntrada(new Veiculo("AA-11-AA")));
        }

        @Test
        @DisplayName("Permite voltar a entrar depois de sair")
        void reentradaAposSaida() {
            parque.registarSaida(parque.registarEntrada(a));

            assertDoesNotThrow(() -> parque.registarEntrada(a));
        }


    }

    @Nested
    @DisplayName("BR-02 — Capacidade do parque")
    class Capacidade {

        @Test
        @DisplayName("Recusa a entrada com o parque cheio")
        void recusaComParqueCheio() {
            parque.registarEntrada(a);
            parque.registarEntrada(b);
            parque.registarEntrada(c);

            assertTrue(parque.estaCheio());
            IllegalStateException e = assertThrows(IllegalStateException.class, () -> parque.registarEntrada(d));
            assertTrue(e.getMessage().contains("cheio"));
            assertEquals(0, parque.lugaresDisponiveis(), "a recusa não altera os lugares");
        }

        @Test
        @DisplayName("A recusa não aciona a cancela")
        void recusaNaoAcionaCancela() {
            parque.registarEntrada(a);
            parque.registarEntrada(b);
            parque.registarEntrada(c);
            int antes = cancela.getAcionamentos();

            assertThrows(IllegalStateException.class, () -> parque.registarEntrada(d));

            assertEquals(antes, cancela.getAcionamentos());
        }

        @Test
        @DisplayName("Aceita a entrada depois de um lugar ser libertado")
        void aceitaAposSaida() {
            Ticket ta = parque.registarEntrada(a);
            parque.registarEntrada(b);
            parque.registarEntrada(c);

            parque.registarSaida(ta);

            assertDoesNotThrow(() -> parque.registarEntrada(d));
            assertEquals(0, parque.lugaresDisponiveis());
        }
    }

    @Nested
    @DisplayName("BR-03 — Saída só com ticket ativo deste parque")
    class Saida {

        @Test
        @DisplayName("Uma saída válida fecha o ticket e liberta o lugar")
        void saidaValida() {
            Ticket ticket = parque.registarEntrada(a);

            parque.registarSaida(ticket);

            assertFalse(ticket.estaAtivo());
            assertEquals(3, parque.lugaresDisponiveis());
        }

        @Test
        @DisplayName("Recusa um ticket já fechado")
        void recusaTicketFechado() {
            Ticket ticket = parque.registarEntrada(a);
            parque.registarSaida(ticket);

            IllegalStateException e = assertThrows(IllegalStateException.class, () -> parque.registarSaida(ticket));
            assertTrue(e.getMessage().contains("já foi fechado"));
        }

        @Test
        @DisplayName("Recusa um ticket emitido por outro parque e não o fecha")
        void recusaTicketDeOutroParque() {
            Parque outro = new Parque("Outro", 1, new Tarifario(0.5, Duration.ofMinutes(15), Duration.ZERO, 20), relogio);
            Ticket alheio = outro.registarEntrada(d);

            IllegalStateException e = assertThrows(IllegalStateException.class, () -> parque.registarSaida(alheio));
            assertTrue(e.getMessage().contains("não foi emitido"));
            assertTrue(alheio.estaAtivo(), "o ticket alheio deve continuar ativo no parque de origem");
            assertEquals(0, outro.lugaresDisponiveis());
        }
    }

    @Nested
    @DisplayName("BR-04/05 — Tarifa cobrada na saída")
    class TarifaNaSaida {

        @Test
        @DisplayName("Cobra as frações iniciadas segundo o relógio do parque")
        void tarifaSegundoRelogio() {
            Ticket ticket = parque.registarEntrada(a);
            relogio.avancar(Duration.ofMinutes(20));

            double tarifa = parque.registarSaida(ticket);

            assertEquals(1.00, tarifa, DELTA);
            assertEquals(1.00, ticket.getTarifa(), DELTA);
            assertEquals(20, ticket.getDuracao());
        }

        @Test
        @DisplayName("Não cobra estadias dentro da tolerância")
        void dentroDaTolerancia() {
            Ticket ticket = parque.registarEntrada(a);
            relogio.avancar(Duration.ofMinutes(5));

            assertEquals(0.00, parque.registarSaida(ticket), DELTA);
        }

        @Test
        @DisplayName("A tarifa e a duração de um ticket ativo não estão disponíveis")
        void ticketAtivoSemTarifa() {
            Ticket ticket = parque.registarEntrada(a);

            assertThrows(IllegalStateException.class, ticket::getTarifa);
            assertThrows(IllegalStateException.class, ticket::getDuracao);
        }
    }

    @Nested
    @DisplayName("BR-07 — Atribuição de lugar")
    class AtribuicaoDeLugar {

        @Test
        @DisplayName("Atribui os lugares por ordem crescente")
        void ordemCrescente() {
            parque.registarEntrada(a);
            parque.registarEntrada(b);

            assertEquals(Optional.of(1), parque.lugarDoVeiculo(a));
            assertEquals(Optional.of(2), parque.lugarDoVeiculo(b));
        }

        @Test
        @DisplayName("Atribui o lugar livre com o número mais baixo")
        void reutilizaLugarMaisBaixo() {
            Ticket ta = parque.registarEntrada(a); // lugar 1
            Ticket tb = parque.registarEntrada(b); // lugar 2
            parque.registarEntrada(c);             // lugar 3

            parque.registarSaida(tb);
            parque.registarSaida(ta);
            parque.registarEntrada(d);

            assertEquals(Optional.of(1), parque.lugarDoVeiculo(d));
        }
    }
}
