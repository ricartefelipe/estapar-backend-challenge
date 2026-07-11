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

## Como executar o banco

```bash
docker compose up -d mysql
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

## Configurações

| Variável | Valor padrão | Descrição |
|---|---:|---|
| `SERVER_PORT` | `3003` | Porta da aplicação |
| `DB_URL` | `jdbc:mysql://localhost:3306/estapar?...` | URL JDBC do MySQL |
| `DB_USERNAME` | `estapar` | Usuário do banco |
| `DB_PASSWORD` | `estapar` | Senha do banco |
| `GARAGE_SIMULATOR_BASE_URL` | `http://localhost:3000` | URL base do simulador |

## Estratégia de implementação

A implementação será evoluída por PRs pequenos:

1. Estrutura inicial do projeto.
2. Modelo de domínio e persistência.
3. Integração com o simulador.
4. Webhook de eventos.
5. Regras de negócio de ocupação e preço.
6. API de receita.
7. Testes e acabamento final.
