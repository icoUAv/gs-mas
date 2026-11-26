# ParquePolis — Business Rules

Regras de negócio aprovadas em 2026-11-26.

| ID | Regra | Área |
|---|---|---|
| BR-01 | Veículo único | Entrada |
| BR-02 | Capacidade do parque | Entrada |
| BR-03 | Saída só com ticket ativo deste parque | Saída |
| BR-04 | Tarifa por fração iniciada | Tarifação |
| BR-05 | Período de tolerância | Tarifação |
| BR-06 | Tarifa máxima diária | Tarifação |
| BR-07 | Atribuição de lugar | Lugares |

---

## Entrada

### BR-01 — Veículo único
Um veículo, identificado pela matrícula, não pode entrar no parque se já tiver um ticket ativo.

- A tentativa de entrada é recusada com erro.
- Não é emitido ticket e não é ocupado nenhum lugar.

### BR-02 — Capacidade do parque
A entrada só é permitida se existir pelo menos um lugar livre.

- Com o parque cheio, a entrada é recusada com erro.
- A cancela não abre para uma entrada recusada.

## Saída

### BR-03 — Saída só com ticket ativo deste parque
A saída só pode ser registada com um ticket ativo emitido por este parque.

- Um ticket já fechado é recusado.
- Um ticket desconhecido, isto é, não emitido por este parque, é recusado.
- Numa saída válida, o ticket é fechado e o lugar do veículo é libertado.

## Tarifação

### BR-04 — Tarifa por fração iniciada
O tempo de estacionamento é cobrado por frações de tempo. Cada fração iniciada é cobrada por inteiro.

- `tarifa = ceil(duração / duraçãoFração) × preçoFração`
- A duração da fração é configurável (por omissão, 15 minutos).
- O preço por fração é configurável (por omissão, 0,50 €).
- Exemplo com frações de 15 min: 16 minutos = 2 frações = 1,00 €.

### BR-05 — Período de tolerância
As estadias com duração até ao período de tolerância não pagam tarifa.

- O período de tolerância é configurável (por omissão, 5 minutos).
- Dentro da tolerância, a tarifa é 0 €.
- Acima da tolerância, a tarifa é calculada pela BR-04 sobre a duração total, desde a entrada.

### BR-06 — Tarifa máxima diária
O valor cobrado por cada período de 24 horas não pode ultrapassar um teto configurável (por omissão, 20 €).

- Por cada período completo de 24 horas, cobra-se no máximo o teto.
- O tempo restante, inferior a 24 horas, é calculado pela BR-04 e limitado igualmente ao teto.
- Exemplo com teto de 20 €: 26 horas = 20 € + tarifa de 2 horas.

## Lugares

### BR-07 — Atribuição de lugar
Na entrada, é atribuído ao veículo o lugar livre com o número mais baixo.

- O número do lugar não fica registado no ticket.

---

## Configuração

O tarifário (`parque.Tarifario`) lê estas propriedades de sistema:

| Propriedade | Regra | Por omissão |
|---|---|---|
| `parque.precoFracao` | BR-04 | `0.50` (€) |
| `parque.duracaoFracaoMinutos` | BR-04 | `15` |
| `parque.toleranciaMinutos` | BR-05 | `5` |
| `parque.tetoDiario` | BR-06 | `20.00` (€) |

Também se pode passar um `Tarifario` diretamente no construtor `Parque(nome, capacidade, tarifario)`.

---

