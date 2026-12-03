package br.com.degrau.usuario;

public record UsuarioResposta(Long id, String nome, String email, Papel papel) {

    public static UsuarioResposta de(Usuario u) {
        return new UsuarioResposta(u.getId(), u.getNome(), u.getEmail(), u.getPapel());
    }
}
