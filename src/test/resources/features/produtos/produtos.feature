@regression @produtos
Feature: Produtos (/produtos)

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')
    # Administrador criado para o cenário (rotas de escrita exigem perfil admin)
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: adm.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }
    * def token = sessao.token

  @smoke
  Scenario: Cadastrar produto como administrador
    * def corpo = karate.toJson(factory.produto(10))

    Given path 'produtos'
    And header Authorization = token
    And request corpo
    When method post
    Then status 201
    And match response.message == 'Cadastro realizado com sucesso'
    And match response._id == '#string'
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: response._id, token: token })

  Scenario: Cadastro sem token é recusado
    * def corpo = karate.toJson(factory.produto(1))

    Given path 'produtos'
    And request corpo
    When method post
    Then status 401

  Scenario: Usuário comum não pode cadastrar produto
    * def comum = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: comum.id })
    * def sessaoComum = call read('classpath:common/auth/login.feature') { email: '#(comum.usuario.email)', password: '#(comum.usuario.password)' }
    * def corpo = karate.toJson(factory.produto(1))

    Given path 'produtos'
    And header Authorization = sessaoComum.token
    And request corpo
    When method post
    Then status 403
    And match response.message == 'Rota exclusiva para administradores'

  Scenario: Não permite dois produtos com o mesmo nome
    * def criado = call read('classpath:common/produtos/criar-produto.feature') { token: '#(token)', quantidade: 5 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: criado.id, token: token })

    Given path 'produtos'
    And header Authorization = token
    And request criado.produto
    When method post
    Then status 400
    And match response.message == 'Já existe produto com esse nome'

  Scenario: Consultar produto por id retorna os dados cadastrados
    * def criado = call read('classpath:common/produtos/criar-produto.feature') { token: '#(token)', quantidade: 3 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: criado.id, token: token })

    Given path 'produtos', criado.id
    When method get
    Then status 200
    And match response == read('classpath:schemas/produto.json')
    And match response.nome == criado.produto.nome
    And match response.quantidade == 3

  Scenario: Consultar produto inexistente retorna 400
    Given path 'produtos', factory.id16()
    When method get
    Then status 400
    And match response.message == 'Produto não encontrado'

  Scenario: Alterar produto como administrador
    * def criado = call read('classpath:common/produtos/criar-produto.feature') { token: '#(token)', quantidade: 3 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: criado.id, token: token })
    * def alterado = karate.merge(criado.produto, { preco: 4242, quantidade: 9 })

    Given path 'produtos', criado.id
    And header Authorization = token
    And request alterado
    When method put
    Then status 200
    And match response.message == 'Registro alterado com sucesso'

    Given path 'produtos', criado.id
    When method get
    Then status 200
    And match response.preco == 4242
    And match response.quantidade == 9

  Scenario: Excluir produto como administrador
    * def criado = call read('classpath:common/produtos/criar-produto.feature') { token: '#(token)', quantidade: 1 }

    Given path 'produtos', criado.id
    And header Authorization = token
    When method delete
    Then status 200
    And match response.message == 'Registro excluído com sucesso'

    Given path 'produtos', criado.id
    When method get
    Then status 400

  Scenario: Listar produtos retorna a contagem e a lista
    Given path 'produtos'
    When method get
    Then status 200
    And match response.quantidade == '#number'
    And match response.produtos == '#array'
