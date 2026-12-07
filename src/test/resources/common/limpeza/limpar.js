/**
 * Hook afterScenario: remove tudo que o cenário criou, em ordem inversa à criação
 * (carrinho -> produto -> usuário), para respeitar as dependências da API.
 *
 * A limpeza é tolerante: uma falha aqui nunca derruba o cenário.
 * Uso na Background: * configure afterScenario = read('classpath:common/limpeza/limpar.js')
 * Registro de recurso: * eval karate.appendTo('recursos', { caminho: 'usuarios', id: id, token: '' })
 */
function fn() {
  var recursos = karate.get('recursos') || [];
  for (var i = recursos.length - 1; i >= 0; i--) {
    try {
      karate.call('classpath:common/limpeza/remover.feature', recursos[i]);
    } catch (e) {
      karate.log('Limpeza ignorada para', recursos[i].caminho, ':', e);
    }
  }
}
