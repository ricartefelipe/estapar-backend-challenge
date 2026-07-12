# Estapar Backend Developer Test

Backend em Kotlin + Spring Boot para o desafio técnico de gerenciamento de estacionamento.

## Objetivo

Implementar uma API para:

- carregar a configuração inicial da garagem a partir do simulador;
- receber eventos de entrada, estacionamento e saída de veículos;
- controlar ocupação de vagas;
- calcular faturamento por setor e data.

## Stack

- Java 21
- Kotlin 2.1.x
- Spring Boot
- MySQL
- Flyway
- Gradle Kotlin DSL

## Como executar a infraestrutura

O `docker-compose.yml` possui os serviços de MySQL e simulador.

```bash
docker compose up -d mysql garage-sim
```

Para validar se o simulador está respondendo:

```bash
curl http://localhost:3000/garage
```

Caso prefira executar o simulador manualmente:

```bash
docker rm -f garage-sim 2>/dev/null || true

docker run -d \
  --name garage-sim \
  -p 3000:3000 \
  --add-host=host.docker.internal:host-gateway \
  -e EXTERNAL_API_URL=http://host.docker.internal:3003/webhook \
  cfontes0estapar/garage-sim:1.0.0
```

## Como executar a aplicação

```bash
./gradlew bootRun
```

A aplicação sobe por padrão na porta `3003`.

Health check:

```bash
curl http://localhost:3003/actuator/health
```

## Como executar os testes

```bash
./gradlew clean test
```

## Configurações

| Variável | Valor padrão | Descrição |
|---|---:|---|
| `SERVER_PORT` | `3003` | Porta da aplicação |
| `DB_URL` | `jdbc:mysql://localhost:3306/estapar?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | URL JDBC do MySQL |
| `DB_USERNAME` | `estapar` | Usuário do banco |
| `DB_PASSWORD` | `estapar` | Senha do banco |
| `GARAGE_SIMULATOR_BASE_URL` | `http://localhost:3000` | URL base do simulador |
| `GARAGE_SIMULATOR_BOOTSTRAP_ENABLED` | `true` | Habilita a carga inicial da garagem no startup |

## Fluxo de inicialização

Ao iniciar, a aplicação consulta o simulador em:

```http
GET http://localhost:3000/garage
```

A configuração retornada é usada para persistir os setores e as vagas da garagem.

A carga inicial é idempotente, permitindo reiniciar a aplicação sem duplicar setores ou vagas já existentes.

## Webhook de eventos

O simulador envia eventos para:

```http
POST http://localhost:3003/webhook
```

Eventos suportados:

- `ENTRY`
- `PARKED`
- `EXIT`

O processamento registra a permanência do veículo, atualiza a vaga associada, controla a ocupação e finaliza a permanência na saída.

## Regras de ocupação e preço

Na entrada do veículo, a aplicação reserva uma vaga disponível e calcula a tarifa horária com base na ocupação do setor naquele momento.

Regras aplicadas:

- ocupação menor que 25%: desconto de 10%;
- ocupação até 50%: preço base;
- ocupação até 75%: acréscimo de 10%;
- ocupação acima de 75%: acréscimo de 25%;
- setor com 100% de ocupação não aceita novas entradas;
- permanências de até 30 minutos não são cobradas;
- após 30 minutos, a cobrança é feita por hora cheia, com arredondamento para cima.

O valor final é calculado no evento `EXIT` e armazenado na permanência do veículo.

## API de faturamento

A receita pode ser consultada por setor e data:

```http
GET http://localhost:3003/revenue?date=2025-01-01&sector=A
```

Exemplo:

```bash
curl 'http://localhost:3003/revenue?date=2025-01-01&sector=A'
```

Resposta esperada:

```json
{
  "amount": 40.50,
  "currency": "BRL",
  "timestamp": "2025-01-01T12:00:00Z"
}
```

A consulta considera permanências finalizadas no setor informado, usando o horário de saída dentro do dia solicitado em UTC.

## Validação da carga inicial

Após subir a infraestrutura e a aplicação, os dados carregados podem ser conferidos no MySQL:

```sql
SELECT * FROM sectors;

SELECT COUNT(*) FROM parking_spots;

SELECT * FROM parking_spots LIMIT 10;
```

## Validação básica do webhook

Exemplo de evento de entrada:

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{"license_plate":"ZUL0001","entry_time":"2025-01-01T12:00:00.000Z","event_type":"ENTRY"}'
```

Exemplo de evento estacionado:

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{"license_plate":"ZUL0001","lat":-23.561684,"lng":-46.655981,"event_type":"PARKED"}'
```

Exemplo de evento de saída:

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{"license_plate":"ZUL0001","exit_time":"2025-01-01T13:00:00.000Z","event_type":"EXIT"}'
```

Após a saída, o valor calculado pode ser conferido no banco:

```sql
SELECT license_plate, sector_code, entry_time, exit_time, hourly_price, total_amount, status
FROM vehicle_stays
ORDER BY id DESC;
```

## Validação do faturamento

Após registrar e finalizar permanências, consulte a receita por setor e data:

```bash
curl 'http://localhost:3003/revenue?date=2025-01-01&sector=A'
```

Também é possível conferir o total diretamente no banco:

```sql
SELECT sector_code, DATE(exit_time) AS revenue_date, SUM(total_amount) AS amount
FROM vehicle_stays
WHERE status = 'FINISHED'
GROUP BY sector_code, DATE(exit_time);
```

## Documentação técnica

A visão geral das decisões técnicas está em:

```text
docs/architecture.md
```

## Estratégia de implementação

A implementação foi evoluída por PRs pequenos:

1. Estrutura inicial do projeto.
2. Modelo de domínio e persistência.
3. Integração com o simulador.
4. Webhook de eventos.
5. Regras de negócio de ocupação e preço.
6. API de receita.
7. Testes e acabamento final.

## Status atual

Implementado:

- estrutura inicial do projeto;
- modelo de persistência para setores, vagas e permanências;
- integração inicial com o simulador;
- carga inicial idempotente da configuração da garagem;
- endpoint de webhook para eventos `ENTRY`, `PARKED` e `EXIT`;
- persistência da permanência do veículo;
- atualização da ocupação de vagas e setores;
- bloqueio de entrada quando não há setor disponível;
- cálculo de tarifa dinâmica por ocupação;
- cálculo do valor da permanência no evento de saída;
- API de faturamento por setor e data;
- testes unitários das regras de preço e permanência;
- testes de desserialização dos contratos externos do simulador;
- documentação técnica complementar.
