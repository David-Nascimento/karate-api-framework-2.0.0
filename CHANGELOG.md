# Changelog

Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/).

## [2.0.0] - 2026-12-07

### Adicionado
- Ambientes `des` e `hml` (substituem `dev`); profiles `-Pdes`, `-Phml` e `-Plocal`, combináveis com os de tags.
- `Ambiente.java`: variáveis por `-D`, variável do sistema, `.env.<ambiente>` e `.env`, com teste unitário.
- Modelos `.env.example`, `.env.des.example` e `.env.hml.example`; `.env*` fora do Git.
- Cabeçalhos `X-Correlation-Id`, `X-Execucao-Id` e `X-Ambiente-Teste` em toda requisição.
- Configuração de retry, SSL e proxy por ambiente.
- Scaffold (`scaffold/Scaffold.java`): comandos `projeto`, `modulo` e `ambiente`.
- Features de saúde/SLA, contratos, validações com valores-limite, filtros e perfis (CSV), segurança e protocolo HTTP.
- Massa de dados em `dados/` (JSON e CSV) e schemas de carrinho e listagem.
- Tag `@defeito-conhecido` (fora da execução padrão) e o primeiro defeito registrado: JWT com a senha.
- `docs/estrategia-de-testes.md`.

### Alterado
- Ambiente padrão passa de `dev` para `des`.
- GitHub Actions e Jenkins recebem URL e credenciais por ambiente (Environments / Credentials).

### Corrigido
- A limpeza não removia usuários: `remover.feature` falhava quando o recurso não tinha token, deixando usuários de teste na API.

## [1.0.0] - 2026-11-22

### Adicionado
- Estrutura base com Karate 1.5.2, JUnit 5 e Maven.
- Configuração por ambiente (`dev`, `local`, `docker`).
- `DataFactory`, `MascaraDeLogs` e testes unitários.
- Helpers de usuário, login, produto e limpeza automática.
- Features de login, usuários, produtos, carrinhos e jornada de compra.
- Schemas de contrato.
- Dockerfile, docker-compose, Jenkinsfile e workflow do GitHub Actions.
- Documentação: README, arquitetura e contribuição.
