@smoke @saude
Feature: Saúde da API (somente leitura, seguro para qualquer ambiente)

  # Primeira suíte a rodar depois de um deploy: não cria nem apaga dados.
  #   mvn test -Phml -Dkarate.options="--tags @saude"

  Background:
    * url baseUrl

  Scenario Outline: Rota <rota> responde dentro do SLA do ambiente
    Given path '<rota>'
    When method get
    Then status 200
    And match header Content-Type contains 'application/json'
    And match response == read('classpath:schemas/lista.json')
    And assert responseTime < slaMs
    * karate.log('<rota> respondeu em', responseTime, 'ms (SLA:', slaMs, 'ms)')

    Examples:
      | rota      |
      | usuarios  |
      | produtos  |
      | carrinhos |

  Scenario: Respostas trazem os cabeçalhos de segurança básicos
    Given path 'usuarios'
    When method get
    Then status 200
    And match responseHeaders['x-content-type-options'][0] == 'nosniff'
    And match responseHeaders['x-frame-options'][0] == '#present'

  @credenciais
  Scenario: Usuário administrador do ambiente consegue autenticar
    # Credenciais vêm de QA_ADMIN_EMAIL / QA_ADMIN_PASSWORD (obrigatórias em HML, opcionais nos demais)
    * if (!credenciais.email) karate.abort()
    Given path 'login'
    And request { email: '#(credenciais.email)', password: '#(credenciais.senha)' }
    When method post
    Then status 200
    And match response.authorization == '#regex ^Bearer .+'
