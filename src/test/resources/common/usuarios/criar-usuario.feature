@ignore
Feature: Criar usuário (helper reutilizável)

  # Entrada : administrador ('true' | 'false')
  # Saída   : usuario (corpo enviado, com senha em texto) e id (_id gerado)
  Scenario: Cadastrar usuário válido
    * def usuario = karate.toJson(factory.usuario(administrador))
    Given url baseUrl
    And path 'usuarios'
    And request usuario
    When method post
    Then status 201
    * def id = response._id
