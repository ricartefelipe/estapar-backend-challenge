# Registro de validação

## Verificações concluídas neste ambiente

- leitura integral da versão originalmente entregue;
- comparação requisito a requisito com o enunciado;
- compilação sintática de todos os arquivos Kotlin de produção com o compilador local e contratos mínimos das APIs externas;
- compilação sintática de todos os testes unitários;
- compilação sintática dos testes de integração;
- execução direta das regras puras de precificação, cobrança e horário de funcionamento, incluindo limites de nanossegundos;
- revisão do schema Flyway, entidades, repositórios, transações, locks e restrições de unicidade;
- conferência do conteúdo do pacote final e teste de integridade do ZIP.

## Limitação do ambiente usado na reparação

A execução real de `./gradlew clean test jacocoTestReport` não pôde ser concluída neste ambiente porque a distribuição Gradle ainda não estava em cache e o runtime não possui acesso a `services.gradle.org`. Docker também não está instalado neste runtime, portanto os testes Testcontainers não puderam subir o MySQL.

As compilações sintáticas realizadas não substituem o build real do Spring/Gradle. Por isso, a versão só deve ser considerada validada integralmente depois da execução abaixo em uma máquina com internet e Docker:

```bash
./gradlew clean test jacocoTestReport
```

Em seguida:

```bash
docker compose up -d mysql garage-sim
./gradlew bootRun
```

E valide:

```bash
curl http://localhost:3000/garage
curl http://localhost:3003/actuator/health
```
