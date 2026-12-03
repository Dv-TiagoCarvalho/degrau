package br.com.degrau.config;

import br.com.degrau.candidato.Candidato;
import br.com.degrau.candidato.CandidatoRepository;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.empresa.EmpresaRepository;
import br.com.degrau.usuario.Papel;
import br.com.degrau.usuario.Usuario;
import br.com.degrau.usuario.UsuarioRepository;
import br.com.degrau.seo.Slugs;
import br.com.degrau.vaga.Area;
import br.com.degrau.vaga.Contrato;
import br.com.degrau.vaga.Modelo;
import br.com.degrau.vaga.Nivel;
import br.com.degrau.vaga.Vaga;
import br.com.degrau.vaga.VagaRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria o administrador (ADMIN_EMAIL / ADMIN_SENHA) e, no perfil de desenvolvimento,
 * contas e vagas de exemplo para o site não abrir vazio.
 */
@Component
public class DadosIniciais implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosIniciais.class);

    private final AppProperties props;
    private final UsuarioRepository usuarios;
    private final EmpresaRepository empresas;
    private final CandidatoRepository candidatos;
    private final VagaRepository vagas;
    private final PasswordEncoder encoder;

    public DadosIniciais(AppProperties props, UsuarioRepository usuarios, EmpresaRepository empresas,
            CandidatoRepository candidatos, VagaRepository vagas, PasswordEncoder encoder) {
        this.props = props;
        this.usuarios = usuarios;
        this.empresas = empresas;
        this.candidatos = candidatos;
        this.vagas = vagas;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        criarAdmin();
        if (props.dadosDemo() && vagas.count() == 0) {
            criarDemonstracao();
        }
        preencherSlugs();
    }

    /** Vagas criadas antes do endereço amigável ganham o slug delas. */
    private void preencherSlugs() {
        for (Vaga v : vagas.findBySlugIsNull()) {
            v.setSlug(Slugs.vaga(v.getTitulo(), v.getCidade()));
        }
    }

    private void criarAdmin() {
        String email = props.admin().email();
        String senha = props.admin().senha();
        if (email == null || email.isBlank() || senha == null || senha.isBlank()) {
            return;
        }
        String normalizado = email.trim().toLowerCase();
        if (!usuarios.existsByEmail(normalizado)) {
            usuarios.save(new Usuario("Administrador", normalizado, encoder.encode(senha), Papel.ADMIN));
            log.info("Administrador criado: {}", normalizado);
        }
    }

    private void criarDemonstracao() {
        log.info("Criando dados de demonstração...");
        Usuario admin = usuario("Administrador", "admin@demo.com", Papel.ADMIN);
        Usuario cand = usuario("Ana Souza", "candidato@demo.com", Papel.CANDIDATO);
        Candidato candidato = new Candidato(cand);
        candidato.setTitulo("Estudante de Ciência da Computação");
        candidato.setCidade("Belo Horizonte");
        candidato.setEstado("MG");
        candidato.setArea(Area.TECNOLOGIA);
        candidato.setNivel(Nivel.ESTAGIO);
        candidato.setHabilidades("Java, Spring Boot, MySQL, Git");
        candidatos.save(candidato);

        Empresa orbi = empresa("Orbi Sistemas", "empresa@demo.com", "Belo Horizonte", "MG", true,
                "Software de gestão para pequenas e médias empresas.");
        Empresa trilha = empresa("Trilha Dados", "dados@demo.com", "São Paulo", "SP", true,
                "Consultoria de dados e BI.");
        Empresa mosaico = empresa("Mosaico Labs", "produto@demo.com", "São Paulo", "SP", false,
                "Estúdio de produtos digitais.");

        vaga(orbi, "Estágio em Desenvolvimento Back-end", Area.TECNOLOGIA, Nivel.ESTAGIO, Modelo.HIBRIDO,
                Contrato.ESTAGIO, "Belo Horizonte", "MG", 1800, null, "Java, Spring Boot, MySQL", 30,
                "Você vai apoiar o time na criação de APIs REST em Java, escrever testes e participar das revisões de código.",
                "Cursando Ciência da Computação, Sistemas de Informação ou áreas afins.\nNoções de Java e SQL.");
        vaga(trilha, "Analista de Dados Júnior", Area.DADOS, Nivel.JUNIOR, Modelo.REMOTO, Contrato.CLT,
                null, null, 3200, 4000, "SQL, Python, Power BI", 30,
                "Montar painéis, tratar bases e apoiar as áreas de negócio com análises.",
                "SQL intermediário e vontade de aprender Python.");
        vaga(mosaico, "Trainee de Produto Digital", Area.PRODUTO, Nivel.TRAINEE, Modelo.PRESENCIAL, Contrato.CLT,
                "São Paulo", "SP", null, null, "Agile, UX, Métricas", 7,
                "Programa de 12 meses passando por discovery, design e acompanhamento de métricas.",
                "Formação concluída entre 2024 e 2026.");
        vaga(orbi, "Estágio em Suporte de TI", Area.TECNOLOGIA, Nivel.ESTAGIO, Modelo.PRESENCIAL, Contrato.ESTAGIO,
                "Contagem", "MG", 1300, null, "Redes, Windows, Atendimento", 0,
                "Atendimento aos usuários internos, configuração de computadores e acompanhamento de chamados.",
                "Cursando qualquer curso da área de TI.");
        vaga(trilha, "Estágio em Ciência de Dados", Area.DADOS, Nivel.ESTAGIO, Modelo.HIBRIDO, Contrato.ESTAGIO,
                "São Paulo", "SP", 2000, null, "Python, Pandas, Estatística", 0,
                "Apoio na preparação de dados e em modelos de previsão.", null);
        vaga(mosaico, "Designer UX Júnior", Area.DESIGN, Nivel.JUNIOR, Modelo.REMOTO, Contrato.PJ,
                null, null, 3000, 3800, "Figma, Pesquisa, Protótipos", 0,
                "Desenhar fluxos e telas de aplicativos junto com o time de produto.", "Portfólio com projetos de UX.");
        vaga(orbi, "Jovem Aprendiz Administrativo", Area.ADMINISTRATIVO, Nivel.APRENDIZ, Modelo.PRESENCIAL,
                Contrato.APRENDIZ, "Belo Horizonte", "MG", 900, null, "Excel, Organização", 0,
                "Rotinas administrativas, organização de documentos e apoio ao financeiro.", "Entre 14 e 24 anos.");

        Vaga curada = new Vaga(null, "Empresa parceira", props.vagas().diasValidade());
        curada.setTitulo("Estágio em Marketing Digital");
        curada.setDescricao("Exemplo de vaga curada: o candidato é levado ao site da empresa para se candidatar.");
        curada.setArea(Area.MARKETING);
        curada.setNivel(Nivel.ESTAGIO);
        curada.setModelo(Modelo.REMOTO);
        curada.setContrato(Contrato.ESTAGIO);
        curada.setTecnologias("Redes sociais, Conteúdo");
        curada.setLinkExterno("https://example.com/vagas");
        vagas.save(curada);

        log.info("Contas de demonstração (senha: demo12345): {}, {}, {}", admin.getEmail(), cand.getEmail(),
                orbi.getUsuario().getEmail());
    }

    private Usuario usuario(String nome, String email, Papel papel) {
        return usuarios.save(new Usuario(nome, email, encoder.encode("demo12345"), papel));
    }

    private Empresa empresa(String nome, String email, String cidade, String estado, boolean verificada,
            String descricao) {
        Empresa e = new Empresa(usuario("Recrutamento " + nome, email, Papel.EMPRESA), nome);
        e.setCidade(cidade);
        e.setEstado(estado);
        e.setVerificada(verificada);
        e.setDescricao(descricao);
        return empresas.save(e);
    }

    private void vaga(Empresa empresa, String titulo, Area area, Nivel nivel, Modelo modelo, Contrato contrato,
            String cidade, String estado, Integer salarioMin, Integer salarioMax, String tecnologias,
            int diasDestaque, String descricao, String requisitos) {
        Vaga v = new Vaga(empresa, empresa.getNome(), props.vagas().diasValidade());
        v.setTitulo(titulo);
        v.setDescricao(descricao);
        v.setRequisitos(requisitos);
        v.setArea(area);
        v.setNivel(nivel);
        v.setModelo(modelo);
        v.setContrato(contrato);
        v.setCidade(cidade);
        v.setEstado(estado);
        v.setSalarioMin(salarioMin == null ? null : BigDecimal.valueOf(salarioMin));
        v.setSalarioMax(salarioMax == null ? null : BigDecimal.valueOf(salarioMax));
        v.setTecnologias(tecnologias);
        if (diasDestaque > 0) {
            v.estenderDestaque(diasDestaque, LocalDateTime.now());
        }
        vagas.save(v);
    }
}
