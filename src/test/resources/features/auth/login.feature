@regression @auth
Feature: Autenticação (POST /login)

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')

  @smoke
  Scenario: Login com credenciais válidas retorna token Bearer
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'login'
    And request { email: '#(criado.usuario.email)', password: '#(criado.usuario.password)' }
    When method post
    Then status 200
    And match response.message == 'Login realizado com sucesso'
    And match response.authorization == '#regex ^Bearer .+'

  Scenario Outline: Login com credenciais inválidas é recusado - <caso>
    Given path 'login'
    And request { email: '<email>', password: '<senha>' }
    When method post
    Then status 401
    And match response.message == 'Email e/ou senha inválidos'

    Examples:
      | caso                 | email                      | senha     |
      | e-mail inexistente   | naoexiste.qa@qa.com.br     | Senha@123 |
      | senha incorreta      | fulano@qa.com.br           | errada    |

  Scenario: Login com e-mail em formato inválido retorna erro de validação
    Given path 'login'
    And request { email: 'isto-nao-e-email', password: 'Senha@123' }
    When method post
    Then status 400
    And match response.email == '#string'

  Scenario: Login sem senha retorna erro de validação
    Given path 'login'
    And request { email: 'fulano@qa.com.br' }
    When method post
    Then status 400
    And match response.password == '#string'
