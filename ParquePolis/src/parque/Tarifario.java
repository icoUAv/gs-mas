package parque;

import java.time.Duration;

/**
 * Regras de tarifação do parque (ver BUSINESS_RULES.md).
 * <ul>
 *   <li>BR-04 — cada fração de tempo iniciada é cobrada por inteiro;</li>
 *   <li>BR-05 — estadias até ao período de tolerância não pagam;</li>
 *   <li>BR-06 — o valor por cada período de 24 horas não ultrapassa o teto diário.</li>
 * </ul>
 */
public class Tarifario {

    public static final String PROP_PRECO_FRACAO = "parque.precoFracao";
    public static final String PROP_DURACAO_FRACAO_MINUTOS = "parque.duracaoFracaoMinutos";
    public static final String PROP_TOLERANCIA_MINUTOS = "parque.toleranciaMinutos";
    public static final String PROP_TETO_DIARIO = "parque.tetoDiario";

    private static final Duration UM_DIA = Duration.ofHours(24);

    private final double precoFracao;
    private final Duration duracaoFracao;
    private final Duration tolerancia;
    private final double tetoDiario;

    public Tarifario(double precoFracao, Duration duracaoFracao, Duration tolerancia, double tetoDiario) {
        if (precoFracao < 0) throw new IllegalArgumentException("O preço por fração não pode ser negativo.");
        if (duracaoFracao == null || duracaoFracao.isZero() || duracaoFracao.isNegative())
            throw new IllegalArgumentException("A duração da fração tem de ser positiva.");
        if (tolerancia == null || tolerancia.isNegative())
            throw new IllegalArgumentException("A tolerância não pode ser negativa.");
        if (tetoDiario < 0) throw new IllegalArgumentException("O teto diário não pode ser negativo.");
        this.precoFracao = precoFracao;
        this.duracaoFracao = duracaoFracao;
        this.tolerancia = tolerancia;
        this.tetoDiario = tetoDiario;
    }

    /** Tarifário configurado por propriedades de sistema, com os valores por omissão do BUSINESS_RULES.md. */
    public static Tarifario fromSystemProperties() {
        return new Tarifario(
                Double.parseDouble(System.getProperty(PROP_PRECO_FRACAO, "0.50")),
                Duration.ofMinutes(Long.parseLong(System.getProperty(PROP_DURACAO_FRACAO_MINUTOS, "15"))),
                Duration.ofMinutes(Long.parseLong(System.getProperty(PROP_TOLERANCIA_MINUTOS, "5"))),
                Double.parseDouble(System.getProperty(PROP_TETO_DIARIO, "20.00")));
    }

    public double calcular(Duration estadia) {
        if (estadia.isNegative()) throw new IllegalArgumentException("A duração da estadia não pode ser negativa.");

        // BR-05 — tolerância
        if (estadia.compareTo(tolerancia) <= 0) return 0.0;

        // BR-06 — cada período completo de 24 h paga no máximo o teto; o resto é limitado também ao teto
        long diasCompletos = estadia.dividedBy(UM_DIA);
        Duration resto = estadia.minus(UM_DIA.multipliedBy(diasCompletos));

        double tarifaDia = Math.min(tetoDiario, tarifaPorFracoes(UM_DIA));
        double tarifaResto = Math.min(tetoDiario, tarifaPorFracoes(resto));
        return diasCompletos * tarifaDia + tarifaResto;
    }

    // BR-04 — cada fração iniciada é cobrada por inteiro
    private double tarifaPorFracoes(Duration tempo) {
        long fracoesCompletas = tempo.dividedBy(duracaoFracao);
        boolean fracaoIniciada = !tempo.minus(duracaoFracao.multipliedBy(fracoesCompletas)).isZero();
        long fracoes = fracoesCompletas + (fracaoIniciada ? 1 : 0);
        return fracoes * precoFracao;
    }

    public double getPrecoFracao() { return precoFracao; }
    public Duration getDuracaoFracao() { return duracaoFracao; }
    public Duration getTolerancia() { return tolerancia; }
    public double getTetoDiario() { return tetoDiario; }
}
