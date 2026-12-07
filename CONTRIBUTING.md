# Guia de contribuição

## Fluxo

1. Crie uma branch a partir de `main`: `feat/carrinho-validacoes`.
2. Escreva ou ajuste os cenários.
3. Rode localmente: `mvn test -Plocal` (e `mvn test -Phml,smoke` se tiver o `.env.hml`).
4. Abra um Pull Request preenchendo o checklist.

## Padrões para features

- Recurso novo da API: comece com `java scaffold/Scaffold.java modulo <recurso>` e remova o `@wip` quando estiver pronto.
- Um arquivo por recurso da API, em `features/<dominio>/`.
- Nome do cenário descreve o comportamento esperado, não o passo a passo.
- Tags obrigatórias: uma de camada (`@smoke`, `@regression`, `@e2e`) e uma de domínio.
- `@smoke` apenas para o caminho feliz essencial (rápido, poucos por domínio).
- Palavras-chave Gherkin em inglês (`Given/When/Then`); descrições em português.
- Background com `recursos` e `afterScenario`; todo dado criado é registrado para limpeza.
- Nunca use e-mails, nomes ou ids fixos: use `factory`.
- Nunca coloque senhas, tokens ou URLs de HML no repositório: use `.env.hml` (fora do Git) ou os segredos do CI.
- Cenário que não deve rodar em algum ambiente: `@envnot=<ambiente>`.
- Defeito da API ainda aberto: mantenha o cenário com `@defeito-conhecido` e registre na tabela do README.
- Massa de dados com muitos casos: arquivo em `dados/` (JSON se os tipos importam, CSV para texto).

## Padrões para Java

- Código de apoio em `support/`, sempre com teste unitário.
- Sem dependências externas além de Karate e JUnit.

## Mensagens de commit

Formato `tipo: descrição curta` — `feat`, `fix`, `docs`, `test`, `chore`, `ci`.
