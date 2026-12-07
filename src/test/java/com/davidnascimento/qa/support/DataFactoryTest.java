package com.davidnascimento.qa.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Testes unitários do código de apoio: rodam sem rede e sem a API. */
class DataFactoryTest {

    @Test
    void usuarioTemTodosOsCamposObrigatorios() {
        Map<String, Object> usuario = DataFactory.usuario("true");

        assertEquals(Set.of("nome", "email", "password", "administrador"), usuario.keySet());
        assertEquals("true", usuario.get("administrador"));
        assertTrue(usuario.get("email").toString().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"));
    }

    @Test
    void administradorInvalidoLancaExcecao() {
        assertThrows(IllegalArgumentException.class, () -> DataFactory.usuario("talvez"));
    }

    @Test
    void emailsSaoUnicos() {
        Set<String> emails = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            emails.add(DataFactory.emailUnico());
        }
        assertEquals(2000, emails.size());
    }

    @Test
    void produtoRespeitaAsRegrasDaApi() {
        Map<String, Object> produto = DataFactory.produto(7);

        assertEquals(7, produto.get("quantidade"));
        assertTrue((Integer) produto.get("preco") >= 1);
        assertTrue(produto.get("nome").toString().length() > 0);
        assertTrue(produto.get("descricao").toString().length() > 0);
    }

    @Test
    void produtoComQuantidadeNegativaLancaExcecao() {
        assertThrows(IllegalArgumentException.class, () -> DataFactory.produto(-1));
    }

    @Test
    void id16TemOFormatoDaApi() {
        assertTrue(DataFactory.id16().matches("^[a-zA-Z0-9]{16}$"));
    }
}
