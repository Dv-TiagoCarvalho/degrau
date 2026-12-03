package br.com.degrau.empresa;

import br.com.degrau.common.ApiException;
import br.com.degrau.common.Textos;
import br.com.degrau.vaga.VagaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpresaService {

    private final EmpresaRepository empresas;
    private final VagaRepository vagas;

    public EmpresaService(EmpresaRepository empresas, VagaRepository vagas) {
        this.empresas = empresas;
        this.vagas = vagas;
    }

    public Empresa doUsuario(Long usuarioId) {
        return empresas.findByUsuarioId(usuarioId)
                .orElseThrow(() -> ApiException.naoEncontrado("Perfil de empresa não encontrado."));
    }

    @Transactional(readOnly = true)
    public EmpresaDtos.Perfil perfil(Long usuarioId) {
        return EmpresaDtos.Perfil.de(doUsuario(usuarioId));
    }

    @Transactional
    public EmpresaDtos.Perfil atualizar(Long usuarioId, EmpresaDtos.AtualizarPerfil req) {
        Empresa e = doUsuario(usuarioId);
        String nomeAnterior = e.getNome();
        e.setNome(req.nome().trim());
        e.getUsuario().setNome(req.responsavel().trim());
        e.setCnpj(cnpj(req.cnpj()));
        e.setSite(Textos.url(req.site(), "Site"));
        e.setDescricao(Textos.limpar(req.descricao()));
        e.setCidade(Textos.limpar(req.cidade()));
        e.setEstado(Textos.uf(req.estado()));
        e.setTamanho(Textos.limpar(req.tamanho()));
        e.setSegmento(Textos.limpar(req.segmento()));
        e.setLogoUrl(Textos.url(req.logoUrl(), "Logo"));
        if (!e.getNome().equals(nomeAnterior)) {
            vagas.atualizarNomeEmpresa(e.getId(), e.getNome());
        }
        return EmpresaDtos.Perfil.de(e);
    }

    /** Aceita CNPJ com ou sem pontuação e guarda formatado (00.000.000/0000-00). */
    static String cnpj(String valor) {
        String t = Textos.limpar(valor);
        if (t == null) {
            return null;
        }
        String digitos = t.replaceAll("\\D", "");
        if (digitos.length() != 14) {
            throw ApiException.invalido("O CNPJ deve ter 14 números.");
        }
        return digitos.substring(0, 2) + "." + digitos.substring(2, 5) + "." + digitos.substring(5, 8) + "/"
                + digitos.substring(8, 12) + "-" + digitos.substring(12);
    }
}
