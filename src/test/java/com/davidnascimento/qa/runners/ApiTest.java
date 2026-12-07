package com.davidnascimento.qa.runners;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import org.junit.jupiter.api.Test;

/**
 * Executa toda a suíte de features em paralelo.
 *
 * <p>Parâmetros (todos opcionais, via -D):
 * <ul>
 *   <li>{@code karate.env}: ambiente (arquivo em classpath:config/&lt;env&gt;.json). Padrão do pom: dev.</li>
 *   <li>{@code karate.threads}: número de threads. Padrão do pom: 2.</li>
 *   <li>{@code karate.options}: seleção de tags, ex.: {@code "--tags @smoke"}.</li>
 * </ul>
 */
class ApiTest {

    @Test
    void executarSuite() {
        int threads = Integer.getInteger("karate.threads", 2);

        Results resultados = Runner.path("classpath:features")
                .outputCucumberJson(true)
                .outputJunitXml(true)
                .parallel(threads);

        assertEquals(0, resultados.getFailCount(), resultados.getErrorMessages());
    }
}
