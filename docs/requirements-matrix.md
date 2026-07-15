# Matriz de aderência ao desafio

| Requisito | Implementação | Evidência de teste |
|---|---|---|
| Java 21 e Kotlin 2.1.x | Toolchain Java 21 e Kotlin 2.1.21 no Gradle | Build e suíte Gradle |
| Spring | Spring Boot Web, Data JPA, Validation e Actuator | Contexto e integração com MockMvc |
| MySQL | Driver MySQL, schema Flyway e Testcontainers MySQL | `ParkingFlowIntegrationTests` |
| Buscar e armazenar garagem/vagas no startup | `GarageBootstrapRunner` e `GarageBootstrapService` | `GarageBootstrapServiceTests` |
| Processar `ENTRY` | `ParkingEventTransactionalService.handleEntry` | Teste unitário e integração ponta a ponta |
| Processar `PARKED` | `ParkingEventTransactionalService.handleParked` | Teste de realocação preservando preço e integração |
| Processar `EXIT` | `ParkingEventTransactionalService.handleExit` | Teste de liberação/cobrança e integração |
| Marcar vaga ocupada na entrada | `occupySpot` dentro da transação | Teste de entrada e integração |
| Liberar vaga na saída | `releaseSpot` dentro da transação | Teste de saída e integração |
| Gratuidade até 30 minutos | `StayBillingService` | Limite exato de 30 minutos |
| Cobrança por hora arredondada para cima | `StayBillingService` com precisão subminuto | 30m01s, 60m, 60m01s e fração de segundo |
| Preço dinâmico na entrada | `DynamicPricingPolicy` | Limites 24%, 25%, 50%, 51%, 75% e 76% |
| Bloquear entrada com lotação total | Seleção transacional e `ParkingLotFullException` | Teste unitário, integração e concorrência |
| Fechar setor com 100% | Validação de `currentOccupancy < maxCapacity` | Testes de lotação |
| Receita por setor e data | `GET /revenue` e `RevenueService` | Teste unitário e fluxo ponta a ponta |
| Tratamento básico de erros | `ApiExceptionHandler` | Integração valida 400 e 409; 404 e 503 possuem mapeamento dedicado |
| Dados adicionais do simulador | Horários, limite de permanência e ocupação inicial persistidos | DTO e bootstrap tests |
| Concorrência da última vaga | Lock pessimista da garagem, locks de vaga, `@Version`, retry e constraint única | Teste concorrente com MySQL |
| Entradas duplicadas | Idempotência + unique active stay | Teste unitário e integração |
| Faturamento ponta a ponta | ENTRY → PARKED → EXIT → `/revenue` | `ParkingFlowIntegrationTests` |
