package com.davidnascimento.qa.support;

import com.intuit.karate.http.HttpLogModifier;
import java.util.regex.Pattern;

/**
 * Mascara dados sensíveis nos logs e nos relatórios do Karate: o cabeçalho Authorization e os campos
 * "password" e "authorization" dos corpos JSON. Evita vazar credenciais em pipelines e artefatos de CI.
 */
public final class MascaraDeLogs implements HttpLogModifier {

    public static final MascaraDeLogs INSTANCE = new MascaraDeLogs();

    private static final String MASCARA = "***";
    private static final Pattern CAMPOS_SENSIVEIS =
            Pattern.compile("(\"(?:password|authorization)\"\\s*:\\s*\")[^\"]*(\")", Pattern.CASE_INSENSITIVE);

    private MascaraDeLogs() {
    }

    @Override
    public boolean enableForUri(String uri) {
        return true;
    }

    @Override
    public String uri(String uri) {
        return uri;
    }

    @Override
    public String header(String header, String value) {
        return "Authorization".equalsIgnoreCase(header) ? MASCARA : value;
    }

    @Override
    public String request(String uri, String request) {
        return mascarar(request);
    }

    @Override
    public String response(String uri, String response) {
        return mascarar(response);
    }

    private static String mascarar(String corpo) {
        if (corpo == null) {
            return null;
        }
        return CAMPOS_SENSIVEIS.matcher(corpo).replaceAll("$1" + MASCARA + "$2");
    }
}
