@regression @usuarios
Feature: Usuários - filtros de consulta e permissões por perfil

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')

  Scenario: Filtrar por e-mail retorna exatamente o usuário cadastrado
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'usuarios'
    And param email = criado.usuario.email
    When method get
    Then status 200
    And match response.quantidade == 1
    And match response.usuarios[0]._id == criado.id

  Scenario: Filtros combinados aplicam todas as condições
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })

    Given path 'usuarios'
    And params { email: '#(criado.usuario.email)', administrador: 'true' }
    When method get
    Then status 200
    And match each response.usuarios contains { email: '#(criado.usuario.email)', administrador: 'true' }

    Given path 'usuarios'
    And params { email: '#(criado.usuario.email)', administrador: 'false' }
    When method get
    Then status 200
    And match response == { quantidade: 0, usuarios: [] }

  # Massa de dados em CSV: cada linha vira uma execução do cenário.
  Scenario Outline: Perfil <perfil> recebe <statusCadastroProduto> ao cadastrar produto
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: '#(administrador)' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(criado.usuario.email)', password: '#(criado.usuario.password)' }

    Given path 'produtos'
    And header Authorization = sessao.token
    And request karate.toJson(factory.produto(1))
    When method post
    * def esperado = parseInt(statusCadastroProduto)
    Then match responseStatus == esperado
    * if (responseStatus == 201) karate.appendTo('recursos', { caminho: 'produtos', id: response._id, token: sessao.token })

    Examples:
      | read('classpath:dados/perfis-usuario.csv') |
