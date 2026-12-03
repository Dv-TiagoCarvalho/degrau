package br.com.degrau.vaga;

import jakarta.persistence.criteria.Predicate;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.jpa.domain.Specification;

/** Filtros da busca pública de vagas. Só retorna vagas ativas e dentro da validade. */
public record VagaFiltro(
        String q,
        Area area,
        Nivel nivel,
        Modelo modelo,
        Contrato contrato,
        String estado,
        String cidade,
        boolean somenteDestaques) {

    public static VagaFiltro destaques() {
        return new VagaFiltro(null, null, null, null, null, null, null, true);
    }

    public Specification<Vaga> especificacao(LocalDateTime agora) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("status"), StatusVaga.ATIVA));
            p.add(cb.greaterThan(root.<LocalDateTime>get("expiraEm"), agora));
            if (area != null) {
                p.add(cb.equal(root.get("area"), area));
            }
            if (nivel != null) {
                p.add(cb.equal(root.get("nivel"), nivel));
            }
            if (modelo != null) {
                p.add(cb.equal(root.get("modelo"), modelo));
            }
            if (contrato != null) {
                p.add(cb.equal(root.get("contrato"), contrato));
            }
            if (estado != null && !estado.isBlank()) {
                p.add(cb.equal(root.get("estado"), estado.trim().toUpperCase(Locale.ROOT)));
            }
            if (cidade != null && !cidade.isBlank()) {
                p.add(cb.like(cb.lower(root.<String>get("cidade")), contem(cidade), '\\'));
            }
            if (somenteDestaques) {
                p.add(cb.greaterThan(root.<LocalDateTime>get("destaqueAte"), agora));
            }
            if (q != null && !q.isBlank()) {
                String[] termos = q.trim().toLowerCase(Locale.ROOT).split("\\s+");
                int usados = 0;
                for (String termo : termos) {
                    if (termo.length() < 2 || usados >= 5) {
                        continue;
                    }
                    usados++;
                    String padrao = contem(termo);
                    String chave = semAcento(termo);
                    List<Nivel> niveis = SINONIMOS_NIVEL.getOrDefault(chave, List.of());
                    List<Area> areas = SINONIMOS_AREA.getOrDefault(chave, List.of());
                    List<Predicate> alguma = new ArrayList<>();
                    // termos curtos como "ti" e "jr" só valem como nível ou área (senão "ti" casaria com "Logística")
                    if (chave.length() > 3 || (niveis.isEmpty() && areas.isEmpty())) {
                        alguma.add(cb.like(cb.lower(root.<String>get("titulo")), padrao, '\\'));
                        alguma.add(cb.like(cb.lower(root.<String>get("empresaNome")), padrao, '\\'));
                        alguma.add(cb.like(cb.lower(root.<String>get("tecnologias")), padrao, '\\'));
                        alguma.add(cb.like(cb.lower(root.<String>get("cidade")), padrao, '\\'));
                    }
                    if (!niveis.isEmpty()) {
                        alguma.add(root.get("nivel").in(niveis));
                    }
                    if (!areas.isEmpty()) {
                        alguma.add(root.get("area").in(areas));
                    }
                    p.add(cb.or(alguma.toArray(new Predicate[0])));
                }
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static final Map<String, List<Nivel>> SINONIMOS_NIVEL = Map.ofEntries(
            Map.entry("estagio", List.of(Nivel.ESTAGIO)), Map.entry("estagios", List.of(Nivel.ESTAGIO)),
            Map.entry("estagiario", List.of(Nivel.ESTAGIO)), Map.entry("estagiaria", List.of(Nivel.ESTAGIO)),
            Map.entry("intern", List.of(Nivel.ESTAGIO)), Map.entry("internship", List.of(Nivel.ESTAGIO)),
            Map.entry("aprendiz", List.of(Nivel.APRENDIZ)), Map.entry("jovem", List.of(Nivel.APRENDIZ)),
            Map.entry("trainee", List.of(Nivel.TRAINEE)),
            Map.entry("junior", List.of(Nivel.JUNIOR)), Map.entry("jr", List.of(Nivel.JUNIOR)));

    private static final List<Area> TI = List.of(Area.TECNOLOGIA, Area.DADOS);

    private static final Map<String, List<Area>> SINONIMOS_AREA = Map.ofEntries(
            Map.entry("ti", TI), Map.entry("it", TI), Map.entry("tecnologia", TI), Map.entry("tech", TI),
            Map.entry("dev", List.of(Area.TECNOLOGIA)), Map.entry("desenvolvedor", List.of(Area.TECNOLOGIA)),
            Map.entry("desenvolvedora", List.of(Area.TECNOLOGIA)),
            Map.entry("desenvolvimento", List.of(Area.TECNOLOGIA)),
            Map.entry("programador", List.of(Area.TECNOLOGIA)), Map.entry("programadora", List.of(Area.TECNOLOGIA)),
            Map.entry("programacao", List.of(Area.TECNOLOGIA)), Map.entry("software", List.of(Area.TECNOLOGIA)),
            Map.entry("dados", List.of(Area.DADOS)), Map.entry("data", List.of(Area.DADOS)),
            Map.entry("ia", List.of(Area.DADOS)),
            Map.entry("design", List.of(Area.DESIGN)), Map.entry("ux", List.of(Area.DESIGN)),
            Map.entry("ui", List.of(Area.DESIGN)),
            Map.entry("marketing", List.of(Area.MARKETING)), Map.entry("vendas", List.of(Area.VENDAS)),
            Map.entry("rh", List.of(Area.RH)), Map.entry("financeiro", List.of(Area.FINANCEIRO)),
            Map.entry("suporte", List.of(Area.ATENDIMENTO)), Map.entry("produto", List.of(Area.PRODUTO)));

    static String semAcento(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    /** Monta "%termo%" escapando os curingas do LIKE digitados pelo usuário. */
    private static String contem(String termo) {
        String escapado = termo.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }
}
