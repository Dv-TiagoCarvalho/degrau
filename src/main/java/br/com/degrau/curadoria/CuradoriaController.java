package br.com.degrau.curadoria;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/curadoria")
public class CuradoriaController {

    public record Link(@NotBlank(message = "Cole o link da vaga.") @Size(max = 500, message = "Link muito longo.")
            String url) {
    }

    private final CuradoriaService curadoria;

    public CuradoriaController(CuradoriaService curadoria) {
        this.curadoria = curadoria;
    }

    @PostMapping("/ler")
    public ExtratorVaga.Sugestao ler(@Valid @RequestBody Link link) {
        return curadoria.lerLink(link.url());
    }

    @PostMapping("/conferir")
    public CuradoriaService.Conferencia conferir() {
        return curadoria.conferirLinks();
    }
}
