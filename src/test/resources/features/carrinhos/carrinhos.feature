@regression @carrinhos
Feature: Carrinhos (/carrinhos)

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')
    # Administrador + produto com estoque
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: adm.id })
    * def sessaoAdm = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }
    * def produto = call read('classpath:common/produtos/criar-produto.feature') { token: '#(sessaoAdm.token)', quantidade: 20 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: produto.id, token: sessaoAdm.token })
    # Cliente comum
    * def cliente = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: cliente.id })
    * def sessaoCliente = call read('classpath:common/auth/login.feature') { email: '#(cliente.usuario.email)', password: '#(cliente.usuario.password)' }
    * def tokenCliente = sessaoCliente.token

  @smoke
  Scenario: Cliente cria carrinho com produto em estoque
    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 2 } ] }
    When method post
    Then status 201
    And match response.message == 'Cadastro realizado com sucesso'
    And match response._id == '#string'
    # Cancelar o carrinho devolve o estoque e libera a exclusão do usuário
    * eval karate.appendTo('recursos', { caminho: 'carrinhos/cancelar-compra', id: null, token: tokenCliente })

  Scenario: Criar carrinho sem token é recusado
    Given path 'carrinhos'
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 1 } ] }
    When method post
    Then status 401

  Scenario: Não permite mais de um carrinho por usuário
    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 1 } ] }
    When method post
    Then status 201
    * eval karate.appendTo('recursos', { caminho: 'carrinhos/cancelar-compra', id: null, token: tokenCliente })

    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 1 } ] }
    When method post
    Then status 400
    And match response.message == 'Não é permitido ter mais de 1 carrinho'

  Scenario: Produto inexistente não pode ser adicionado ao carrinho
    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(factory.id16())', quantidade: 1 } ] }
    When method post
    Then status 400
    And match response.message == 'Produto não encontrado'

  Scenario: Quantidade acima do estoque é recusada
    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 9999 } ] }
    When method post
    Then status 400
    And match response.message == 'Produto não possui quantidade suficiente'

  Scenario: Concluir compra remove o carrinho
    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 1 } ] }
    When method post
    Then status 201

    Given path 'carrinhos', 'concluir-compra'
    And header Authorization = tokenCliente
    When method delete
    Then status 200
    And match response.message == 'Registro excluído com sucesso'

  Scenario: Cancelar compra devolve o estoque do produto
    Given path 'carrinhos'
    And header Authorization = tokenCliente
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 5 } ] }
    When method post
    Then status 201

    Given path 'produtos', produto.id
    When method get
    Then status 200
    And match response.quantidade == 15

    Given path 'carrinhos', 'cancelar-compra'
    And header Authorization = tokenCliente
    When method delete
    Then status 200

    Given path 'produtos', produto.id
    When method get
    Then status 200
    And match response.quantidade == 20
