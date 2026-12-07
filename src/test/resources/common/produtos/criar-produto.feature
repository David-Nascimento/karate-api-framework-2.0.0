@ignore
Feature: Criar produto (helper reutilizável)

  # Entrada : token (de administrador), quantidade (estoque inicial)
  # Saída   : produto (corpo enviado) e id (_id gerado)
  Scenario: Cadastrar produto válido
    * def produto = karate.toJson(factory.produto(quantidade))
    Given url baseUrl
    And path 'produtos'
    And header Authorization = token
    And request produto
    When method post
    Then status 201
    * def id = response._id
