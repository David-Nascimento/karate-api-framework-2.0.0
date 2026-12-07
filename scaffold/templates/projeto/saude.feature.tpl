@smoke @saude
Feature: Saúde da API (somente leitura, seguro para qualquer ambiente)

  Background:
    * url baseUrl

  Scenario: Rota de saúde responde dentro do SLA do ambiente
    Given path '{{ROTA_SAUDE}}'
    When method get
    Then status 200
    And assert responseTime < slaMs

  @credenciais
  Scenario: Usuário de testes do ambiente consegue autenticar
    * if (!credenciais.email) karate.abort()
    # TODO: ajuste para a rota e o corpo de login da sua API
    Given path 'login'
    And request { email: '#(credenciais.email)', password: '#(credenciais.senha)' }
    When method post
    Then status 200
