package br.com.degrau.importador;

import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Contrato;
import br.com.degrau.vaga.Modelo;
import br.com.degrau.vaga.Nivel;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lê título, local e descrição de uma vaga externa e decide: interessa (estágio, aprendiz, trainee, júnior)?
 * É no Brasil? Qual área, modelo, cidade e tecnologias? Tudo por palavras-chave — o admin revisa na fila.
 */
public final class Classificador {

    private static final Pattern ESTAGIO = Pattern.compile("\\bestagi|\\binterns?\\b|\\binternship\\b");
    private static final Pattern APRENDIZ = Pattern.compile("\\bjovem aprendiz\\b|\\baprendiz\\b|\\bapprentice");
    private static final Pattern TRAINEE = Pattern.compile("\\btrainee\\b");
    private static final Pattern EXPERIENTE = Pattern.compile(
            "\\bsenior\\b|\\bsr\\b|\\bpleno\\b|\\blead\\b|\\blider\\b|\\blideranca\\b|\\bstaff\\b|"
                    + "\\bprincipal\\b|\\bmanager\\b|\\bgerente\\b|\\bcoordenador|\\bsupervisor|\\bhead\\b|"
                    + "\\bdiretor|\\bdirector\\b|\\bvp\\b|\\bespecialista\\b|\\bspecialist\\b|\\barquitet|\\barchitect\\b|"
                    + "\\bii\\b|\\biii\\b|\\biv\\b|\\bmid[- ]level\\b");
    private static final Pattern JUNIOR = Pattern.compile(
            "\\bjunior\\b|\\bjr\\b|\\bentry[- ]level\\b|\\bearly[- ]career\\b|\\bnew grad|\\bgraduate program|"
                    + "\\brecem[- ]formad|\\b(engineer|engenheir[oa]|developer|desenvolvedor[a]?|analyst|analista)\\s+i\\b");

    private static final Pattern REMOTO = Pattern.compile("\\bremot|\\bhome[- ]office\\b|\\banywhere\\b|\\bteletrabalho\\b");
    private static final Pattern HIBRIDO = Pattern.compile("\\bhibrid|\\bhybrid\\b");

    private static final Set<String> UFS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS",
            "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");
    private static final Pattern CIDADE_UF = Pattern.compile(
            "([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ .'-]{1,60}?)\\s*[,/–-]\\s*(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)\\b");

    /** Cidades conhecidas (sem acento, minúsculas) → nome oficial e UF. */
    private static final Map<String, String[]> CIDADES = new LinkedHashMap<>();

    static {
        cidade("sao jose dos campos", "São José dos Campos", "SP");
        cidade("sao bernardo do campo", "São Bernardo do Campo", "SP");
        cidade("ribeirao preto", "Ribeirão Preto", "SP");
        cidade("belo horizonte", "Belo Horizonte", "MG");
        cidade("rio de janeiro", "Rio de Janeiro", "RJ");
        cidade("porto alegre", "Porto Alegre", "RS");
        cidade("joao pessoa", "João Pessoa", "PB");
        cidade("campo grande", "Campo Grande", "MS");
        cidade("juiz de fora", "Juiz de Fora", "MG");
        cidade("santo andre", "Santo André", "SP");
        cidade("nova lima", "Nova Lima", "MG");
        cidade("sao paulo", "São Paulo", "SP");
        cidade("sao luis", "São Luís", "MA");
        cidade("florianopolis", "Florianópolis", "SC");
        cidade("uberlandia", "Uberlândia", "MG");
        cidade("brasilia", "Brasília", "DF");
        cidade("curitiba", "Curitiba", "PR");
        cidade("campinas", "Campinas", "SP");
        cidade("recife", "Recife", "PE");
        cidade("salvador", "Salvador", "BA");
        cidade("fortaleza", "Fortaleza", "CE");
        cidade("goiania", "Goiânia", "GO");
        cidade("manaus", "Manaus", "AM");
        cidade("belem", "Belém", "PA");
        cidade("vitoria", "Vitória", "ES");
        cidade("natal", "Natal", "RN");
        cidade("maceio", "Maceió", "AL");
        cidade("aracaju", "Aracaju", "SE");
        cidade("teresina", "Teresina", "PI");
        cidade("cuiaba", "Cuiabá", "MT");
        cidade("londrina", "Londrina", "PR");
        cidade("maringa", "Maringá", "PR");
        cidade("joinville", "Joinville", "SC");
        cidade("blumenau", "Blumenau", "SC");
        cidade("sorocaba", "Sorocaba", "SP");
        cidade("santos", "Santos", "SP");
        cidade("barueri", "Barueri", "SP");
        cidade("osasco", "Osasco", "SP");
        cidade("niteroi", "Niterói", "RJ");
        cidade("contagem", "Contagem", "MG");
        cidade("betim", "Betim", "MG");
    }

    private static final Pattern BRASIL = Pattern.compile(
            "\\bbrasil\\b|\\bbrazil\\b|\\bbr\\b|\\blatam\\b|\\blatin america\\b|\\bamerica latina\\b|\\bsouth america\\b|"
                    + "\\bamerica do sul\\b");

    /** Tecnologias reconhecidas na descrição: chave normalizada → como exibir. */
    private static final Map<String, String> TECNOLOGIAS = new LinkedHashMap<>();

    static {
        String[][] lista = {
            {"java", "Java"}, {"spring", "Spring"}, {"kotlin", "Kotlin"}, {"python", "Python"}, {"django", "Django"},
            {"javascript", "JavaScript"}, {"typescript", "TypeScript"}, {"node.js", "Node.js"}, {"nodejs", "Node.js"}, {"node", "Node.js"}, {"react", "React"},
            {"angular", "Angular"}, {"vue", "Vue"}, {"next.js", "Next.js"}, {"html", "HTML"}, {"css", "CSS"},
            {"c#", "C#"}, {".net", ".NET"}, {"php", "PHP"}, {"laravel", "Laravel"}, {"ruby", "Ruby"}, {"golang", "Go"},
            {"rust", "Rust"}, {"swift", "Swift"}, {"flutter", "Flutter"}, {"android", "Android"}, {"ios", "iOS"},
            {"sql", "SQL"}, {"mysql", "MySQL"}, {"postgresql", "PostgreSQL"}, {"postgres", "PostgreSQL"}, {"mongodb", "MongoDB"}, {"redis", "Redis"},
            {"aws", "AWS"}, {"azure", "Azure"}, {"gcp", "GCP"}, {"docker", "Docker"}, {"kubernetes", "Kubernetes"},
            {"terraform", "Terraform"}, {"linux", "Linux"}, {"git", "Git"}, {"power bi", "Power BI"},
            {"excel", "Excel"}, {"tableau", "Tableau"}, {"spark", "Spark"}, {"pandas", "Pandas"}, {"figma", "Figma"},
            {"selenium", "Selenium"}, {"cypress", "Cypress"}, {"salesforce", "Salesforce"}, {"sap", "SAP"}
        };
        for (String[] t : lista) {
            TECNOLOGIAS.put(t[0], t[1]);
        }
    }

    private Classificador() {
    }

    private static void cidade(String chave, String nome, String uf) {
        CIDADES.put(chave, new String[] {nome, uf});
    }

    /** Minúsculas, sem acentos e com espaços simples — base para todas as buscas por palavra. */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** Nível de início de carreira pelo título. Vazio = não interessa (pleno, sênior, liderança ou sem indicação). */
    public static Optional<Nivel> nivel(String titulo) {
        String t = normalizar(titulo);
        if (t.isEmpty()) {
            return Optional.empty();
        }
        if (ESTAGIO.matcher(t).find()) {
            return Optional.of(Nivel.ESTAGIO);
        }
        if (APRENDIZ.matcher(t).find()) {
            return Optional.of(Nivel.APRENDIZ);
        }
        if (TRAINEE.matcher(t).find()) {
            return Optional.of(Nivel.TRAINEE);
        }
        if (EXPERIENTE.matcher(t).find()) {
            return Optional.empty();
        }
        return JUNIOR.matcher(t).find() ? Optional.of(Nivel.JUNIOR) : Optional.empty();
    }

    /** A vaga é no Brasil (ou aceita quem está no Brasil/LATAM)? */
    public static boolean noBrasil(String local) {
        String t = normalizar(local);
        if (t.isEmpty()) {
            return false;
        }
        if (BRASIL.matcher(t).find()) {
            return true;
        }
        // "Cidade, UF" sozinho não basta: "Boston, MA" e "Pittsburgh, PA" também têm siglas de estados brasileiros.
        // Para empresas brasileiras com cidades fora da lista, desmarque "somente Brasil" na fonte.
        return cidadeConhecida(t).isPresent();
    }

    private static Optional<String[]> cidadeConhecida(String normalizado) {
        for (Map.Entry<String, String[]> e : CIDADES.entrySet()) {
            if (contemPalavra(normalizado, e.getKey())
                    && !(e.getKey().equals("salvador") && normalizado.contains("el salvador"))) {
                return Optional.of(e.getValue().clone());
            }
        }
        return Optional.empty();
    }

    // Frases da descrição que dizem o modelo de trabalho. Singular de propósito: "vale-transporte para vagas
    // presenciais e híbridas" (texto padrão de benefícios) não pode decidir nada.
    private static final Pattern DESC_REMOTO = Pattern.compile(
            "100% remot|totalmente remot|fully remote|full remote|vaga remota|posicao remota|modelo remoto|"
                    + "regime remoto|trabalho 100% remoto|home office integral|this is a remote (role|position)|"
                    + "remote (role|position) based in|remote-first");
    private static final Pattern DESC_HIBRIDO = Pattern.compile(
            "modelo hibrido|formato hibrido|regime hibrido|trabalho hibrido|modalidade hibrida|forma hibrida|"
                    + "vaga hibrida|posicao hibrida|hybrid (model|work|role|position|schedule)|this (role|position) is hybrid");
    private static final Pattern DESC_PRESENCIAL = Pattern.compile(
            "100% presencial|modelo presencial|regime presencial|trabalho presencial|modalidade presencial|"
                    + "vaga presencial|posicao presencial|\\bon-?site\\b|in-office|work from (the|our) office");

    /** Modelo de trabalho. A dica vem do próprio sistema de recrutamento quando ele informa (ex.: Lever). */
    public static Modelo modelo(String dica, String local, String titulo) {
        return modelo(dica, local, titulo, null);
    }

    /**
     * Ordem de confiança: dica do sistema → local/título → frases explícitas da descrição → presencial.
     * Na descrição, "100% remoto para quem mora fora" vence "híbrido em SP": a vaga aceita gente do Brasil todo.
     */
    public static Modelo modelo(String dica, String local, String titulo, String descricao) {
        String d = normalizar(dica);
        if (d.contains("remote") || d.contains("remot")) {
            return Modelo.REMOTO;
        }
        if (d.contains("hybrid") || d.contains("hibrid")) {
            return Modelo.HIBRIDO;
        }
        if (d.contains("onsite") || d.contains("on-site") || d.contains("presencial")) {
            return Modelo.PRESENCIAL;
        }
        String t = normalizar(local) + " " + normalizar(titulo);
        if (HIBRIDO.matcher(t).find()) {
            return Modelo.HIBRIDO;
        }
        if (REMOTO.matcher(t).find()) {
            return Modelo.REMOTO;
        }
        String texto = normalizar(descricao);
        if (DESC_REMOTO.matcher(texto).find()) {
            return Modelo.REMOTO;
        }
        if (DESC_HIBRIDO.matcher(texto).find()) {
            return Modelo.HIBRIDO;
        }
        if (DESC_PRESENCIAL.matcher(texto).find()) {
            return Modelo.PRESENCIAL;
        }
        return Modelo.PRESENCIAL;
    }

    /** Tira o nome da empresa repetido no começo do título: "Grupo QuintoAndar | Analista Jr" → "Analista Jr". */
    public static String limparTitulo(String titulo, String empresa) {
        if (titulo == null) {
            return null;
        }
        String t = titulo.trim();
        int barra = t.indexOf(" | ");
        if (barra > 0 && barra < t.length() - 3) {
            String antes = normalizar(t.substring(0, barra)).replace(" ", "");
            String nome = normalizar(empresa).replace(" ", "");
            if (!nome.isEmpty() && (antes.contains(nome) || nome.contains(antes))) {
                return t.substring(barra + 3).trim();
            }
        }
        return t;
    }

    /** Cidade e UF do texto de local ("São Paulo, SP", "Belo Horizonte - Minas Gerais", "Remote - Brazil"). */
    public static Optional<String[]> cidadeUf(String local) {
        if (local == null || local.isBlank()) {
            return Optional.empty();
        }
        Optional<String[]> conhecida = cidadeConhecida(normalizar(local));
        if (conhecida.isPresent()) {
            return conhecida;
        }
        Matcher m = CIDADE_UF.matcher(local);
        while (m.find()) {
            String nome = m.group(1).trim();
            String uf = m.group(2);
            String nomeNormal = normalizar(nome);
            if (UFS.contains(uf) && !nomeNormal.isEmpty() && !BRASIL.matcher(nomeNormal).find()
                    && !REMOTO.matcher(nomeNormal).find() && !HIBRIDO.matcher(nomeNormal).find()) {
                return Optional.of(new String[] {nome, uf});
            }
        }
        return Optional.empty();
    }

    /** Área pela combinação de título e departamento. Dados vem antes de tecnologia ("Data Engineer" é Dados). */
    public static Area area(String titulo, String departamento) {
        return area(titulo, departamento, null);
    }

    /** Programas para "diversas áreas" (jovem aprendiz, banco de talentos) ficam em Outras áreas. */
    public static Area area(String titulo, String departamento, String descricao) {
        String inicio = normalizar(descricao);
        inicio = inicio.length() > 400 ? inicio.substring(0, 400) : inicio;
        if (achar(" " + normalizar(titulo) + " " + inicio + " ", "diversas areas|varias areas|multiplas areas|todas as areas")) {
            return Area.OUTRAS;
        }
        String t = " " + normalizar(titulo) + " " + normalizar(departamento) + " ";
        if (achar(t, "\\bdata\\b|\\bdados\\b|\\banalytics\\b|\\bbi\\b|business intelligence|machine learning|\\bml\\b|"
                + "\\bai\\b|\\bia\\b|inteligencia artificial|cientista|scientist")) {
            return Area.DADOS;
        }
        if (achar(t, "\\bdesign|\\bux\\b|\\bui\\b|\\bdesigner")) {
            return Area.DESIGN;
        }
        if (achar(t, "\\bsoftware\\b|developer|desenvolv|\\bdev\\b|back-?end|front-?end|full-?stack|\\bmobile\\b|"
                + "\\bandroid\\b|\\bios\\b|\\bqa\\b|quality assurance|\\btestes?\\b|devops|\\bsre\\b|\\bcloud\\b|"
                + "\\binfra|seguranca da informacao|security|cyber|\\bti\\b|\\bit\\b|programa|engineering|\\bdevelopment\\b|"
                + "automation|automacao|\\brpa\\b|\\btech\\b|"
                + "engenharia de software|tecnologia|technology|suporte tecnico|\\bsistemas\\b")) {
            return Area.TECNOLOGIA;
        }
        if (achar(t, "\\bproduct\\b|\\bproduto|\\bproject\\b|\\bprojeto|\\bscrum|\\bagil")) {
            return Area.PRODUTO;
        }
        if (achar(t, "marketing|\\bgrowth\\b|conteudo|\\bcontent\\b|social media|comunicacao|communications|\\bseo\\b")) {
            return Area.MARKETING;
        }
        if (achar(t, "\\bsales\\b|\\bvendas\\b|comercial|\\bsdr\\b|\\bbdr\\b|account executive|inside sales")) {
            return Area.VENDAS;
        }
        if (achar(t, "\\bsuporte\\b|\\bsupport\\b|customer success|atendimento|\\bcx\\b|customer experience")) {
            return Area.ATENDIMENTO;
        }
        if (achar(t, "financ|contab|accounting|fiscal|tesouraria|controladoria|\\bfp&a\\b")) {
            return Area.FINANCEIRO;
        }
        if (achar(t, "\\brh\\b|\\bpeople\\b|recruit|recrut|talent|human resources|recursos humanos|\\bdp\\b")) {
            return Area.RH;
        }
        if (achar(t, "\\blegal\\b|juridic|direito|\\blaw\\b|compliance")) {
            return Area.JURIDICO;
        }
        if (achar(t, "logistic|\\boperations\\b|operacoes|supply chain|suprimentos|compras|procurement")) {
            return Area.LOGISTICA;
        }
        if (achar(t, "engenharia (civil|mecanica|eletrica|de producao|quimica|ambiental)|\\bengenheir")) {
            return Area.ENGENHARIA;
        }
        if (achar(t, "administrativ|\\badmin\\b|secretari|recepcao|office")) {
            return Area.ADMINISTRATIVO;
        }
        return Area.OUTRAS;
    }

    /** Tipo de contrato: estágio e aprendiz têm o próprio; senão olha o "commitment" informado; padrão CLT. */
    public static Contrato contrato(Nivel nivel, String compromisso) {
        if (nivel == Nivel.ESTAGIO) {
            return Contrato.ESTAGIO;
        }
        if (nivel == Nivel.APRENDIZ) {
            return Contrato.APRENDIZ;
        }
        String c = normalizar(compromisso);
        if (c.contains("contract") || c.matches(".*\\bpj\\b.*") || c.contains("freelanc")) {
            return Contrato.PJ;
        }
        if (c.contains("temporar") || c.contains("temporary")) {
            return Contrato.TEMPORARIO;
        }
        return Contrato.CLT;
    }

    /** Até 8 tecnologias citadas no título ou na descrição, separadas por vírgula. */
    public static String tecnologias(String titulo, String descricao) {
        String t = " " + normalizar(titulo) + " " + normalizar(descricao) + " ";
        List<String> achadas = new ArrayList<>();
        for (Map.Entry<String, String> e : TECNOLOGIAS.entrySet()) {
            if (achadas.size() >= 8) {
                break;
            }
            String chave = Pattern.quote(e.getKey());
            if (!achadas.contains(e.getValue())
                    && Pattern.compile("(?<![a-z0-9])" + chave + "(?![a-z0-9#])").matcher(t).find()) {
                achadas.add(e.getValue());
            }
        }
        return achadas.isEmpty() ? null : String.join(", ", achadas);
    }

    private static boolean achar(String texto, String regex) {
        return Pattern.compile(regex).matcher(texto).find();
    }

    private static boolean contemPalavra(String texto, String palavra) {
        return Pattern.compile("(?<![a-z])" + Pattern.quote(palavra) + "(?![a-z])").matcher(texto).find();
    }
}
