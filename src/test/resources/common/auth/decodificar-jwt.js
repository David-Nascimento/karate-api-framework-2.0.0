/**
 * Decodifica o payload de um JWT (sem validar a assinatura) e devolve como JSON.
 * Uso: * def payload = karate.call('classpath:common/auth/decodificar-jwt.js', token)
 * Aceita o token com ou sem o prefixo "Bearer ".
 */
function fn(token) {
  var jwt = ('' + token).replace(/^Bearer\s+/, '');
  var partes = jwt.split('.');
  if (partes.length !== 3) {
    karate.fail('Token não está no formato JWT: ' + partes.length + ' partes');
  }
  var Base64 = Java.type('java.util.Base64');
  var JString = Java.type('java.lang.String');
  var bytes = Base64.getUrlDecoder().decode(partes[1]);
  return karate.fromString(new JString(bytes, 'UTF-8'));
}
