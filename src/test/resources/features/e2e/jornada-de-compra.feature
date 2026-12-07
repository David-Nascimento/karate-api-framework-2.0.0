@e2e
Feature: Jornada completa de compra

  Scenario: Administrador cadastra produto e cliente conclui a compra
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')

    # 1. Administrador se cadastra, autentica e publica um produto
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: adm.id })
    * def sessaoAdm = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }
    * def produto = call read('classpath:common/produtos/criar-produto.feature') { token: '#(sessaoAdm.token)', quantidade: 10 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: produto.id, token: sessaoAdm.token })

    # 2. Cliente se cadastra e autentica
    * def cliente = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: cliente.id })
    * def sessaoCliente = call read('classpath:common/auth/login.feature') { email: '#(cliente.usuario.email)', password: '#(cliente.usuario.password)' }

    # 3. Cliente monta o carrinho
    Given path 'carrinhos'
    And header Authorization = sessaoCliente.token
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 3 } ] }
    When method post
    Then status 201
    * eval karate.appendTo('recursos', { caminho: 'carrinhos/cancelar-compra', id: null, token: sessaoCliente.token })

    # 4. O estoque reflete a reserva
    Given path 'produtos', produto.id
    When method get
    Then status 200
    And match response.quantidade == 7

    # 5. Cliente conclui a compra
    Given path 'carrinhos', 'concluir-compra'
    And header Authorization = sessaoCliente.token
    When method delete
    Then status 200
    And match response.message == 'Registro excluído com sucesso'

    # 6. A compra concluída não devolve o estoque
    Given path 'produtos', produto.id
    When method get
    Then status 200
    And match response.quantidade == 7
