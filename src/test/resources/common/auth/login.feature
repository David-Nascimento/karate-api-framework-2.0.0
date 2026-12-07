@ignore
Feature: Login (helper reutilizável)

  # Entrada : email, password
  # Saída   : token (valor completo do cabeçalho: "Bearer ...")
  Scenario: Autenticar e obter token
    Given url baseUrl
    And path 'login'
    And request { email: '#(email)', password: '#(password)' }
    When method post
    Then status 200
    * def token = response.authorization
