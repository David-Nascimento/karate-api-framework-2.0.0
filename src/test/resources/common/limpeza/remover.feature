@ignore
Feature: Remoção tolerante de um recurso de teste

  # Entrada: caminho (obrigatório), id e token (opcionais)
  # Sem asserção de status de propósito: a limpeza não pode reprovar o cenário.
  Scenario: Remover recurso
    * def id = karate.get('id', null)
    * def token = karate.get('token', '')
    * def alvo = baseUrl + '/' + caminho + (id ? '/' + id : '')
    Given url alvo
    And header Authorization = token
    When method delete
