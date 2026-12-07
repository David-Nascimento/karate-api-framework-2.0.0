/**
 * Cabeçalhos enviados em toda requisição (configurado em karate-config.js).
 * - X-Correlation-Id: único por requisição; procure por ele nos logs da API para depurar uma falha.
 * - X-Execucao-Id   : único por execução da suíte; agrupa tudo que um job de CI enviou.
 * Cabeçalhos definidos no cenário (ex.: Authorization) são somados a estes.
 */
function fn() {
  return {
    'X-Correlation-Id': java.util.UUID.randomUUID() + '',
    'X-Execucao-Id': karate.get('idExecucao'),
    'X-Ambiente-Teste': karate.get('env')
  };
}
