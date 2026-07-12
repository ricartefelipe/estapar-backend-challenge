# Arquitetura da solução

## Visão geral

A aplicação foi estruturada como um backend Spring Boot responsável por receber a configuração inicial da garagem, processar eventos enviados pelo simulador e disponibilizar uma API de consulta de faturamento.

A solução separa responsabilidades em quatro áreas principais:

- API REST;
- regras de domínio;
- persistência;
- integração com o simulador.

## Fluxo principal

1. A aplicação inicia e consulta `GET /garage` no simulador.
2. Setores e vagas são persistidos de forma idempotente.
3. O simulador envia eventos para `POST /webhook`.
4. O evento `ENTRY` cria uma permanência ativa e reserva uma vaga disponível.
5. O evento `PARKED` associa a permanência à vaga informada pelas coordenadas.
6. O evento `EXIT` finaliza a permanência, libera a vaga e calcula o valor total.
7. A API `GET /revenue` soma permanências finalizadas por setor e data.

## Decisões técnicas

### Persistência relacional

Foi usado MySQL porque o desafio solicita explicitamente esse banco. O modelo relacional é suficiente para representar setores, vagas e permanências, além de facilitar a consulta de faturamento por setor e data.

### Carga inicial idempotente

A carga da garagem pode ser executada mais de uma vez sem duplicar dados. Setores e vagas são atualizados quando já existem.

### Controle de ocupação

A ocupação é controlada em dois níveis:

- vaga ocupada ou disponível;
- ocupação atual do setor.

Esse modelo evita consultar todas as vagas do setor a cada entrada e permite bloquear novas entradas quando o setor atinge a capacidade máxima.

### Precificação

A tarifa horária é calculada durante a entrada do veículo a partir da ocupação do setor naquele momento.

O valor final é calculado na saída, aplicando a gratuidade de 30 minutos e o arredondamento para cima das horas cobradas.

### Faturamento

A API de faturamento soma o valor das permanências finalizadas usando o horário de saída dentro da data solicitada.

A consulta utiliza UTC para manter uma referência única de data e horário.

## Tratamento de ambiguidades

O evento `ENTRY` não informa setor ou vaga. Por isso, a aplicação reserva a primeira vaga disponível seguindo a ordenação por identificador.

O evento `PARKED` informa as coordenadas da vaga ocupada. Quando a vaga informada é diferente da vaga reservada na entrada, a aplicação libera a vaga anterior e associa a permanência à vaga física informada pelo simulador.

## Observabilidade e operação

A aplicação expõe Actuator para health check em:

```http
GET /actuator/health
```

Erros de domínio são tratados de forma centralizada e retornam respostas padronizadas para a API.
