@regression @contrato
Feature: Contratos das respostas (schemas)

  # Os schemas ficam em schemas/ e são reaproveitados por todas as features.
  # As listas são filtradas pelo _id criado no cenário: em ambientes compartilhados
  # há dados de outras pessoas que não queremos validar (nem depender deles).

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: adm.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }

  Scenario: Cada usuário da listagem segue o contrato
    Given path 'usuarios'
    And param _id = adm.id
    When method get
    Then status 200
    And match response == read('classpath:schemas/lista.json')
    And match response.quantidade == 1
    And match each response.usuarios == read('classpath:schemas/usuario.json')

  Scenario: Cada produto da listagem segue o contrato
    * def produto = call read('classpath:common/produtos/criar-produto.feature') { token: '#(sessao.token)', quantidade: 4 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: produto.id, token: sessao.token })

    Given path 'produtos'
    And param _id = produto.id
    When method get
    Then status 200
    And match each response.produtos == read('classpath:schemas/produto.json')
    And match response.produtos[0] contains produto.produto

  Scenario: Carrinho segue o contrato e os totais batem com os itens
    * def produto = call read('classpath:common/produtos/criar-produto.feature') { token: '#(sessao.token)', quantidade: 10 }
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: produto.id, token: sessao.token })

    Given path 'carrinhos'
    And header Authorization = sessao.token
    And request { produtos: [ { idProduto: '#(produto.id)', quantidade: 3 } ] }
    When method post
    Then status 201
    * def idCarrinho = response._id
    * eval karate.appendTo('recursos', { caminho: 'carrinhos/cancelar-compra', id: null, token: sessao.token })

    Given path 'carrinhos', idCarrinho
    When method get
    Then status 200
    * def itemCarrinho = read('classpath:schemas/item-carrinho.json')
    And match response == read('classpath:schemas/carrinho.json')
    And match response.idUsuario == adm.id
    And match response.quantidadeTotal == 3
    And match response.precoTotal == produto.produto.preco * 3

  Scenario: Mensagens de erro seguem o contrato de mensagem
    Given path 'produtos', factory.id16()
    When method get
    Then status 400
    And match response == read('classpath:schemas/mensagem.json')
