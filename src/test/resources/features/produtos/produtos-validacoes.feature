@regression @produtos @validacao
Feature: Produtos - regras de validação (valores-limite e partição de equivalência)

  Background:
    * url baseUrl
    * def recursos = []
    * configure afterScenario = read('classpath:common/limpeza/limpar.js')
    * def adm = call read('classpath:common/usuarios/criar-usuario.feature') { administrador: 'true' }
    * eval karate.appendTo('recursos', { caminho: 'usuarios', id: adm.id })
    * def sessao = call read('classpath:common/auth/login.feature') { email: '#(adm.usuario.email)', password: '#(adm.usuario.password)' }

  # Massa de dados em arquivo JSON (mantém o tipo: número é número, texto é texto).
  # Para incluir um caso novo, basta acrescentar uma linha em dados/produtos-invalidos.json.
  Scenario Outline: Cadastro recusado - <caso>
    * def corpo = karate.toJson(factory.produto(1))
    * set corpo.<campo> = valor

    Given path 'produtos'
    And header Authorization = sessao.token
    And request corpo
    When method post
    Then status 400
    And match response.<campo> == mensagem

    Examples:
      | read('classpath:dados/produtos-invalidos.json') |

  Scenario Outline: Cadastro aceito no limite válido - <caso>
    * def corpo = karate.toJson(factory.produto(1))
    * set corpo.preco = <preco>
    * set corpo.quantidade = <quantidade>

    Given path 'produtos'
    And header Authorization = sessao.token
    And request corpo
    When method post
    Then status 201
    * eval karate.appendTo('recursos', { caminho: 'produtos', id: response._id, token: sessao.token })

    Examples:
      | caso                      | preco | quantidade |
      | menor preço válido (1)    | 1     | 1          |
      | estoque zerado (0)        | 10    | 0          |

  Scenario: Campo não previsto no contrato é recusado
    * def corpo = karate.merge(karate.toJson(factory.produto(1)), { desconto: 50 })

    Given path 'produtos'
    And header Authorization = sessao.token
    And request corpo
    When method post
    Then status 400
    And match response.desconto == 'desconto não é permitido'

  Scenario: Vários erros de validação são devolvidos de uma vez
    Given path 'produtos'
    And header Authorization = sessao.token
    And request {}
    When method post
    Then status 400
    And match response contains { nome: '#string', preco: '#string', descricao: '#string', quantidade: '#string' }
