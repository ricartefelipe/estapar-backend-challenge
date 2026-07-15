# Auditoria técnica da versão originalmente entregue

## Lacunas confirmadas

1. A suíte original testava precificação, cobrança e desserialização, mas não testava o serviço principal de eventos, lotação, liberação, duplicidade, faturamento ponta a ponta ou concorrência.
2. `Sector.code` era chave primária e não havia entidades para garagem e veículo.
3. `open_hour`, `close_hour`, `duration_limit_minutes` e a ocupação inicial das vagas eram ignorados pelo DTO e pelo bootstrap.
4. A seleção da primeira vaga disponível não utilizava lock. Duas entradas podiam selecionar a mesma vaga. O `@Version` detectaria parte do conflito somente no flush/commit, sem recuperação controlada.
5. Não havia restrição de banco impedindo duas permanências ativas para a mesma placa.
6. O evento `PARKED` recalculava a tarifa ao mudar de setor, embora a regra determine o preço no momento da entrada.
7. A cobrança usava `Duration.toMinutes()`, que trunca segundos: `30m59s` podia ser gratuito e `60m59s` podia ser cobrado como apenas uma hora.
8. Um `EXIT` repetido retornava permanência não encontrada, em vez de ser tratado de forma idempotente.

## Correções aplicadas

- modelo com garagem, setor por chave técnica, veículo e permanência;
- persistência de horários e limite de permanência;
- lock pessimista por garagem, locks de vaga, controle otimista e retry;
- constraint única para permanência ativa;
- preservação da tarifa calculada no `ENTRY`;
- cobrança com precisão de segundos/nanossegundos;
- idempotência dos eventos principais;
- suíte unitária e integração MySQL com cenário concorrente;
- matriz explícita de requisito, implementação e teste.
