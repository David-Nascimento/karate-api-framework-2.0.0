package com.davidnascimento.qa.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Testes unitários da resolução de variáveis: rodam sem rede e sem a API. */
class AmbienteTest {

    @TempDir
    Path raiz;

    @Test
    void interpretaFormatoDotEnv() {
        Map<String, String> vars = Ambiente.interpretar(List.of(
                "# comentário",
                "",
                "KARATE_BASE_URL=https://api.exemplo.com",
                "export QA_ADMIN_EMAIL = admin@qa.com.br ",
                "QA_ADMIN_PASSWORD=\"com espaço\"",
                "SEM_IGUAL",
                "=sem-nome"));

        assertEquals(3, vars.size());
        assertEquals("https://api.exemplo.com", vars.get("KARATE_BASE_URL"));
        assertEquals("admin@qa.com.br", vars.get("QA_ADMIN_EMAIL"));
        assertEquals("com espaço", vars.get("QA_ADMIN_PASSWORD"));
    }

    @Test
    void arquivoDoAmbienteTemPrioridadeSobreODotEnvGeral() throws IOException {
        Files.writeString(raiz.resolve(".env"), "QA_TESTE_URL=geral\nQA_TESTE_SO_GERAL=sim\n");
        Files.writeString(raiz.resolve(".env.hml"), "QA_TESTE_URL=hml\n");

        assertEquals("hml", Ambiente.buscar("hml", "QA_TESTE_URL", raiz));
        assertEquals("geral", Ambiente.buscar("des", "QA_TESTE_URL", raiz));
        assertEquals("sim", Ambiente.buscar("hml", "QA_TESTE_SO_GERAL", raiz));
        assertNull(Ambiente.buscar("hml", "QA_TESTE_INEXISTENTE", raiz));
    }

    @Test
    void propriedadeDeSistemaTemPrioridadeSobreArquivos() throws IOException {
        Files.writeString(raiz.resolve(".env.des"), "QA_TESTE_PRIORIDADE=arquivo\n");
        System.setProperty("QA_TESTE_PRIORIDADE", "linha-de-comando");
        try {
            assertEquals("linha-de-comando", Ambiente.buscar("des", "QA_TESTE_PRIORIDADE", raiz));
        } finally {
            System.clearProperty("QA_TESTE_PRIORIDADE");
        }
    }

    @Test
    void valorUsaOPadraoQuandoNadaEstaDefinido() {
        assertEquals("30000", Ambiente.valor("des", "QA_TESTE_NUNCA_DEFINIDA", 30000));
    }

    @Test
    void obrigatorioSemValorExplicaComoConfigurar() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> Ambiente.obrigatorio("hml", "QA_TESTE_NUNCA_DEFINIDA"));

        assertTrue(erro.getMessage().contains("QA_TESTE_NUNCA_DEFINIDA"));
        assertTrue(erro.getMessage().contains(".env.hml"));
    }
}
