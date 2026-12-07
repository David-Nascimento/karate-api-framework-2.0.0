import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Scaffold do karate-api-framework. Só precisa do Java 17+ (sem Maven, sem dependências).
 * Rode SEMPRE a partir da raiz do projeto:
 *
 * <pre>
 *   java scaffold/Scaffold.java modulo   pedidos [--rota pedidos] [--id _id]
 *   java scaffold/Scaffold.java ambiente stg --url https://stg.api.empresa.com.br
 *   java scaffold/Scaffold.java projeto  ../pedidos-api-tests --pacote com.empresa.qa
 *                                        [--nome "Pedidos API"] [--url https://des.api...]
 *                                        [--sem-exemplos] [--rota-saude health]
 * </pre>
 *
 * No Windows (PowerShell/CMD) o comando é o mesmo: java scaffold\Scaffold.java modulo pedidos
 */
public class Scaffold {

    private static final Path RAIZ = Path.of("").toAbsolutePath();
    private static final Path RECURSOS = RAIZ.resolve("src/test/resources");
    private static final Path TEMPLATES = RAIZ.resolve("scaffold/templates");


    private static final Pattern NOME_VALIDO = Pattern.compile("^[a-z][a-z0-9]*(-[a-z0-9]+)*$");
    private static final Pattern PACOTE_VALIDO = Pattern.compile("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$");

    /** Pastas e arquivos que nunca são copiados para um projeto novo. */
    private static final Set<String> IGNORADOS = Set.of("target", ".git", ".idea", ".vscode", "node_modules", ".DS_Store");

    /** Extensões tratadas como texto (onde pacote e nomes são substituídos). */
    private static final Set<String> TEXTO = Set.of(
            "java", "js", "feature", "json", "xml", "yml", "yaml", "md", "txt", "csv", "properties", "example", "tpl");

    public static void main(String[] args) {
        if (args.length == 0 || args[0].equals("-h") || args[0].equals("--help") || args[0].equals("ajuda")) {
            ajuda();
            return;
        }
        try {
            verificarRaiz();
            Map<String, String> opcoes = opcoes(args);
            switch (args[0]) {
                case "modulo" -> modulo(posicional(args, "nome do módulo (ex.: pedidos)"), opcoes);
                case "ambiente" -> ambiente(posicional(args, "nome do ambiente (ex.: stg)"), opcoes);
                case "projeto" -> projeto(posicional(args, "pasta de destino (ex.: ../pedidos-api-tests)"), opcoes);
                default -> throw new ErroDeUso("Comando desconhecido: " + args[0]);
            }
        } catch (ErroDeUso e) {
            System.err.println("ERRO: " + e.getMessage());
            System.err.println("Use: java scaffold/Scaffold.java --help");
            System.exit(2);
        }
    }

    // ------------------------------------------------------------------ modulo

    /** Cria feature, helper, schema e massa de dados para um novo recurso da API. */
    static void modulo(String nome, Map<String, String> opcoes) {
        validarNome(nome);
        String rota = opcoes.getOrDefault("rota", nome).replaceAll("^/+", "");
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("NOME", nome);
        vars.put("ROTA", rota);
        vars.put("TITULO", titulo(nome));
        vars.put("CAMEL", camel(nome));
        vars.put("CAMPO_ID", opcoes.getOrDefault("id", "_id"));

        Map<Path, String> arquivos = new LinkedHashMap<>();
        arquivos.put(RECURSOS.resolve("features/" + nome + "/" + nome + ".feature"), "modulo/feature.tpl");
        arquivos.put(RECURSOS.resolve("common/" + nome + "/criar.feature"), "modulo/helper.tpl");
        arquivos.put(RECURSOS.resolve("schemas/" + nome + ".json"), "modulo/schema.tpl");
        arquivos.put(RECURSOS.resolve("dados/" + nome + "-valido.json"), "modulo/valido.tpl");
        arquivos.put(RECURSOS.resolve("dados/" + nome + "-invalidos.json"), "modulo/invalidos.tpl");

        garantirInexistentes(arquivos.keySet());
        arquivos.forEach((destino, template) -> escrever(destino, aplicar(ler(TEMPLATES.resolve(template)), vars)));

        System.out.println("Módulo '" + nome + "' criado (rota /" + rota + "):");
        arquivos.keySet().forEach(p -> System.out.println("  + " + RAIZ.relativize(p)));
        System.out.println();
        System.out.println("Próximos passos:");
        System.out.println("  1. Ajuste dados/" + nome + "-valido.json e schemas/" + nome + ".json ao contrato real da API.");
        System.out.println("  2. Revise os TODOs da feature e do helper.");
        System.out.println("  3. Remova a tag @wip e rode: mvn test -Dkarate.options=\"--tags @" + nome + "\"");
    }

    // ---------------------------------------------------------------- ambiente

    /** Cria config/<nome>.json e .env.<nome>.example para um novo ambiente. */
    static void ambiente(String nome, Map<String, String> opcoes) {
        validarNome(nome);
        String url = opcoes.get("url");
        Path config = RECURSOS.resolve("config/" + nome + ".json");
        Path exemplo = RAIZ.resolve(".env." + nome + ".example");
        garantirInexistentes(List.of(config, exemplo));

        escrever(config, """
                {
                  "descricao": "%s",
                  "baseUrl": %s,
                  "connectTimeout": 10000,
                  "readTimeout": 30000,
                  "slaMs": 2000,
                  "retry": { "count": 3, "interval": 1000 },
                  "sslInsecure": false,
                  "credenciaisObrigatorias": %s
                }
                """.formatted(
                titulo(nome) + (url == null ? ": URL e credenciais só por variáveis de ambiente." : ""),
                url == null ? "null" : "\"" + url + "\"",
                url == null));
        escrever(exemplo, """
                # Ambiente %s. Copie para .env.%s e preencha.
                %sKARATE_BASE_URL=%s
                QA_ADMIN_EMAIL=
                QA_ADMIN_PASSWORD=
                """.formatted(nome, nome, url == null ? "" : "# ", url == null ? "" : url));

        System.out.println("Ambiente '" + nome + "' criado:");
        System.out.println("  + " + RAIZ.relativize(config));
        System.out.println("  + " + RAIZ.relativize(exemplo));
        System.out.println();
        System.out.println("Rode com: mvn test -Dkarate.env=" + nome);
        System.out.println("Lembre de incluir '" + nome + "' nas opções do Jenkinsfile e do .github/workflows/ci.yml.");
    }

    // ----------------------------------------------------------------- projeto

    /** Copia este framework para uma pasta nova, com outro pacote Java e outro nome. */
    static void projeto(String destinoInformado, Map<String, String> opcoes) {
        Path destino = RAIZ.resolve(destinoInformado).normalize();
        String pacote = obrigatoria(opcoes, "pacote", "--pacote com.empresa.qa");
        if (!PACOTE_VALIDO.matcher(pacote).matches()) {
            throw new ErroDeUso("Pacote inválido: '" + pacote + "'. Use minúsculas separadas por ponto, ex.: com.empresa.qa");
        }
        String artefato = opcoes.getOrDefault("artefato", destino.getFileName().toString());
        validarNome(artefato);
        String nomeProjeto = opcoes.getOrDefault("nome", titulo(artefato));
        boolean semExemplos = opcoes.containsKey("sem-exemplos");

        if (destino.startsWith(RAIZ)) {
            throw new ErroDeUso("O destino não pode ficar dentro deste projeto: " + destino);
        }
        if (Files.exists(destino) && !vazio(destino)) {
            throw new ErroDeUso("A pasta de destino já existe e não está vazia: " + destino);
        }

        // Lidos do projeto atual: o scaffold funciona também em projetos que já vieram dele
        String pom = ler(RAIZ.resolve("pom.xml"));
        String pacoteOriginal = pacoteAtual();
        String grupoOriginal = primeiro(pom, "groupId");
        String artefatoOriginal = primeiro(pom, "artifactId");
        String versaoOriginal = primeiro(pom, "version");
        String nomeOriginal = primeiro(pom, "name");

        copiar(RAIZ, destino);

        // Pacote Java: move as pastas e troca as declarações
        Path javaRaiz = destino.resolve("src/test/java");
        Path pacoteAntigo = javaRaiz.resolve(pacoteOriginal.replace('.', '/'));
        Path pacoteNovo = javaRaiz.resolve(pacote.replace('.', '/'));
        if (!pacoteAntigo.equals(pacoteNovo)) {
            mover(pacoteAntigo, pacoteNovo);
            apagarPastasVazias(javaRaiz);
        }

        Map<String, String> trocas = new LinkedHashMap<>();
        trocas.put("<groupId>" + grupoOriginal + "</groupId>", "<groupId>" + pacote + "</groupId>");
        trocas.put("<artifactId>" + artefatoOriginal + "</artifactId>", "<artifactId>" + artefato + "</artifactId>");
        trocas.put("<version>" + versaoOriginal + "</version>", "<version>0.1.0</version>");
        trocas.put("<name>" + nomeOriginal + "</name>", "<name>" + nomeProjeto + "</name>");
        trocas.put(pacoteOriginal, pacote);
        trocas.put(pacoteOriginal.replace('.', '/'), pacote.replace('.', '/'));
        substituirEmTudo(destino, trocas);

        Path recursos = destino.resolve("src/test/resources");
        if (opcoes.containsKey("url")) {
            Path des = recursos.resolve("config/des.json");
            escrever(des, ler(des).replaceFirst("\"baseUrl\": \"[^\"]*\"", "\"baseUrl\": \"" + opcoes.get("url") + "\""));
        }

        if (semExemplos) {
            removerExemplos(destino, recursos, opcoes.getOrDefault("rota-saude", "health"), nomeProjeto);
        }

        escrever(destino.resolve("CHANGELOG.md"), """
                # Changelog

                Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/).

                ## [0.1.0]

                ### Adicionado
                - Projeto criado a partir do karate-api-framework (scaffold).
                """);

        System.out.println("Projeto '" + nomeProjeto + "' criado em " + destino);
        System.out.println("  pacote   : " + pacote);
        System.out.println("  artefato : " + artefato);
        System.out.println("  exemplos : " + (semExemplos ? "removidos (só saude.feature)" : "mantidos (ServeRest)"));
        System.out.println();
        System.out.println("Próximos passos:");
        System.out.println("  cd " + destinoInformado);
        System.out.println("  git init");
        System.out.println("  mvn test -Dtest=\"DataFactoryTest,AmbienteTest\"");
        System.out.println("  java scaffold/Scaffold.java modulo <recurso>");
    }

    private static void removerExemplos(Path destino, Path recursos, String rotaSaude, String nomeProjeto) {
        apagar(recursos.resolve("features"));
        apagar(recursos.resolve("dados"));
        for (String helper : List.of("usuarios", "produtos")) {
            apagar(recursos.resolve("common/" + helper));
        }
        apagar(recursos.resolve("common/auth/login.feature"));
        for (String schema : List.of("usuario", "produto", "carrinho", "item-carrinho")) {
            apagar(recursos.resolve("schemas/" + schema + ".json"));
        }
        Map<String, String> vars = Map.of("ROTA_SAUDE", rotaSaude.replaceAll("^/+", ""), "NOME_PROJETO", nomeProjeto);
        escrever(recursos.resolve("features/saude/saude.feature"),
                aplicar(ler(TEMPLATES.resolve("projeto/saude.feature.tpl")), vars));
        escrever(recursos.resolve("dados/.gitkeep"), "");
        escrever(destino.resolve("README.md"), aplicar(ler(TEMPLATES.resolve("projeto/README.md.tpl")), vars));
    }

    // ------------------------------------------------------------ utilitários

    /** Pacote Java atual, deduzido da pasta do runner (src/test/java/.../runners/ApiTest.java). */
    private static String pacoteAtual() {
        Path javaRaiz = RAIZ.resolve("src/test/java");
        try (Stream<Path> arquivos = Files.walk(javaRaiz)) {
            Path runner = arquivos.filter(p -> p.endsWith(Path.of("runners", "ApiTest.java"))).findFirst()
                    .orElseThrow(() -> new ErroDeUso("Não encontrei runners/ApiTest.java em src/test/java."));
            return javaRaiz.relativize(runner.getParent().getParent()).toString().replace('\\', '.').replace('/', '.');
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Primeira ocorrência de uma tag no pom (as do próprio projeto vêm antes das dependências). */
    private static String primeiro(String pom, String tag) {
        java.util.regex.Matcher m = Pattern.compile("<" + tag + ">([^<]+)</" + tag + ">").matcher(pom);
        if (!m.find()) {
            throw new ErroDeUso("Não encontrei <" + tag + "> no pom.xml.");
        }
        return m.group(1).trim();
    }

    private static void verificarRaiz() {
        if (!Files.isRegularFile(RAIZ.resolve("pom.xml")) || !Files.isDirectory(TEMPLATES)) {
            throw new ErroDeUso("Rode a partir da raiz do projeto (onde ficam pom.xml e scaffold/). Pasta atual: " + RAIZ);
        }
    }

    private static Map<String, String> opcoes(String[] args) {
        Map<String, String> opcoes = new LinkedHashMap<>();
        for (int i = 1; i < args.length; i++) {
            if (args[i].startsWith("--")) {
                String chave = args[i].substring(2);
                boolean temValor = i + 1 < args.length && !args[i + 1].startsWith("--");
                opcoes.put(chave, temValor ? args[++i] : "true");
            }
        }
        return opcoes;
    }

    private static String posicional(String[] args, String descricao) {
        if (args.length < 2 || args[1].startsWith("--")) {
            throw new ErroDeUso("Informe o " + descricao + ".");
        }
        return args[1];
    }

    private static String obrigatoria(Map<String, String> opcoes, String chave, String exemplo) {
        String valor = opcoes.get(chave);
        if (valor == null || valor.equals("true")) {
            throw new ErroDeUso("Opção obrigatória ausente: " + exemplo);
        }
        return valor;
    }

    private static void validarNome(String nome) {
        if (!NOME_VALIDO.matcher(nome).matches()) {
            throw new ErroDeUso("Nome inválido: '" + nome + "'. Use letras minúsculas, números e hífen (ex.: pedidos, notas-fiscais).");
        }
    }

    static String titulo(String nome) {
        StringBuilder texto = new StringBuilder();
        for (String parte : nome.split("-")) {
            if (texto.length() > 0) {
                texto.append(' ');
            }
            texto.append(Character.toUpperCase(parte.charAt(0))).append(parte.substring(1));
        }
        return texto.toString();
    }

    static String camel(String nome) {
        String semEspaco = titulo(nome).replace(" ", "");
        return Character.toLowerCase(semEspaco.charAt(0)) + semEspaco.substring(1);
    }

    static String aplicar(String template, Map<String, String> vars) {
        String resultado = template;
        for (Map.Entry<String, String> v : vars.entrySet()) {
            resultado = resultado.replace("{{" + v.getKey() + "}}", v.getValue());
        }
        return resultado;
    }

    private static void garantirInexistentes(Iterable<Path> caminhos) {
        List<String> existentes = new ArrayList<>();
        for (Path p : caminhos) {
            if (Files.exists(p)) {
                existentes.add(RAIZ.relativize(p).toString());
            }
        }
        if (!existentes.isEmpty()) {
            throw new ErroDeUso("Nada foi criado: estes arquivos já existem: " + existentes);
        }
    }

    private static String ler(Path p) {
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void escrever(Path p, String conteudo) {
        try {
            Files.createDirectories(p.getParent());
            Files.writeString(p, conteudo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean vazio(Path pasta) {
        try (Stream<Path> itens = Files.list(pasta)) {
            return itens.findAny().isEmpty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean ignorado(Path relativo) {
        for (Path parte : relativo) {
            String nome = parte.toString();
            if (IGNORADOS.contains(nome)) {
                return true;
            }
        }
        String arquivo = relativo.getFileName() == null ? "" : relativo.getFileName().toString();
        // .env e .env.<ambiente> podem ter segredos: só os modelos *.example são copiados
        return (arquivo.equals(".env") || arquivo.startsWith(".env.")) && !arquivo.endsWith(".example");
    }

    private static void copiar(Path origem, Path destino) {
        try {
            Files.walkFileTree(origem, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    Path rel = origem.relativize(dir);
                    if (!rel.toString().isEmpty() && ignorado(rel)) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    Files.createDirectories(destino.resolve(rel.toString()));
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Path rel = origem.relativize(file);
                    if (!ignorado(rel)) {
                        Files.copy(file, destino.resolve(rel.toString()), StandardCopyOption.COPY_ATTRIBUTES);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void mover(Path de, Path para) {
        try {
            Files.createDirectories(para.getParent());
            Files.move(de, para);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void substituirEmTudo(Path raiz, Map<String, String> trocas) {
        try (Stream<Path> arquivos = Files.walk(raiz)) {
            arquivos.filter(Files::isRegularFile).filter(Scaffold::texto).forEach(p -> {
                String original = ler(p);
                String novo = original;
                for (Map.Entry<String, String> t : trocas.entrySet()) {
                    novo = novo.replace(t.getKey(), t.getValue());
                }
                if (!novo.equals(original)) {
                    escrever(p, novo);
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean texto(Path p) {
        String nome = p.getFileName().toString();
        if (Set.of("Jenkinsfile", "Dockerfile", ".gitignore", ".editorconfig", ".gitattributes").contains(nome)) {
            return true;
        }
        int ponto = nome.lastIndexOf('.');
        return ponto >= 0 && TEXTO.contains(nome.substring(ponto + 1));
    }

    private static void apagar(Path p) {
        if (!Files.exists(p)) {
            return;
        }
        try (Stream<Path> itens = Files.walk(p)) {
            for (Path item : itens.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(item);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void apagarPastasVazias(Path raiz) {
        try (Stream<Path> pastas = Files.walk(raiz)) {
            for (Path pasta : pastas.filter(Files::isDirectory).sorted(Comparator.reverseOrder()).toList()) {
                if (!pasta.equals(raiz) && vazio(pasta)) {
                    Files.delete(pasta);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void ajuda() {
        System.out.println("""
                Scaffold do karate-api-framework (rode na raiz do projeto)

                  java scaffold/Scaffold.java modulo <nome> [--rota <rota>] [--id <campo-id>]
                      Cria feature, helper, schema e massa de dados de um novo recurso da API.
                      Ex.: java scaffold/Scaffold.java modulo notas-fiscais --rota v1/notas-fiscais

                  java scaffold/Scaffold.java ambiente <nome> [--url <url>]
                      Cria config/<nome>.json e .env.<nome>.example. Sem --url, a URL vira variável obrigatória.
                      Ex.: java scaffold/Scaffold.java ambiente stg

                  java scaffold/Scaffold.java projeto <destino> --pacote <pacote> [--nome <nome>]
                                             [--artefato <artifactId>] [--url <url-des>]
                                             [--sem-exemplos] [--rota-saude <rota>]
                      Copia este framework para um projeto novo, com outro pacote Java e outro nome.
                      --sem-exemplos remove os testes do ServeRest e deixa só a feature de saúde.
                      Ex.: java scaffold/Scaffold.java projeto ../pedidos-api-tests --pacote com.empresa.qa \\
                             --nome "Pedidos API" --url https://des.pedidos.empresa.com.br --sem-exemplos
                """);
    }

    /** Erro de uso: mensagem curta para quem rodou o comando, sem stack trace. */
    static class ErroDeUso extends RuntimeException {
        ErroDeUso(String mensagem) {
            super(mensagem);
        }
    }
}
