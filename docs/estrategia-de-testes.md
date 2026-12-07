# Estratégia de testes

## Pirâmide por ambiente

| Ambiente | Quando roda | O que roda | Dados |
|---|---|---|---|
| `local` / `docker` | a cada PR | suíte inteira (`~@wip ~@defeito-conhecido`) | criados e apagados pelo cenário |
| `des` | a cada deploy em DES | `@smoke` e `@regression` | criados e apagados pelo cenário |
| `hml` | a cada deploy em HML e diariamente | `@saude` primeiro, depois `@regression` | criados e apagados pelo cenário; administrador fixo do ambiente vem dos segredos |

Regras para HML:

- URL e credenciais nunca ficam no repositório, só em `.env.hml` (máquina do QA) ou nos segredos do CI.
- Cenários que gravam conteúdo malicioso ou fazem carga levam `@envnot=hml`.
- `@saude` é só leitura: pode rodar logo após o deploy sem risco.

## Camadas de tags

| Dimensão | Tags |
|---|---|
| Camada | `@smoke`, `@regression`, `@e2e` |
| Domínio | `@auth`, `@usuarios`, `@produtos`, `@carrinhos` |
| Tema | `@saude`, `@contrato`, `@validacao`, `@seguranca`, `@http` |
| Controle | `@wip`, `@defeito-conhecido`, `@credenciais`, `@envnot=<amb>`, `@env=<amb>` |

## Catálogo por técnica

### 1. Saúde e SLA (`features/saude/saude.feature`)
- Cada rota de listagem responde 200, com JSON e dentro de `slaMs` (Scenario Outline).
- Cabeçalhos de segurança presentes (`x-content-type-options`, `x-frame-options`).
- Administrador do ambiente autentica (`@credenciais`).

### 2. Regras de negócio e CRUD (`auth/`, `usuarios/`, `produtos/`, `carrinhos/`)
- Caminho feliz de cada operação, conferindo o efeito com um GET posterior.
- Regras: e-mail único, nome de produto único, um carrinho por usuário, estoque reservado e devolvido.

### 3. Valores-limite e partição de equivalência (`produtos/produtos-validacoes.feature`)
- Inválidos a partir de `dados/produtos-invalidos.json`: preço 0, -1, 1.5 e texto; quantidade -1; nome vazio.
- Limites válidos: menor preço (1) e estoque zerado (0).
- Campo fora do contrato recusado; corpo vazio devolve todos os erros de uma vez.

### 4. Orientados a dados
- JSON quando o tipo importa (número continua número): `dados/produtos-invalidos.json`.
- CSV quando é uma tabela simples de texto: `dados/perfis-usuario.csv`.

### 5. Contrato (`contratos/contratos.feature`)
- `match each` com os schemas de `schemas/`, sempre filtrando pelo `_id` criado (em ambiente compartilhado há dados de outras pessoas).
- Schemas aninhados (`carrinho.json` usa `item-carrinho.json`) e totais calculados (`precoTotal == preco * quantidade`).

### 6. Autorização (`usuarios/usuarios-filtros.feature`, `produtos/produtos.feature`)
- Mesmo pedido, perfis diferentes: administrador recebe 201, cliente recebe 403.

### 7. Segurança (`seguranca/seguranca.feature`)
- Token vazio, sem `Bearer`, com assinatura adulterada e de usuário já excluído: 401.
- Injeção NoSQL (`$ne`, `$gt`) no login: 400, sem token.
- Script em campo de texto é guardado como texto, sem erro no servidor (`@envnot=hml`).
- JWT sem dados sensíveis (`@defeito-conhecido`: hoje o ServeRest expõe a senha).

### 8. Protocolo HTTP (`http/protocolo.feature`)
- JSON malformado: 400, nunca 500.
- Método ou rota não suportados: 405.
- DELETE idempotente, PUT com upsert, GET estável.
- `retry until` para condições assíncronas.

### 9. Ponta a ponta (`e2e/jornada-de-compra.feature`)
- Administrador publica produto, cliente compra, estoque é baixado e não volta após concluir.

## Critérios de qualidade de um cenário

1. Independente: cria seus dados e não depende da ordem de execução.
2. Limpo: registra em `recursos` tudo o que criou.
3. Determinístico: sem dados fixos, sem `sleep`; use `retry until` para esperas.
4. Legível: o nome do cenário diz o comportamento esperado.
5. Seguro para o ambiente: nada destrutivo em HML sem `@envnot=hml`.
