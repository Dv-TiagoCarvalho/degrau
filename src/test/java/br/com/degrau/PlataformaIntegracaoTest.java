package br.com.degrau;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Testa o fluxo principal da plataforma de ponta a ponta, com banco H2 em memória. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlataformaIntegracaoTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void fluxoCompletoDeVagaCandidaturaEDestaque() throws Exception {
        String empresa = cadastrar("/api/auth/cadastro/empresa", mapa(
                "empresa", "Empresa Teste", "nome", "Recrutadora", "email", "rh@teste.com",
                "senha", "senha12345", "aceitouTermos", true));

        // Empresa publica uma vaga
        String vagaJson = mvc.perform(post("/api/empresa/vagas").header("Authorization", "Bearer " + empresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(mapa(
                                "titulo", "Estágio em Java", "descricao", "Desenvolver APIs REST.",
                                "area", "TECNOLOGIA", "nivel", "ESTAGIO", "modelo", "REMOTO",
                                "contrato", "ESTAGIO", "tecnologias", "Java, Spring Boot", "salarioMin", 1500))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long vagaId = json.readTree(vagaJson).path("id").asLong();

        // Aparece na busca pública
        mvc.perform(get("/api/vagas").param("q", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].titulo").value("Estágio em Java"));
        mvc.perform(get("/api/vagas").param("area", "DESIGN"))
                .andExpect(jsonPath("$.total").value(0));

        // Candidato se cadastra, envia currículo e se candidata
        String candidato = cadastrar("/api/auth/cadastro/candidato", mapa(
                "nome", "Ana", "email", "ana@teste.com", "senha", "senha12345", "aceitouTermos", true));
        MockMultipartFile pdf = new MockMultipartFile("arquivo", "curriculo.pdf", "application/pdf",
                "%PDF-1.4 teste".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/candidato/curriculo").file(pdf).header("Authorization", "Bearer " + candidato))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeArquivo").value("curriculo.pdf"));

        String candidatura = "{\"vagaId\":" + vagaId + ",\"mensagem\":\"Tenho interesse\"}";
        mvc.perform(post("/api/candidato/candidaturas").header("Authorization", "Bearer " + candidato)
                        .contentType(MediaType.APPLICATION_JSON).content(candidatura))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/candidato/candidaturas").header("Authorization", "Bearer " + candidato)
                        .contentType(MediaType.APPLICATION_JSON).content(candidatura))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/vagas/" + vagaId).header("Authorization", "Bearer " + candidato))
                .andExpect(jsonPath("$.jaCandidatou").value(true));

        // Empresa vê a candidatura e o currículo
        String lista = mvc.perform(get("/api/empresa/vagas/" + vagaId + "/candidaturas")
                        .header("Authorization", "Bearer " + empresa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].candidato.nome").value("Ana"))
                .andExpect(jsonPath("$[0].candidato.temCurriculo").value(true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long candidaturaId = json.readTree(lista).get(0).path("id").asLong();
        mvc.perform(get("/api/empresa/candidaturas/" + candidaturaId + "/curriculo")
                        .header("Authorization", "Bearer " + empresa))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(patch("/api/empresa/candidaturas/" + candidaturaId + "/status")
                        .header("Authorization", "Bearer " + empresa)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ENTREVISTA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREVISTA"));
        mvc.perform(get("/api/candidato/candidaturas").header("Authorization", "Bearer " + candidato))
                .andExpect(jsonPath("$[0].status").value("ENTREVISTA"));

        // Permissões
        mvc.perform(get("/api/empresa/vagas").header("Authorization", "Bearer " + candidato))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/candidato/perfil"))
                .andExpect(status().isUnauthorized());

        // Destaque em modo simulação
        String checkout = mvc.perform(post("/api/empresa/vagas/" + vagaId + "/destaque")
                        .header("Authorization", "Bearer " + empresa)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plano\":\"DESTAQUE_7\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulacao").value(true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long pagamentoId = json.readTree(checkout).path("pagamentoId").asLong();
        mvc.perform(post("/api/empresa/pagamentos/" + pagamentoId + "/simular")
                        .header("Authorization", "Bearer " + empresa))
                .andExpect(jsonPath("$.status").value("APROVADO"));
        mvc.perform(get("/api/vagas/destaques"))
                .andExpect(jsonPath("$[0].id").value(vagaId))
                .andExpect(jsonPath("$[0].destaque").value(true));

        // Página com SEO: endereço antigo leva 301 (mantendo o utm_source que o Google acrescenta)
        String caminho = "/vaga/estagio-em-java-" + vagaId;
        mvc.perform(get("/vaga/" + vagaId + "?utm_source=google_jobs_apply"))
                .andExpect(status().isMovedPermanently())
                .andExpect(header().string("Location", caminho + "?utm_source=google_jobs_apply"));
        mvc.perform(get(caminho))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"@type\":\"JobPosting\"")))
                .andExpect(content().string(containsString("\"jobLocationType\":\"TELECOMMUTE\"")))
                .andExpect(content().string(containsString("<h1 class=\"vaga-titulo\">Estágio em Java</h1>")))
                .andExpect(content().string(containsString("<title>Estágio em Java – Empresa Teste – Remoto | Degrau")));
        mvc.perform(get("/sitemap.xml"))
                .andExpect(content().string(containsString(caminho)));
        mvc.perform(get("/robots.txt"))
                .andExpect(content().string(containsString("Disallow: /vagas?")));
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"@type\":\"Organization\"")))
                .andExpect(content().string(containsString("rel=\"canonical\"")));
        mvc.perform(get("/vagas.html?area=TECNOLOGIA"))
                .andExpect(status().isMovedPermanently())
                .andExpect(header().string("Location", "/vagas?area=TECNOLOGIA"));

        // LGPD: exportar e excluir conta
        mvc.perform(get("/api/conta/exportar").header("Authorization", "Bearer " + candidato))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conta.email").value("ana@teste.com"));
        mvc.perform(post("/api/conta/excluir").header("Authorization", "Bearer " + candidato)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"senha\":\"senha12345\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@teste.com\",\"senha\":\"senha12345\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/empresa/vagas/" + vagaId + "/candidaturas").header("Authorization", "Bearer " + empresa))
                .andExpect(jsonPath("$.length()").value(0));

        // Vaga encerrada: fica fora do Google (noindex) e sem JobPosting
        mvc.perform(patch("/api/empresa/vagas/" + vagaId + "/status").header("Authorization", "Bearer " + empresa)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ENCERRADA\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(caminho))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("noindex")))
                .andExpect(content().string(containsString("Esta vaga foi encerrada")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("JobPosting"))));
        mvc.perform(get("/vaga/nao-existe-999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cadastroExigeTermosESenhaForte() throws Exception {
        mvc.perform(post("/api/auth/cadastro/candidato").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(mapa("nome", "Bia", "email", "bia@teste.com",
                                "senha", "senha12345", "aceitouTermos", false))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/cadastro/candidato").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(mapa("nome", "Bia", "email", "bia@teste.com",
                                "senha", "123", "aceitouTermos", true))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.senha").exists());
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        cadastrar("/api/auth/cadastro/candidato", mapa(
                "nome", "Caio", "email", "caio@teste.com", "senha", "senha12345", "aceitouTermos", true));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"caio@teste.com\",\"senha\":\"errada123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro").value("E-mail ou senha incorretos."));
    }

    @Test
    void vagaInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/vagas/999999")).andExpect(status().isNotFound());
    }

    private String cadastrar(String url, Map<String, Object> dados) throws Exception {
        String resposta = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(dados)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return json.readTree(resposta).path("token").asString();
    }

    private static Map<String, Object> mapa(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put((String) pares[i], pares[i + 1]);
        }
        return m;
    }
}
