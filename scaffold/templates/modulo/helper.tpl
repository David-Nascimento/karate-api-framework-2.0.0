@ignore
Feature: Criar {{NOME}} (helper reutilizável)

  # Gerado por: java scaffold/Scaffold.java modulo {{NOME}}
  # Entrada : corpo (opcional; padrão: dados/{{NOME}}-valido.json)
  # Saída   : corpo (enviado) e id (gerado pela API)
  Scenario: Cadastrar {{NOME}} válido
    # TODO: troque o JSON fixo por um método da DataFactory para gerar dados únicos (ex.: factory.{{CAMEL}}())
    * def corpo = karate.get('corpo', read('classpath:dados/{{NOME}}-valido.json'))
    Given url baseUrl
    And path '{{ROTA}}'
    And request corpo
    When method post
    Then status 201
    # TODO: ajuste para o campo de id que a API devolve
    * def id = response.{{CAMPO_ID}}
