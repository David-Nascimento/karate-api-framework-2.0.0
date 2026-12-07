package com.davidnascimento.qa.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolve variáveis de configuração dos testes, na seguinte ordem de prioridade:
 *
 * <ol>
 *   <li>propriedade de sistema ({@code -DNOME=valor} na linha de comando do Maven);</li>
 *   <li>variável de ambiente do sistema operacional (CI, Docker, terminal);</li>
 *   <li>arquivo {@code .env.<ambiente>} na raiz do projeto (ex.: {@code .env.hml});</li>
 *   <li>arquivo {@code .env} na raiz do projeto;</li>
 *   <li>o valor padrão informado por quem chama (normalmente vindo de {@code config/<ambiente>.json}).</li>
 * </ol>
 *
 * <p>Os arquivos {@code .env*} são opcionais, ficam fora do Git e servem só para a máquina do QA.
 * No CI, use variáveis de ambiente e segredos do próprio servidor.
 */
public final class Ambiente {

    /** Identificador único desta execução da suíte, enviado no cabeçalho X-Execucao-Id. */
    public static final String ID_EXECUCAO = UUID.randomUUID().toString();

    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private Ambiente() {
    }

    /** Valor da variável, ou {@code padrao} se ela não estiver definida em nenhuma fonte. */
    public static String valor(String ambiente, String nome, Object padrao) {
        String valor = buscar(ambiente, nome, Path.of("."));
        if (valor != null) {
            return valor;
        }
        return padrao == null ? null : String.valueOf(padrao);
    }

    /** Valor da variável; falha com mensagem clara se ela não estiver definida. */
    public static String obrigatorio(String ambiente, String nome) {
        String valor = buscar(ambiente, nome, Path.of("."));
        if (valor == null) {
            throw new IllegalStateException(
                    "Variável obrigatória '" + nome + "' não definida para o ambiente '" + ambiente + "'. "
                            + "Defina-a como variável de ambiente, com -D" + nome + "=... ou no arquivo .env." + ambiente
                            + " (veja .env.example).");
        }
        return valor;
    }

    /** Indica se a variável foi definida em alguma fonte (sem considerar padrões). */
    public static boolean definido(String ambiente, String nome) {
        return buscar(ambiente, nome, Path.of(".")) != null;
    }

    static String buscar(String ambiente, String nome, Path raiz) {
        String valor = System.getProperty(nome);
        if (vazio(valor)) {
            valor = System.getenv(nome);
        }
        if (vazio(valor) && ambiente != null) {
            valor = arquivo(raiz.resolve(".env." + ambiente)).get(nome);
        }
        if (vazio(valor)) {
            valor = arquivo(raiz.resolve(".env")).get(nome);
        }
        return vazio(valor) ? null : valor.trim();
    }

    private static Map<String, String> arquivo(Path caminho) {
        return CACHE.computeIfAbsent(caminho.toAbsolutePath().normalize().toString(), chave -> {
            if (!Files.isRegularFile(caminho)) {
                return Collections.emptyMap();
            }
            try {
                return interpretar(Files.readAllLines(caminho, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException("Não foi possível ler " + caminho, e);
            }
        });
    }

    /** Interpreta linhas no formato {@code NOME=valor}; ignora comentários (#) e linhas em branco. */
    static Map<String, String> interpretar(List<String> linhas) {
        Map<String, String> variaveis = new LinkedHashMap<>();
        for (String bruta : linhas) {
            String linha = bruta.strip();
            if (linha.isEmpty() || linha.startsWith("#")) {
                continue;
            }
            if (linha.startsWith("export ")) {
                linha = linha.substring("export ".length()).strip();
            }
            int igual = linha.indexOf('=');
            if (igual <= 0) {
                continue;
            }
            String nome = linha.substring(0, igual).strip();
            String valor = linha.substring(igual + 1).strip();
            if (valor.length() >= 2
                    && ((valor.startsWith("\"") && valor.endsWith("\"")) || (valor.startsWith("'") && valor.endsWith("'")))) {
                valor = valor.substring(1, valor.length() - 1);
            }
            variaveis.put(nome, valor);
        }
        return variaveis;
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
