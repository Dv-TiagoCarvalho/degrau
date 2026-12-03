package br.com.degrau.importador;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Painel Admin → Importador. Protegido pela regra /api/admin/** (só ADMIN). */
@RestController
@RequestMapping("/api/admin/importador")
public class ImportadorController {

    private final ImportadorService service;
    private final BuscaEmpresas busca;

    public ImportadorController(ImportadorService service, BuscaEmpresas busca) {
        this.service = service;
        this.busca = busca;
    }

    /** Procura a página de vagas pelo nome da empresa (Greenhouse e Lever). */
    @GetMapping("/procurar")
    public List<BuscaEmpresas.Achado> procurar(@RequestParam("nome") String nome) {
        return busca.procurar(nome.length() > 80 ? nome.substring(0, 80) : nome);
    }

    /** Empresas brasileiras já conferidas, para adicionar com um clique. */
    @GetMapping("/sugestoes")
    public List<BuscaEmpresas.Sugestao> sugestoes() {
        return busca.sugestoes();
    }

    @GetMapping("/fontes")
    public List<ImportadorDtos.Fonte> fontes() {
        return service.listarFontes();
    }

    @PostMapping("/fontes")
    @ResponseStatus(HttpStatus.CREATED)
    public ImportadorDtos.Execucao criar(@Valid @RequestBody ImportadorDtos.SalvarFonte req) {
        return service.criarFonte(req);
    }

    @PatchMapping("/fontes/{id}")
    public ImportadorDtos.Fonte atualizar(@PathVariable Long id, @Valid @RequestBody ImportadorDtos.AtualizarFonte req) {
        return service.atualizarFonte(id, req);
    }

    @DeleteMapping("/fontes/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.removerFonte(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/fontes/{id}/executar")
    public ImportadorDtos.Execucao executar(@PathVariable Long id) {
        return service.executar(id);
    }

    @PostMapping("/executar")
    public List<ImportadorDtos.Execucao> executarTodas() {
        return service.executarTodas();
    }

    @GetMapping("/fila")
    public List<ImportadorDtos.ItemFila> fila() {
        return service.fila();
    }

    @PostMapping("/fila/{id}/publicar")
    public ImportadorDtos.Publicada publicar(@PathVariable Long id) {
        return service.publicar(id);
    }

    @PostMapping("/fila/{id}/ignorar")
    public ResponseEntity<Void> ignorar(@PathVariable Long id) {
        service.ignorar(id);
        return ResponseEntity.noContent().build();
    }
}
