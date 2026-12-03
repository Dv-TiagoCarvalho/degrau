package br.com.degrau.auth;

import br.com.degrau.candidato.Candidato;
import br.com.degrau.candidato.CandidatoRepository;
import br.com.degrau.common.ApiException;
import br.com.degrau.common.Textos;
import br.com.degrau.config.AppProperties;
import br.com.degrau.email.EmailService;
import br.com.degrau.empresa.Empresa;
import br.com.degrau.empresa.EmpresaRepository;
import br.com.degrau.seguranca.JwtService;
import br.com.degrau.seguranca.LimiteTentativas;
import br.com.degrau.usuario.Papel;
import br.com.degrau.usuario.TokenSenha;
import br.com.degrau.usuario.TokenSenhaRepository;
import br.com.degrau.usuario.Usuario;
import br.com.degrau.usuario.UsuarioRepository;
import br.com.degrau.usuario.UsuarioResposta;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarios;
    private final CandidatoRepository candidatos;
    private final EmpresaRepository empresas;
    private final TokenSenhaRepository tokens;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LimiteTentativas limite;
    private final EmailService email;
    private final AppProperties props;

    public AuthService(UsuarioRepository usuarios, CandidatoRepository candidatos, EmpresaRepository empresas,
            TokenSenhaRepository tokens, PasswordEncoder encoder, JwtService jwt, LimiteTentativas limite,
            EmailService email, AppProperties props) {
        this.usuarios = usuarios;
        this.candidatos = candidatos;
        this.empresas = empresas;
        this.tokens = tokens;
        this.encoder = encoder;
        this.jwt = jwt;
        this.limite = limite;
        this.email = email;
        this.props = props;
    }

    @Transactional
    public AuthDtos.Sessao cadastrarCandidato(AuthDtos.CadastroCandidato req, String ip) {
        limite.registrar("cadastro:" + ip, 30);
        exigirTermos(req.aceitouTermos());
        Usuario usuario = criarUsuario(req.nome(), req.email(), req.senha(), Papel.CANDIDATO);
        candidatos.save(new Candidato(usuario));
        email.boasVindas(usuario.getEmail(), usuario.getNome(), false);
        return sessao(usuario);
    }

    @Transactional
    public AuthDtos.Sessao cadastrarEmpresa(AuthDtos.CadastroEmpresa req, String ip) {
        limite.registrar("cadastro:" + ip, 30);
        exigirTermos(req.aceitouTermos());
        Usuario usuario = criarUsuario(req.nome(), req.email(), req.senha(), Papel.EMPRESA);
        empresas.save(new Empresa(usuario, req.empresa().trim()));
        email.boasVindas(usuario.getEmail(), usuario.getNome(), true);
        return sessao(usuario);
    }

    @Transactional
    public AuthDtos.Sessao login(AuthDtos.Login req, String ip) {
        String chave = "login:" + ip + ":" + Textos.email(req.email());
        limite.registrar(chave, 10);
        Usuario usuario = usuarios.findByEmail(Textos.email(req.email()))
                .filter(u -> encoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos."));
        if (!usuario.isAtivo()) {
            throw ApiException.proibido("Esta conta está desativada. Fale com o suporte.");
        }
        limite.limpar(chave);
        usuario.setUltimoAcessoEm(LocalDateTime.now());
        return sessao(usuario);
    }

    /** Sempre responde igual, exista ou não a conta, para não revelar quais e-mails estão cadastrados. */
    @Transactional
    public void esqueciSenha(AuthDtos.EsqueciSenha req, String ip) {
        limite.registrar("senha:" + ip, 10);
        Optional<Usuario> encontrado = usuarios.findByEmail(Textos.email(req.email()));
        if (encontrado.isEmpty() || !encontrado.get().isAtivo()) {
            return;
        }
        Usuario usuario = encontrado.get();
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new TokenSenha(usuario, hash(token), LocalDateTime.now().plusHours(1)));
        String link = props.url() + "/redefinir-senha.html?token=" + token;
        email.redefinirSenha(usuario.getEmail(), usuario.getNome(), link);
    }

    @Transactional
    public void redefinirSenha(AuthDtos.RedefinirSenha req) {
        TokenSenha token = tokens.findByTokenHash(hash(req.token().trim()))
                .filter(t -> t.isValido(LocalDateTime.now()))
                .orElseThrow(() -> ApiException.invalido("Este link expirou ou já foi usado. Peça um novo."));
        token.setUsadoEm(LocalDateTime.now());
        token.getUsuario().setSenhaHash(encoder.encode(req.senha()));
    }

    private Usuario criarUsuario(String nome, String emailInformado, String senha, Papel papel) {
        String emailNormalizado = Textos.email(emailInformado);
        if (usuarios.existsByEmail(emailNormalizado)) {
            throw ApiException.conflito("Já existe uma conta com este e-mail. Tente entrar ou recuperar a senha.");
        }
        return usuarios.save(new Usuario(nome.trim(), emailNormalizado, encoder.encode(senha), papel));
    }

    private void exigirTermos(boolean aceitou) {
        if (!aceitou) {
            throw ApiException.invalido("É preciso aceitar os Termos de Uso e a Política de Privacidade.");
        }
    }

    private AuthDtos.Sessao sessao(Usuario usuario) {
        return new AuthDtos.Sessao(jwt.gerar(usuario), UsuarioResposta.de(usuario));
    }

    static String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
