/**
 * Configuração global do Karate: executada antes de cada cenário.
 *
 * Ambiente: -Dkarate.env=des | hml | local | docker  (padrão: des)
 *
 * De onde vem cada valor (o primeiro que existir vence):
 *   1. -DNOME=valor na linha de comando
 *   2. variável de ambiente do sistema (CI, Docker, terminal)
 *   3. arquivo .env.<ambiente> na raiz do projeto (ex.: .env.hml)  -> fora do Git
 *   4. arquivo .env na raiz do projeto                              -> fora do Git
 *   5. config/<ambiente>.json                                       -> no Git, sem segredos
 *
 * Variáveis reconhecidas (lista completa em .env.example):
 *   KARATE_BASE_URL, KARATE_SLA_MS, KARATE_CONNECT_TIMEOUT, KARATE_READ_TIMEOUT,
 *   KARATE_SSL_INSECURE, KARATE_PROXY, QA_ADMIN_EMAIL, QA_ADMIN_PASSWORD
 */
function fn() {
  var env = karate.env || 'des';
  var Ambiente = Java.type('com.davidnascimento.qa.support.Ambiente');

  var cfg;
  try {
    cfg = karate.read('classpath:config/' + env + '.json');
  } catch (e) {
    throw 'Ambiente "' + env + '" não existe: crie src/test/resources/config/' + env + '.json '
        + '(ambientes disponíveis: des, hml, local, docker).';
  }

  var v = function (nome, padrao) { return Ambiente.valor(env, nome, padrao); };

  var baseUrl = v('KARATE_BASE_URL', cfg.baseUrl);
  if (!baseUrl) {
    baseUrl = Ambiente.obrigatorio(env, 'KARATE_BASE_URL'); // falha com instrução de como configurar
  }

  var credenciais = { email: v('QA_ADMIN_EMAIL', null), senha: v('QA_ADMIN_PASSWORD', null) };
  if (cfg.credenciaisObrigatorias) {
    credenciais.email = Ambiente.obrigatorio(env, 'QA_ADMIN_EMAIL');
    credenciais.senha = Ambiente.obrigatorio(env, 'QA_ADMIN_PASSWORD');
  }

  karate.configure('connectTimeout', parseInt(v('KARATE_CONNECT_TIMEOUT', cfg.connectTimeout)));
  karate.configure('readTimeout', parseInt(v('KARATE_READ_TIMEOUT', cfg.readTimeout)));
  karate.configure('retry', cfg.retry);
  if (cfg.sslInsecure || v('KARATE_SSL_INSECURE', 'false') == 'true') {
    karate.configure('ssl', true); // aceita certificado autoassinado (comum em HML)
  }
  var proxy = v('KARATE_PROXY', null);
  if (proxy) {
    karate.configure('proxy', proxy);
  }
  // Cabeçalhos de rastreabilidade em toda requisição (X-Correlation-Id, X-Execucao-Id)
  karate.configure('headers', read('classpath:common/http/cabecalhos.js'));
  // Esconde Authorization e senhas nos logs e relatórios
  karate.configure('logModifier', Java.type('com.davidnascimento.qa.support.MascaraDeLogs').INSTANCE);

  return {
    env: env,
    baseUrl: baseUrl,
    slaMs: parseInt(v('KARATE_SLA_MS', cfg.slaMs)),
    credenciais: credenciais,
    idExecucao: Ambiente.ID_EXECUCAO,
    // Fábrica de dados (Java): factory.usuario('true'), factory.produto(10)...
    factory: Java.type('com.davidnascimento.qa.support.DataFactory')
  };
}
