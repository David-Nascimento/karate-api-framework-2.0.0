# {{NOME_PROJETO}}

Testes automatizados de API com [Karate](https://github.com/karatelabs/karate), gerados a partir do
[karate-api-framework](https://github.com/David-Nascimento/karate-api-framework).

## Primeiros passos

```bash
# 1. Configure a URL de DES em src/test/resources/config/des.json (ou KARATE_BASE_URL)
# 2. Para HML, copie .env.hml.example para .env.hml e preencha
mvn test -Dtest="DataFactoryTest,AmbienteTest"   # testes do código de apoio
mvn test -Pdes,smoke                              # smoke em DES
mvn test -Phml                                    # regressão em HML

# Gerar um novo recurso da API (feature, helper, schema e massa de dados)
java scaffold/Scaffold.java modulo pedidos
```

## Ambientes

| Ambiente | Arquivo | URL e credenciais |
|---|---|---|
| `des` (padrão) | `config/des.json` | no JSON, ou sobrescreva com variáveis |
| `hml` | `config/hml.json` | só por variáveis de ambiente (`.env.hml` ou segredos do CI) |
| `local` | `config/local.json` | API rodando na sua máquina |

Prioridade: `-DNOME=valor` > variável do sistema > `.env.<ambiente>` > `.env` > `config/<ambiente>.json`.
Veja `.env.example` para a lista de variáveis.
