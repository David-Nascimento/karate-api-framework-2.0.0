@regression @http
Feature: Comportamento HTTP (métodos, rotas, corpo malformado, idempotência, retry)

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')

  Scenario: Corpo JSON malformado é recusado com 400 (e não 500)
    Given path 'login'
    And header Content-Type = 'application/json'
    And request '{"email": "qa@qa.com.br",'
    When method post
    Then status 400

  Scenario Outline: <metodo> em <rota> não é suportado
    Given path '<rota>'
    When method <metodo>
    Then status 405
    And match response.message contains 'Não é possível realizar <metodo>'

    Examples:
      | metodo | rota             |
      | PATCH  | usuarios         |
      | GET    | rota-inexistente |

  Scenario: DELETE é idempotente: repetir não gera erro nem efeito colateral
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }

    Given path 'usuarios', criado.id
    When method delete
    Then status 200
    And match response.message == 'Registro excluído com sucesso'

    Given path 'usuarios', criado.id
    When method delete
    Then status 200
    And match response.message == 'Nenhum registro excluído'

  Scenario: PUT em id inexistente cria o registro (upsert)
    * def novo = karate.toJson(factory.usuario('false'))

    Given path 'usuarios', factory.id16()
    And request novo
    When method put
    Then status 201
    And match response.message == 'Cadastro realizado com sucesso'
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: response._id })

  Scenario: GET repetido devolve o mesmo recurso (leitura estável)
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'usuarios', criado.id
    When method get
    Then status 200
    * def primeira = response

    Given path 'usuarios', criado.id
    When method get
    Then status 200
    And match response == primeira

  Scenario: Aguardar uma condição com retry until (consistência eventual)
    # Útil quando a API processa algo de forma assíncrona: repete a chamada até a condição ser
    # verdadeira, no máximo retry.count vezes (config/<ambiente>.json).
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'usuarios'
    And param email = criado.usuario.email
    And retry until responseStatus == 200 && response.quantidade == 1
    When method get
    Then match response.usuarios[0]._id == criado.id
