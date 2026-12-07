package com.davidnascimento.qa.support;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Fábrica de dados de teste, chamada pelas features via
 * {@code Java.type('com.davidnascimento.qa.support.DataFactory')} (exposta como {@code factory}).
 *
 * <p>Todos os valores são únicos e independentes: nada de dados fixos que colidem entre execuções
 * ou entre threads paralelas.
 */
public final class DataFactory {

    private static final String[] NOMES = {"Ana", "Bruno", "Carla", "Diego", "Elisa", "Fábio", "Gabriela", "Henrique"};
    private static final String[] SOBRENOMES = {"Silva", "Souza", "Oliveira", "Lima", "Pereira", "Costa", "Rocha"};
    private static final String[] ITENS = {"Teclado", "Mouse", "Monitor", "Headset", "Webcam", "Cadeira", "Notebook"};
    private static final String ALFANUMERICOS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private DataFactory() {
    }

    /**
     * Usuário válido para POST /usuarios.
     *
     * @param administrador "true" ou "false" (a API espera texto, não booleano)
     */
    public static Map<String, Object> usuario(String administrador) {
        if (!"true".equals(administrador) && !"false".equals(administrador)) {
            throw new IllegalArgumentException("administrador deve ser \"true\" ou \"false\", recebido: " + administrador);
        }
        Map<String, Object> usuario = new LinkedHashMap<>();
        usuario.put("nome", escolher(NOMES) + " " + escolher(SOBRENOMES));
        usuario.put("email", emailUnico());
        usuario.put("password", "Senha@" + sufixo(6));
        usuario.put("administrador", administrador);
        return usuario;
    }

    /**
     * Produto válido para POST /produtos (nome único, preço inteiro maior que zero).
     *
     * @param quantidade estoque inicial (0 ou mais)
     */
    public static Map<String, Object> produto(int quantidade) {
        if (quantidade < 0) {
            throw new IllegalArgumentException("quantidade não pode ser negativa: " + quantidade);
        }
        Map<String, Object> produto = new LinkedHashMap<>();
        produto.put("nome", escolher(ITENS) + " " + sufixo(10));
        produto.put("preco", ThreadLocalRandom.current().nextInt(10, 2001));
        produto.put("descricao", "Produto de teste automatizado " + sufixo(4));
        produto.put("quantidade", quantidade);
        return produto;
    }

    /** E-mail válido e único, no domínio de testes. */
    public static String emailUnico() {
        return "qa." + sufixo(12).toLowerCase() + "@qa.com.br";
    }

    /** Identificador no formato da API (16 caracteres alfanuméricos) que não existe no sistema. */
    public static String id16() {
        return sufixo(16);
    }

    private static String escolher(String[] opcoes) {
        return opcoes[ThreadLocalRandom.current().nextInt(opcoes.length)];
    }

    private static String sufixo(int tamanho) {
        if (tamanho <= 12) {
            return UUID.randomUUID().toString().replace("-", "").substring(0, tamanho);
        }
        StringBuilder texto = new StringBuilder(tamanho);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < tamanho; i++) {
            texto.append(ALFANUMERICOS.charAt(random.nextInt(ALFANUMERICOS.length())));
        }
        return texto.toString();
    }
}
