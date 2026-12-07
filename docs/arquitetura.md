# Arquitetura e decisões

## Camadas

```
features/      → o QUE é testado (negócio, legível)
common/        → COMO executar ações repetidas (helpers)
schemas/       → contratos esperados
dados/         → massa de dados (JSON/CSV) para cenários orientados a dados
karate-config  → ambiente e contexto global
support (Java) → o que o DSL não faz bem: variáveis de ambiente, geração de dados, mascaramento de logs
scaffold/      → gerador de projeto, módulo e ambiente (fora do classpath de teste)
runners        → execução paralela e relatórios
```

Regra de dependência: `features` usam `common` e `schemas`; `common` não usa `features`.

## Decisões

**1. Um arquivo JSON por ambiente.** `karate.env` escolhe `config/<env>.json` (`des`, `hml`, `local`, `docker`). Adicionar um ambiente é criar um arquivo (`java scaffold/Scaffold.java ambiente <nome>`), sem tocar em código.

**2. Dados gerados, nunca fixos.** `DataFactory` cria e-mails e nomes únicos. Cenários não dependem de registros pré-existentes e podem rodar em paralelo sem colisão.

**3. Cada cenário limpa o que criou.** O cenário registra recursos na lista `recursos`; o hook `afterScenario` os remove em ordem inversa (carrinho → produto → usuário), respeitando as dependências da API. A limpeza não tem asserções: nunca reprova um cenário.

**4. Helpers retornam dados, o cenário registra a limpeza.** Chamadas `call` têm escopo isolado; manter o registro no cenário deixa explícito o que ele criou.

**5. Validações negativas conferem o essencial.** Status e mensagem de negócio estáveis; evita-se acoplar o teste a textos de validação que mudam.

**6. Logs mascarados.** `MascaraDeLogs` troca `Authorization` e campos `password` por `***` em logs e relatórios, que costumam virar artefato de CI.

**7. Tags em duas dimensões.** Camada (`@smoke`, `@regression`, `@e2e`) e domínio (`@usuarios`, `@produtos`...). `@wip` exclui por padrão.

**8. Configuração em camadas.** `Ambiente.java` resolve cada valor na ordem `-D` > variável do sistema > `.env.<ambiente>` > `.env` > JSON. O JSON guarda o que não é segredo; o resto vem de fora. Em HML a URL e as credenciais são obrigatórias e a execução para com uma mensagem que diz como configurar.

**9. Ambiente decide o que pode rodar.** As tags nativas `@env=` e `@envnot=` do Karate evitam `if` dentro dos cenários.

**10. Rastreabilidade.** Toda requisição leva `X-Correlation-Id` (único por chamada) e `X-Execucao-Id` (único por execução), para cruzar uma falha com os logs da API.

**11. Scaffold em Java puro.** `scaffold/Scaffold.java` roda com `java Arquivo.java` (Java 11+), igual no Windows, Linux e macOS, sem Maven, Node ou scripts de shell. Módulos gerados nascem com `@wip` para não quebrar a suíte.

**12. Defeito conhecido é teste, não comentário.** O cenário que reproduz o defeito fica no repositório com `@defeito-conhecido`, fora da execução padrão; quando o defeito for corrigido, basta remover a tag.

## Fluxo de execução

```
mvn test → surefire → ApiTest → Runner (N threads)
        → karate-config.js (config/<env>.json + Ambiente: -D, variáveis, .env) → feature → Background (recursos, hook)
        → cenário → afterScenario (limpeza) → relatórios em target/karate-reports
```

## Evolução sugerida

- Contract testing com OpenAPI (validar respostas contra o Swagger).
- Testes de performance reutilizando as features com Gatling.
- Relatório Allure ou integração com Xray/Jira.
- Ler segredos direto de um cofre (Vault, AWS Secrets Manager) em `Ambiente.java`.
