package br.com.degrau.email;

import br.com.degrau.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Envia os e-mails da plataforma em segundo plano.
 * Sem SMTP configurado (MAIL_HOST vazio), o conteúdo é apenas escrito no log — útil em desenvolvimento.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties props;
    private final String host;

    public EmailService(ObjectProvider<JavaMailSender> mailSender, AppProperties props,
            @Value("${spring.mail.host:}") String host) {
        this.mailSender = mailSender;
        this.props = props;
        this.host = host;
    }

    @Async
    public void boasVindas(String para, String nome, boolean empresa) {
        String texto = empresa
                ? "Olá, " + nome + "!\n\nSua empresa já pode publicar vagas gratuitamente no " + props.nome() + ".\n"
                        + "Acesse seu painel: " + props.url() + "/painel-empresa.html\n"
                : "Olá, " + nome + "!\n\nSua conta no " + props.nome() + " está pronta.\n"
                        + "Complete seu perfil e envie seu currículo para se candidatar com um clique:\n"
                        + props.url() + "/painel-candidato.html\n";
        enviar(para, "Bem-vindo(a) ao " + props.nome(), texto + assinatura());
    }

    @Async
    public void novaCandidatura(String para, String nomeCandidato, String tituloVaga, Long vagaId) {
        enviar(para, "Nova candidatura: " + tituloVaga,
                nomeCandidato + " se candidatou à vaga \"" + tituloVaga + "\".\n\n"
                        + "Veja o perfil e o currículo no seu painel:\n"
                        + props.url() + "/painel-empresa.html#candidatos-" + vagaId + "\n" + assinatura());
    }

    @Async
    public void statusCandidatura(String para, String nome, String tituloVaga, String empresa, String status) {
        enviar(para, "Atualização da sua candidatura: " + tituloVaga,
                "Olá, " + nome + "!\n\nSua candidatura para \"" + tituloVaga + "\" (" + empresa + ") "
                        + "agora está como: " + status + ".\n\n"
                        + "Acompanhe em: " + props.url() + "/painel-candidato.html\n" + assinatura());
    }

    @Async
    public void redefinirSenha(String para, String nome, String link) {
        enviar(para, "Redefinição de senha - " + props.nome(),
                "Olá, " + nome + "!\n\nRecebemos um pedido para redefinir sua senha.\n"
                        + "Use o link abaixo em até 1 hora:\n" + link + "\n\n"
                        + "Se não foi você, ignore este e-mail.\n" + assinatura());
    }

    @Async
    public void destaqueAprovado(String para, String tituloVaga, int dias) {
        enviar(para, "Pagamento aprovado: vaga em destaque",
                "Pagamento confirmado! A vaga \"" + tituloVaga + "\" ficará em destaque por " + dias + " dias.\n"
                        + props.url() + "/painel-empresa.html\n" + assinatura());
    }

    private String assinatura() {
        return "\n--\nEquipe " + props.nome() + "\n" + props.url();
    }

    private void enviar(String para, String assunto, String texto) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (host == null || host.isBlank() || sender == null) {
            log.info("[E-MAIL NÃO CONFIGURADO] Para: {} | Assunto: {}\n{}", para, assunto, texto);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(props.email().remetente());
            msg.setTo(para);
            msg.setSubject(assunto);
            msg.setText(texto);
            sender.send(msg);
        } catch (Exception e) {
            log.warn("Falha ao enviar e-mail para {}: {}", para, e.getMessage());
        }
    }
}
