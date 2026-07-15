# Arquitetura da solução

## Visão geral

A aplicação é um backend Spring Boot responsável por carregar a configuração do simulador, processar eventos de estacionamento e consultar faturamento. A solução mantém o escopo de um monólito modular, mas separa API, domínio, persistência, bootstrap e integração externa.

## Modelo de domínio

- `Garage`: raiz operacional usada também como ponto de serialização das transações da garagem.
- `Sector`: divisão lógica da garagem, com preço-base, capacidade, ocupação, horário de funcionamento e limite de permanência.
- `ParkingSpot`: vaga física identificada pelo ID fornecido pelo simulador.
- `Vehicle`: identidade persistente do veículo, normalizada pela placa.
- `VehicleStay`: permanência do veículo, com setor, vaga, preço congelado na entrada, limite esperado de saída, valor final e estado.

Chaves técnicas (`BIGINT`) são usadas para garagem, setor, veículo e permanência. O código do setor e a placa são chaves de negócio protegidas por restrições únicas, mas não são usados como chave primária.

## Fluxo principal

1. A aplicação consulta `GET /garage` no startup.
2. Garagem, setores e vagas são persistidos de forma idempotente.
3. A ocupação inicial é reconciliada a partir das vagas retornadas pelo simulador.
4. `ENTRY` normaliza a placa, valida duplicidade, seleciona uma vaga em setor aberto, congela a tarifa e cria a permanência.
5. `PARKED` confirma ou corrige a vaga física sem recalcular o preço definido na entrada.
6. `EXIT` libera a vaga, calcula a cobrança, finaliza a permanência e registra eventual extrapolação do limite de duração.
7. `GET /revenue` soma permanências finalizadas por setor e data em UTC.

## Concorrência e consistência

O fluxo de eventos é transacional. Antes de alterar ocupação, a aplicação adquire um lock pessimista na linha da garagem. Essa escolha serializa operações concorrentes dentro da mesma garagem e impede que duas entradas consumam simultaneamente a última vaga.

Além disso:

- vagas consultadas para reserva usam lock pessimista;
- entidades mutáveis possuem `@Version` para detecção de atualização concorrente;
- falhas transitórias de lock são repetidas com limite e backoff;
- existe restrição única no banco impedindo duas permanências ativas para o mesmo veículo;
- `ENTRY`, `PARKED` na mesma vaga e repetição do mesmo `EXIT` são idempotentes.

O lock por garagem é deliberadamente conservador para o desafio. Em uma plataforma com diversas garagens e alto volume, ele ainda permite paralelismo entre garagens. Caso uma única garagem se torne um hotspot, a estratégia pode evoluir para locks por setor/vaga e alocação atômica.

## Precificação

A tarifa é calculada uma única vez no `ENTRY`, com base na ocupação anterior à entrada:

- menor que 25%: `-10%`;
- de 25% até 50%: preço-base;
- acima de 50% até 75%: `+10%`;
- acima de 75%: `+25%`.

O preço fica congelado na permanência, mesmo quando o evento `PARKED` corrige a vaga ou o setor físico.

## Cobrança

- até 30 minutos: gratuito;
- acima de 30 minutos: cobrança desde a primeira hora;
- qualquer fração de hora é arredondada para cima, inclusive frações inferiores a um minuto.

O cálculo usa duração com precisão de segundos e nanossegundos para não considerar, por truncamento, `30m59s` como gratuito ou `60m59s` como uma única hora.

## Horário de funcionamento e limite de permanência

Os campos `open_hour`, `close_hour` e `duration_limit_minutes` do simulador fazem parte do modelo.

- entradas só podem usar setores abertos no horário do evento;
- intervalos que atravessam a meia-noite são suportados;
- horários iguais representam funcionamento 24 horas;
- a permanência guarda `expected_exit_time`;
- ao sair, `duration_limit_exceeded` registra se o limite foi ultrapassado.

O desafio não define bloqueio de saída nem sobretaxa por ultrapassar o limite. Por isso, a aplicação registra a violação sem inventar uma penalidade comercial.

## Tratamento de ambiguidades

O evento `ENTRY` não informa setor ou vaga. A aplicação reserva a primeira vaga disponível, em ordem de ID, pertencente a um setor aberto e com capacidade.

O evento `PARKED` informa as coordenadas reais. Se forem diferentes da reserva, a transação libera a vaga anterior e ocupa a informada. A tarifa continua sendo a definida no `ENTRY`, conforme a regra do desafio.

## Estratégia de testes

- testes unitários de limites da precificação;
- testes unitários de cobrança com segundos e nanossegundos;
- testes de horários normais e atravessando meia-noite;
- testes do processamento de `ENTRY`, duplicidade, lotação, `PARKED`, `EXIT` e limite de duração;
- testes do bootstrap e faturamento;
- teste de integração ponta a ponta com MySQL via Testcontainers;
- teste concorrente de duas entradas disputando a última vaga;
- testes de integração dos erros HTTP de evento incompleto e lotação total.
