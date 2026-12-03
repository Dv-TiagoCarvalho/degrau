package br.com.degrau.conta;

import br.com.degrau.candidato.CandidatoService;
import br.com.degrau.candidatura.CandidaturaService;
import br.com.degrau.common.ApiException;
import br.com.degrau.empresa.EmpresaService;
import br.com.degrau.pagamento.PagamentoService;
import br.com.degrau.usuario.Papel;
import br.com.degrau.usuario.Usuario;
import br.com.degrau.usuario.UsuarioRepository;
import br.com.degrau.usuario.UsuarioResposta;
import br.com.degrau.vaga.VagaService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dados da conta e direitos da LGPD (acesso/portabilidade e exclusão). */
@Service
public class ContaService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final CandidatoService candidatos;
    private final CandidaturaService candidaturas;
    private final EmpresaService empresas;
    private final VagaService vagas;
    private final PagamentoService pagamentos;

    public ContaService(UsuarioRepository usuarios, PasswordEncoder encoder, CandidatoService candidatos,
            CandidaturaService candidaturas, EmpresaService empresas, VagaService vagas, PagamentoService pagamentos) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.candidatos = candidatos;
        this.candidaturas = candidaturas;
        this.empresas = empresas;
        this.vagas = vagas;
        this.pagamentos = pagamentos;
    }

    @Transactional(readOnly = true)
    public UsuarioResposta dados(Long usuarioId) {
        return UsuarioResposta.de(usuario(usuarioId));
    }

    @Transactional
    public void alterarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
        Usuario u = usuario(usuarioId);
        if (!encoder.matches(senhaAtual, u.getSenhaHash())) {
            throw ApiException.invalido("A senha atual está incorreta.");
        }
        u.setSenhaHash(encoder.encode(novaSenha));
    }

    /** Cópia de todos os dados pessoais da conta (LGPD, art. 18). */
    @Transactional(readOnly = true)
    public Map<String, Object> exportar(Long usuarioId) {
        Usuario u = usuario(usuarioId);
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("geradoEm", LocalDateTime.now());
        dados.put("conta", Map.of(
                "nome", u.getNome(),
                "email", u.getEmail(),
                "tipo", u.getPapel().name(),
                "criadaEm", u.getCriadoEm(),
                "termosAceitosEm", String.valueOf(u.getTermosAceitosEm())));
        if (u.getPapel() == Papel.CANDIDATO) {
            dados.put("perfil", candidatos.perfil(usuarioId));
            dados.put("candidaturas", candidaturas.minhas(usuarioId));
        } else if (u.getPapel() == Papel.EMPRESA) {
            dados.put("empresa", empresas.perfil(usuarioId));
            dados.put("vagas", vagas.daEmpresa(usuarioId));
            dados.put("pagamentos", pagamentos.daEmpresaLogada(usuarioId));
        }
        return dados;
    }

    /** Exclui a conta e, em cascata no banco, perfil, currículo, vagas e candidaturas. */
    @Transactional
    public void excluir(Long usuarioId, String senha) {
        Usuario u = usuario(usuarioId);
        if (!encoder.matches(senha, u.getSenhaHash())) {
            throw ApiException.invalido("Senha incorreta.");
        }
        if (u.getPapel() == Papel.ADMIN && usuarios.countByPapel(Papel.ADMIN) <= 1) {
            throw ApiException.proibido("Não é possível excluir o único administrador.");
        }
        usuarios.delete(u);
    }

    private Usuario usuario(Long id) {
        return usuarios.findById(id).orElseThrow(() -> ApiException.naoEncontrado("Conta não encontrada."));
    }
}
