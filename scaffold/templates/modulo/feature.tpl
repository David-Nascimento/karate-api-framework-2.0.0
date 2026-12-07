# Gerado por: java scaffold/Scaffold.java modulo {{NOME}}
# Remova a tag @wip quando os cenários estiverem ajustados à API: com ela, a feature fica fora das execuções.
@wip @regression @{{NOME}}
Feature: {{TITULO}} (/{{ROTA}})

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')
    # TODO: se a rota exigir autenticação, obtenha o token aqui (veja features/produtos/produtos.feature)

  @smoke
  Scenario: Cadastrar {{NOME}} com dados válidos
    * def criado = call read('classpath:common/{{NOME}}/criar.feature')
    * eval karate.appendTo('recursos', { caminho: '{{ROTA}}', id: criado.id })
    And match criado.id == '#string'

  Scenario: Consultar {{NOME}} por id segue o contrato
    * def criado = call read('classpath:common/{{NOME}}/criar.feature')
    * eval karate.appendTo('recursos', { caminho: '{{ROTA}}', id: criado.id })

    Given path '{{ROTA}}', criado.id
    When method get
    Then status 200
    And match response == read('classpath:schemas/{{NOME}}.json')
    And assert responseTime < slaMs

  Scenario: Consultar {{NOME}} inexistente
    Given path '{{ROTA}}', factory.id16()
    When method get
    # TODO: ajuste para o status que a API devolve (404 é o mais comum)
    Then status 404

  Scenario Outline: Cadastro recusado - <caso>
    * def corpo = read('classpath:dados/{{NOME}}-valido.json')
    * set corpo.<campo> = valor

    Given path '{{ROTA}}'
    And request corpo
    When method post
    Then status 400

    Examples:
      | read('classpath:dados/{{NOME}}-invalidos.json') |

  Scenario: Excluir {{NOME}}
    * def criado = call read('classpath:common/{{NOME}}/criar.feature')

    Given path '{{ROTA}}', criado.id
    When method delete
    Then status 200

    Given path '{{ROTA}}', criado.id
    When method get
    Then status 404
