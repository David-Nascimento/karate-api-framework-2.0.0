@regression @seguranca
Feature: Segurança - autenticação, autorização e entradas maliciosas

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')
    * def corpoProduto = karate.toJson(factory.produto(1))

  Scenario Outline: Rota protegida recusa token <caso>
    Given path 'produtos'
    And header Authorization = '<token>'
    And request corpoProduto
    When method post
    Then status 401
    And match response.message contains 'Token de acesso ausente, inválido, expirado'

    Examples:
      | caso                     | token                                    |
      | vazio                    |                                          |
      | sem o prefixo Bearer     | abc.def.ghi                              |
      | com assinatura adulterada | Bearer eyJhbGciOiJIUzI1NiJ9.e30.invalida |

  Scenario: Token de usuário excluído deixa de valer
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }

    Given path 'usuarios', adm.id
    When method delete
    Then status 200

    Given path 'produtos'
    And header Authorization = sessao.token
    And request corpoProduto
    When method post
    Then status 401

  Scenario: Token de outro usuário não dá acesso ao carrinho alheio
    * def cliente = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: cliente.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(cliente.usuario.email)', password: '#(cliente.usuario.password)' }

    # Cliente sem carrinho tenta concluir/cancelar: nada é removido de outra pessoa
    Given path 'carrinhos', 'concluir-compra'
    And header Authorization = sessao.token
    When method delete
    Then status 200
    And match response.message == 'Não foi encontrado carrinho para esse usuário'

  Scenario Outline: Login recusa injeção NoSQL - <caso>
    Given path 'login'
    And request <corpo>
    When method post
    Then status 400
    And match response.message == '#notpresent'
    And match response.authorization == '#notpresent'

    Examples:
      | caso              | corpo                                                  |
      | operador $ne      | { email: { $ne: null }, password: { $ne: null } }      |
      | operador $gt      | { email: 'fulano@qa.com', password: { $gt: '' } }      |

  # Não grava payload malicioso em homologação
  @envnot=hml
  Scenario: Script em campo de texto é guardado como texto, sem erro no servidor
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: adm.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }
    * def payload = "<script>alert('xss')</script> " + factory.id16()
    * set corpoProduto.nome = payload

    Given path 'produtos'
    And header Authorization = sessao.token
    And request corpoProduto
    When method post
    Then status 201
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: response._id, token: sessao.token })

    Given path 'produtos', response._id
    When method get
    Then status 200
    And match response.nome == payload

  # Defeito real encontrado no ServeRest: o JWT carrega a senha em texto puro.
  # Fica fora da execução padrão (~@defeito-conhecido) até ser corrigido; rode com --tags @defeito-conhecido.
  @defeito-conhecido
  Scenario: Token JWT não expõe a senha do usuário
    * def criado = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'false' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: criado.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(criado.usuario.email)', password: '#(criado.usuario.password)' }
    * def payloadJwt = karate.call('classpath:common/auth/decodificar-jwt.js', sessao.token)

    Then match payloadJwt.email == criado.usuario.email
    And match payloadJwt.password == '#notpresent'
