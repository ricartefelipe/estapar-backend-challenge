# Estapar Backend Developer Test

Backend em Kotlin + Spring Boot para gerenciamento de estacionamento, processamento de eventos e faturamento por setor.

## Stack

- Java 21
- Kotlin 2.1.21
- Spring Boot 3.5
- Spring Web, Validation e Data JPA
- MySQL 8.4
- Flyway
- Gradle Kotlin DSL
- JUnit 5, Mockito, MockMvc e Testcontainers
- JaCoCo

## Funcionalidades

- carga inicial da garagem, setores e vagas pelo simulador;
- processamento dos eventos `ENTRY`, `PARKED` e `EXIT`;
- ocupação e liberação transacional de vagas;
- tarifa dinâmica congelada no momento da entrada;
- gratuidade de 30 minutos e arredondamento da cobrança para cima;
- horário de funcionamento por setor;
- limite de permanência com registro de extrapolação;
- faturamento por setor e data;
- idempotência dos principais eventos;
- proteção contra concorrência na disputa pela última vaga.

## Como executar

Suba o MySQL e o simulador:

```bash
docker compose up -d mysql garage-sim
```

Valide o simulador:

```bash
curl http://localhost:3000/garage
```

Inicie a aplicação:

```bash
./gradlew bootRun
```

A aplicação usa a porta `3003`.

```bash
curl http://localhost:3003/actuator/health
```

## Configurações

| Variável | Padrão | Finalidade |
|---|---|---|
| `SERVER_PORT` | `3003` | Porta HTTP |
| `DB_URL` | `jdbc:mysql://localhost:3306/estapar...` | URL JDBC |
| `DB_USERNAME` | `estapar` | Usuário MySQL |
| `DB_PASSWORD` | `estapar` | Senha MySQL |
| `GARAGE_SIMULATOR_BASE_URL` | `http://localhost:3000` | URL do simulador |
| `GARAGE_SIMULATOR_BOOTSTRAP_ENABLED` | `true` | Carga no startup |
| `PARKING_GARAGE_CODE` | `GARAGE-1` | Código lógico da garagem |
| `PARKING_CONCURRENCY_MAX_ATTEMPTS` | `3` | Tentativas após falha transitória |
| `PARKING_CONCURRENCY_BACKOFF_MILLIS` | `25` | Backoff inicial entre tentativas |

## Modelo

A solução possui entidades explícitas para:

- garagem;
- setor;
- vaga;
- veículo;
- permanência.

O setor usa chave técnica e mantém o código como chave de negócio única dentro da garagem. A placa também é única, mas pertence à entidade `Vehicle`.

A permanência armazena:

- horário de entrada e saída;
- setor e vaga;
- tarifa congelada no `ENTRY`;
- saída esperada segundo o limite do setor;
- indicação de limite excedido;
- valor final e status.

## Concorrência

Antes de processar qualquer evento, a aplicação adquire lock pessimista na garagem. A reserva de vaga também usa consulta com lock. Assim, duas entradas simultâneas não conseguem consumir a mesma última vaga.

A solução também utiliza:

- `@Version` nas entidades mutáveis;
- retry limitado para falhas transitórias de lock;
- restrição única no banco para impedir duas permanências ativas do mesmo veículo;
- idempotência para `ENTRY` duplicado, `PARKED` repetido na mesma vaga e repetição do mesmo `EXIT`.

## Regras de preço

A tarifa é calculada antes de incrementar a ocupação da entrada:

- ocupação menor que 25%: desconto de 10%;
- ocupação de 25% até 50%: preço-base;
- ocupação acima de 50% até 75%: acréscimo de 10%;
- ocupação acima de 75%: acréscimo de 25%.

A tarifa não é recalculada no `PARKED`, mesmo se o simulador informar outra vaga ou setor.

## Regra de cobrança

- até 30 minutos: `R$ 0,00`;
- acima de 30 minutos: cobrança desde a primeira hora;
- frações de hora são arredondadas para cima;
- segundos e nanossegundos são considerados, evitando truncamento de duração.

## Horários e limite de permanência

Os campos `open_hour`, `close_hour` e `duration_limit_minutes` retornados pelo simulador são persistidos.

Uma entrada só reserva vaga em setor aberto. Horários iguais representam funcionamento 24 horas e intervalos atravessando a meia-noite são suportados.

Como o enunciado não define penalidade para extrapolação, a saída continua permitida e a permanência registra `duration_limit_exceeded`.

## Webhook

```http
POST http://localhost:3003/webhook
```

Entrada:

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{"license_plate":"ZUL0001","entry_time":"2025-01-01T12:00:00.000Z","event_type":"ENTRY"}'
```

Vaga efetiva:

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{"license_plate":"ZUL0001","lat":-23.561684,"lng":-46.655981,"event_type":"PARKED"}'
```

Saída:

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{"license_plate":"ZUL0001","exit_time":"2025-01-01T13:00:01.000Z","event_type":"EXIT"}'
```

## Faturamento

A API aceita parâmetros de query e mantém compatibilidade com o corpo apresentado no enunciado.

```bash
curl 'http://localhost:3003/revenue?date=2025-01-01&sector=A'
```

Resposta:

```json
{
  "amount": 18.00,
  "currency": "BRL",
  "timestamp": "2025-01-01T13:00:02Z"
}
```

A data é interpretada em UTC.

## Testes

```bash
./gradlew clean test jacocoTestReport
```

A suíte cobre:

- limites da precificação;
- cobrança nos limites de segundos e horas;
- funcionamento normal e atravessando meia-noite;
- `ENTRY`, duplicidade, lotação, `PARKED` e `EXIT`;
- bootstrap dos campos do simulador;
- faturamento;
- fluxo ponta a ponta com MySQL;
- duas entradas concorrentes disputando a última vaga;
- respostas HTTP para evento incompleto e lotação total.

Os testes de integração usam Testcontainers e exigem Docker disponível. O relatório HTML do JaCoCo é gerado em:

```text
build/reports/jacoco/test/html/index.html
```

## Documentação

- [Arquitetura](docs/architecture.md)
- [Matriz de requisitos](docs/requirements-matrix.md)
- [Auditoria da versão original](docs/technical-audit.md)
- [Registro de validação](docs/validation.md)
