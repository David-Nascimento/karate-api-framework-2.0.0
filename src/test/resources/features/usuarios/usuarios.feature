@regression @usuarios
Feature: Usuários (/usuarios)

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')

  @smoke
  Scenario: Cadastrar usuário com dados válidos
    * def corpo = karate.toJson(factory.usuario('false'))

    Given path 'usuarios'
    And request corpo
    When method post
    Then status 201
    And match response.message == 'Cadastro realizado com sucesso'
    And match response._id == '#string'
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: response._id })

  Scenario: Não permite cadastrar dois usuários com o mesmo e-mail
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'usuarios'
    And request criado.usuario
    When method post
    Then status 400
    And match response.message == 'Este email já está sendo usado'

  Scenario: Consultar usuário por id retorna os dados cadastrados
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'usuarios', criado.id
    When method get
    Then status 200
    And match response == read('classpath:schemas/usuario.json')
    And match response.email == criado.usuario.email
    And match response.administrador == 'true'

  Scenario: Consultar usuário inexistente retorna 400
    Given path 'usuarios', factory.id16()
    When method get
    Then status 400
    And match response.message == 'Usuário não encontrado'

  Scenario: Listar usuários retorna a contagem e a lista
    Given path 'usuarios'
    When method get
    Then status 200
    And match response.quantidade == '#number'
    And match response.usuarios == '#array'

  Scenario: Alterar dados de um usuário
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })
    * def alterado = karate.merge(criado.usuario, { nome: 'Nome Alterado QA' })

    Given path 'usuarios', criado.id
    And request alterado
    When method put
    Then status 200
    And match response.message == 'Registro alterado com sucesso'

    Given path 'usuarios', criado.id
    When method get
    Then status 200
    And match response.nome == 'Nome Alterado QA'

  Scenario: Excluir usuário
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }

    Given path 'usuarios', criado.id
    When method delete
    Then status 200
    And match response.message == 'Registro excluído com sucesso'

    Given path 'usuarios', criado.id
    When method get
    Then status 400

  Scenario Outline: Cadastro sem campo obrigatório é recusado - <campo>
    * def corpo = karate.toJson(factory.usuario('false'))
    * remove corpo.<campo>

    Given path 'usuarios'
    And request corpo
    When method post
    Then status 400
    And match response.<campo> == '#string'

    Examples:
      | campo         |
      | nome          |
      | email         |
      | password      |
      | administrador |
