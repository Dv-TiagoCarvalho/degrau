package br.com.degrau.seguranca;

import br.com.degrau.common.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Limita tentativas de login/cadastro por IP para dificultar ataques de força bruta. */
@Component
public class LimiteTentativas {

    private static final Duration JANELA = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> tentativas = new ConcurrentHashMap<>();

    /** Registra uma tentativa; lança erro 429 se passar de {@code maximo} na janela de 15 minutos. */
    public void registrar(String chave, int maximo) {
        if (tentativas.size() > 20_000) {
            tentativas.clear();
        }
        Instant agora = Instant.now();
        Instant limite = agora.minus(JANELA);
        Deque<Instant> fila = tentativas.computeIfAbsent(chave, k -> new ConcurrentLinkedDeque<>());
        while (!fila.isEmpty() && fila.peekFirst().isBefore(limite)) {
            fila.pollFirst();
        }
        if (fila.size() >= maximo) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Muitas tentativas seguidas. Aguarde alguns minutos e tente novamente.");
        }
        fila.addLast(agora);
    }

    public void limpar(String chave) {
        tentativas.remove(chave);
    }
}
