# Karate API Framework

Estrutura de referência para testes automatizados de API com [Karate](https://github.com/karatelabs/karate), pensada para ser copiada e adaptada por times de QA. O exemplo testa a API [ServeRest](https://serverest.dev) (usuários, login, produtos e carrinhos), mas toda a organização — ambientes DES/HML, variáveis de ambiente, dados, limpeza, relatórios, CI e scaffold — é independente da API.

> **Status:** 71 cenários passando contra o ServeRest 3.5.1 local (Karate 1.5.2, 4 threads), nos ambientes `local` e `hml` simulado. Os testes unitários de `Ambiente` e `DataFactory` também passam. Há 1 cenário marcado como `@defeito-conhecido`, que falha de propósito (veja [Defeitos conhecidos](#defeitos-conhecidos)).

## O que este projeto demonstra

| Prática | Onde |
|---|---|
| Ambientes DES e HML (mais `local` e `docker`) | `src/test/resources/config/*.json` |
| Variáveis de ambiente e arquivos `.env` por ambiente, sem segredo no Git | `support/Ambiente.java`, `.env*.example` |
| Falha rápida e explicativa quando falta configuração | `karate-config.js` |
| Scaffold: gerar projeto novo, módulo (recurso da API) e ambiente | `scaffold/Scaffold.java` |
| Rastreabilidade: `X-Correlation-Id` e `X-Execucao-Id` em toda requisição | `common/http/cabecalhos.js` |
| Dados únicos e independentes (execução em paralelo segura) | `support/DataFactory.java` |
| Massa de dados em JSON e CSV (cenários orientados a dados) | `src/test/resources/dados/` |
| Cada cenário cria e remove seus próprios dados | `common/limpeza/*` (hook `afterScenario`) |
| Contrato com schemas reutilizáveis (`match each`, campos opcionais) | `src/test/resources/schemas/` |
| Cenários só para alguns ambientes (`@envnot=hml`) | `features/seguranca/seguranca.feature` |
| Mascaramento de senhas e tokens nos logs | `support/MascaraDeLogs.java` |
| Seleção por profiles combináveis (`-Phml,smoke`) | `pom.xml` |
| Execução paralela e relatórios (HTML, JUnit XML, Cucumber JSON) | `runners/ApiTest.java` |
| Jenkins e GitHub Actions com segredos por ambiente | `Jenkinsfile`, `.github/workflows/ci.yml` |

## Estrutura

```
karate-api-framework/
├── pom.xml                                # versões, profiles de ambiente e de tags
├── .env.example / .env.des.example / .env.hml.example
├── Dockerfile / docker-compose.yml / Jenkinsfile / .github/workflows/ci.yml
├── scaffold/
│   ├── Scaffold.java                      # gerador: projeto, modulo, ambiente
│   └── templates/                         # modelos usados pelo gerador
├── docs/                                  # arquitetura e estratégia de testes
└── src/test
    ├── java/com/davidnascimento/qa
    │   ├── runners/ApiTest.java           # executa a suíte em paralelo
    │   └── support/                       # Ambiente, DataFactory, MascaraDeLogs (+ testes)
    └── resources
        ├── karate-config.js               # monta o contexto do ambiente
        ├── config/                        # des.json, hml.json, local.json, docker.json
        ├── dados/                         # massa de dados (JSON/CSV)
        ├── schemas/                       # contratos JSON
        ├── common/                        # helpers: auth, http, usuarios, produtos, limpeza
        └── features/
            ├── saude/                     # smoke pós-deploy, só leitura
            ├── auth/ usuarios/ produtos/ carrinhos/
            ├── contratos/                 # schemas e totais
            ├── seguranca/                 # tokens, perfis, injeção
            ├── http/                      # métodos, idempotência, retry
            └── e2e/                       # jornada de compra
```

## Pré-requisitos

- Java 17 ou superior
- Maven 3.8 ou superior
- (opcional) Docker, para rodar a API localmente

## Ambientes e variáveis

| Ambiente | Comando | URL | Credenciais (`QA_ADMIN_*`) | Observações |
|---|---|---|---|---|
| `des` (padrão) | `mvn test -Pdes` | `config/des.json` (`https://serverest.dev`) | opcionais | livre para criar e apagar dados |
| `hml` | `mvn test -Phml` | **só por variável** (`KARATE_BASE_URL`) | **obrigatórias** | cenários `@envnot=hml` não rodam |
| `local` | `mvn test -Plocal` | `http://localhost:3000` | opcionais | `docker compose up -d serverest` |
| `docker` | via `docker compose` | `http://serverest:3000` | opcionais | suíte inteira em container |

Cada valor é procurado nesta ordem (o primeiro que existir vence):

1. `-DNOME=valor` na linha de comando
2. variável de ambiente do sistema (CI, Docker, terminal)
3. arquivo `.env.<ambiente>` na raiz do projeto (ex.: `.env.hml`)
4. arquivo `.env` na raiz do projeto
5. `config/<ambiente>.json`

| Variável | Para quê |
|---|---|
| `KARATE_BASE_URL` | URL da API (obrigatória em HML) |
| `QA_ADMIN_EMAIL` / `QA_ADMIN_PASSWORD` | administrador pré-cadastrado no ambiente (obrigatório em HML) |
| `KARATE_SLA_MS` | tempo máximo de resposta nos cenários de SLA |
| `KARATE_CONNECT_TIMEOUT` / `KARATE_READ_TIMEOUT` | timeouts HTTP |
| `KARATE_SSL_INSECURE` | aceitar certificado autoassinado |
| `KARATE_PROXY` | proxy corporativo |

Os arquivos `.env` e `.env.<ambiente>` ficam fora do Git (`.gitignore`); só os modelos `*.example` são versionados. No CI, use os segredos do próprio servidor.

Se faltar algo obrigatório, a execução para na hora com a instrução de como resolver:

```
Variável obrigatória 'KARATE_BASE_URL' não definida para o ambiente 'hml'. Defina-a como variável
de ambiente, com -DKARATE_BASE_URL=... ou no arquivo .env.hml (veja .env.example).
```

## Primeira execução

```bash
# 1. Testes unitários do código de apoio (não precisam de rede nem da API)
mvn test -Dtest="DataFactoryTest,AmbienteTest"

# 2. Suíte completa em DES (API pública)
mvn test -Pdes

# 3. Suíte completa contra a API local (recomendado: rápido e sem afetar ambiente compartilhado)
docker compose up -d serverest
mvn test -Plocal

# 4. Simular HML na sua máquina (usa a API local e o administrador que o ServeRest já traz)
cp .env.hml.example .env.hml          # PowerShell: Copy-Item .env.hml.example .env.hml
mvn test -Phml
```

## Selecionando testes

```bash
mvn test -Phml,smoke                   # smoke em HML
mvn test -Pdes,regression              # regressão em DES
mvn test -Pe2e                         # só @e2e (no ambiente padrão, DES)
mvn test -Dkarate.options="--tags @saude"      # checagem pós-deploy, só leitura
mvn test -Dkarate.options="--tags @seguranca"  # um tema
mvn test -Dkarate.threads=6            # mais paralelismo
```

Tags especiais:

- `@wip`: em desenvolvimento, fora de qualquer execução padrão (os módulos gerados pelo scaffold nascem com ela).
- `@defeito-conhecido`: reproduz um defeito aberto; fica fora até ser corrigido.
- `@envnot=hml` / `@env=des`: tags nativas do Karate para restringir um cenário a certos ambientes.
- `@credenciais`: usa o administrador do ambiente; é pulado quando `QA_ADMIN_*` não está definido (exceto em HML, onde é obrigatório).

## Scaffold

Só precisa do Java (sem Maven). Rode na raiz do projeto; no Windows o comando é o mesmo, com `\` no caminho se preferir.

```bash
# Novo recurso da API: feature, helper, schema e massa de dados (nasce com @wip)
java scaffold/Scaffold.java modulo pedidos
java scaffold/Scaffold.java modulo notas-fiscais --rota v1/notas-fiscais --id codigo

# Novo ambiente (sem --url, a URL vira variável obrigatória, como em HML)
java scaffold/Scaffold.java ambiente stg

# Novo projeto a partir deste, com outro pacote Java e outro nome
java scaffold/Scaffold.java projeto ../pedidos-api-tests --pacote com.empresa.qa \
  --nome "Pedidos API" --url https://des.pedidos.empresa.com.br --sem-exemplos

java scaffold/Scaffold.java --help
```

O `projeto` não copia `target/`, `.git/` nem arquivos `.env` (só os `*.example`). Com `--sem-exemplos`, remove os testes do ServeRest e deixa só a feature de saúde (`--rota-saude` define a rota, padrão `health`).

## Catálogo de cenários

71 cenários, organizados por técnica. Detalhes em [docs/estrategia-de-testes.md](docs/estrategia-de-testes.md).

| Técnica | Exemplo | Arquivo |
|---|---|---|
| Smoke pós-deploy e SLA | rotas respondem dentro de `slaMs` | `saude/saude.feature` |
| CRUD e regras de negócio | e-mail duplicado, estoque, carrinho único | `usuarios/`, `produtos/`, `carrinhos/` |
| Valores-limite e partição de equivalência | preço 0, -1, 1, 1.5, texto | `produtos/produtos-validacoes.feature` |
| Orientado a dados (JSON e CSV) | `Examples: \| read('dados/...') \|` | `produtos-validacoes`, `usuarios-filtros` |
| Contrato | `match each` com schemas e totais do carrinho | `contratos/contratos.feature` |
| Autorização por perfil | administrador 201, cliente 403 | `usuarios/usuarios-filtros.feature` |
| Segurança | token adulterado, de usuário excluído, injeção NoSQL, XSS | `seguranca/seguranca.feature` |
| Protocolo HTTP | JSON malformado, 405, DELETE idempotente, upsert | `http/protocolo.feature` |
| Assíncrono | `retry until` | `http/protocolo.feature` |
| Ponta a ponta | jornada de compra | `e2e/jornada-de-compra.feature` |

## Defeitos conhecidos

| Cenário | Defeito | Como reproduzir |
|---|---|---|
| Token JWT não expõe a senha do usuário | O ServeRest coloca a senha em texto puro no payload do JWT | `mvn test -Dkarate.options="--tags @defeito-conhecido"` |

## Executando com Docker

Sobe a API ServeRest, espera ela ficar saudável e roda a suíte dentro de um container (ambiente `docker`). Não exige Java nem Maven instalados.

```bash
docker compose --profile testes up --build --abort-on-container-exit --exit-code-from testes
docker compose --profile testes down
```

Os relatórios ficam em `target/karate-reports/karate-summary.html`. Para filtrar tags, defina `KARATE_OPTIONS` (ex.: `KARATE_OPTIONS="--tags @smoke"`).

## CI

- **GitHub Actions** (`.github/workflows/ci.yml`): disparo manual com escolha de ambiente (`local`, `des`, `hml`), tags e threads. Cada ambiente é um *Environment* do GitHub; em HML cadastre a variável `KARATE_BASE_URL` e os segredos `QA_ADMIN_EMAIL` e `QA_ADMIN_PASSWORD`.
- **Jenkins** (`Jenkinsfile`): parâmetros `AMBIENTE`, `TAGS` e `THREADS`; URL e administrador vêm das credenciais `qa-api-url-<ambiente>` e `qa-admin-<ambiente>`.

## Relatórios

Após a execução, abra `target/karate-reports/karate-summary.html`. Também são gerados JUnit XML e Cucumber JSON na mesma pasta, prontos para Jenkins, GitHub Actions, Allure ou Xray.

## Como adaptar para a sua API

1. Gere um projeto novo: `java scaffold/Scaffold.java projeto ../minha-api-tests --pacote com.empresa.qa --sem-exemplos`.
2. Ajuste `config/des.json` e preencha `.env.hml` (a partir do `.env.hml.example`).
3. Para cada recurso da API: `java scaffold/Scaffold.java modulo <recurso>`, ajuste os TODOs e remova o `@wip`.
4. Troque os geradores de `DataFactory` pelos payloads do seu domínio.

Leia também [docs/arquitetura.md](docs/arquitetura.md), [docs/estrategia-de-testes.md](docs/estrategia-de-testes.md) e [CONTRIBUTING.md](CONTRIBUTING.md).

## Licença

MIT.
