package parque;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TarifarioTest {

    private static final double DELTA = 1e-9;

    // Valores por omissão do BUSINESS_RULES.md: 0,50 € por fração de 15 min, 5 min de tolerância, 20 € por cada 24 horas.
    private final Tarifario tarifario = new Tarifario(0.50, Duration.ofMinutes(15), Duration.ofMinutes(5), 20.00);

    @ParameterizedTest(name = "{0} s -> {1} €", quoteTextArguments = false)
    @DisplayName("BR-04/05/06 — tarifa por duração da estadia")
    @CsvSource({
            // segundos,  tarifa esperada
            "0,           0.00",   // BR-05: sem tempo
            "300,         0.00",   // BR-05: exatamente no limite da tolerância (5 min)
            "301,         0.50",   // BR-05: 1 s acima da tolerância paga desde o início
            "900,         0.50",   // BR-04: 15 min = 1 fração completa
            "901,         1.00",   // BR-04: 15 min 1 s = 2 frações iniciadas
            "960,         1.00",   // BR-04: 16 min
            "7200,        4.00",   // 2 h = 8 frações
            "43200,      20.00",   // BR-06: 12 h = 24 € limitado a 20 €
            "86400,      20.00",   // BR-06: exatamente 24 h
            "93600,      24.00",   // BR-06: 26 h = 20 € + 2 h (4 €)
            "173400,     40.50",   // BR-06: 48 h 10 min = 2 × 20 € + 1 fração
    })
    void calculaTarifa(long segundos, double esperado) {
        assertEquals(esperado, tarifario.calcular(Duration.ofSeconds(segundos)), DELTA);
    }

    @ParameterizedTest(name = "{0} min -> {1} €", quoteTextArguments = false)
    @DisplayName("BR-04 — outra configuração: frações de 10 min a 1,20 €, sem tolerância")
    @CsvSource({
            "1,   1.20",
            "10,  1.20",
            "11,  2.40",
            "25,  3.60",
            "60,  7.20",
    })
    void outraConfiguracao(long minutos, double esperado) {
        Tarifario t = new Tarifario(1.20, Duration.ofMinutes(10), Duration.ZERO, 50.00);
        assertEquals(esperado, t.calcular(Duration.ofMinutes(minutos)), DELTA);
    }

    @ParameterizedTest(name = "{0} h -> {1} €", quoteTextArguments = false)
    @DisplayName("BR-06 — dias completos mais um resto que também atinge o teto")
    @CsvSource({
            "36,  40.00",   // 20 € + 12 h (24 €) limitado a 20 €
            "47,  40.00",   // 20 € + 23 h limitado a 20 €
            "50,  44.00",   // 2 × 20 € + 2 h (4 €)
    })
    void diasCompletosComRestoNoTeto(long horas, double esperado) {
        assertEquals(esperado, tarifario.calcular(Duration.ofHours(horas)), DELTA);
    }

    @ParameterizedTest(name = "{0} h -> {1} €", quoteTextArguments = false)
    @DisplayName("BR-06 — o teto não se aplica quando a tarifa diária fica abaixo dele")
    @CsvSource({
            "24,  9.60",    // 96 frações × 0,10 €
            "26, 10.40",    // 9,60 € + 8 frações
            "48, 19.20",
    })
    void tetoNaoAtingido(long horas, double esperado) {
        Tarifario barato = new Tarifario(0.10, Duration.ofMinutes(15), Duration.ofMinutes(5), 20.00);
        assertEquals(esperado, barato.calcular(Duration.ofHours(horas)), DELTA);
    }

    @Nested
    @DisplayName("Configuração por propriedades de sistema")
    class PropriedadesDeSistema {

        private final String[] propriedades = {
                Tarifario.PROP_PRECO_FRACAO, Tarifario.PROP_DURACAO_FRACAO_MINUTOS,
                Tarifario.PROP_TOLERANCIA_MINUTOS, Tarifario.PROP_TETO_DIARIO };

        @BeforeEach
        @AfterEach
        void limpar() {
            for (String p : propriedades) System.clearProperty(p);
        }

        @Test
        @DisplayName("BR-04/05/06 — valores por omissão: 0,50 €, 15 min, 5 min, 20 €")
        void valoresPorOmissao() {
            Tarifario t = Tarifario.fromSystemProperties();

            assertEquals(0.50, t.getPrecoFracao(), DELTA);
            assertEquals(Duration.ofMinutes(15), t.getDuracaoFracao());
            assertEquals(Duration.ofMinutes(5), t.getTolerancia());
            assertEquals(20.00, t.getTetoDiario(), DELTA);
        }

        @Test
        @DisplayName("As propriedades de sistema substituem os valores por omissão")
        void propriedadesDefinidas() {
            System.setProperty(Tarifario.PROP_PRECO_FRACAO, "1.20");
            System.setProperty(Tarifario.PROP_DURACAO_FRACAO_MINUTOS, "10");
            System.setProperty(Tarifario.PROP_TOLERANCIA_MINUTOS, "2");
            System.setProperty(Tarifario.PROP_TETO_DIARIO, "30.00");

            Tarifario t = Tarifario.fromSystemProperties();

            assertEquals(1.20, t.getPrecoFracao(), DELTA);
            assertEquals(Duration.ofMinutes(10), t.getDuracaoFracao());
            assertEquals(Duration.ofMinutes(2), t.getTolerancia());
            assertEquals(30.00, t.getTetoDiario(), DELTA);
        }
    }

    @Test
    @DisplayName("BR-05 — tolerância zero cobra a partir do primeiro segundo")
    void semTolerancia() {
        Tarifario semTolerancia = new Tarifario(0.50, Duration.ofMinutes(15), Duration.ZERO, 20.00);
        assertEquals(0.00, semTolerancia.calcular(Duration.ZERO), DELTA);
        assertEquals(0.50, semTolerancia.calcular(Duration.ofSeconds(1)), DELTA);
    }

    @Test
    @DisplayName("Duração negativa é rejeitada")
    void duracaoNegativa() {
        assertThrows(IllegalArgumentException.class, () -> tarifario.calcular(Duration.ofMinutes(-1)));
    }

    @Test
    @DisplayName("Configuração inválida é rejeitada")
    void configuracaoInvalida() {
        Duration q = Duration.ofMinutes(15);
        Duration t = Duration.ofMinutes(5);
        assertThrows(IllegalArgumentException.class, () -> new Tarifario(-0.01, q, t, 20));
        assertThrows(IllegalArgumentException.class, () -> new Tarifario(0.50, Duration.ZERO, t, 20));
        assertThrows(IllegalArgumentException.class, () -> new Tarifario(0.50, q, Duration.ofMinutes(-1), 20));
        assertThrows(IllegalArgumentException.class, () -> new Tarifario(0.50, q, t, -1));
    }
}
