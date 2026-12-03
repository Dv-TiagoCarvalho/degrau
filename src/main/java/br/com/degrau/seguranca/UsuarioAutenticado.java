package br.com.degrau.seguranca;

import br.com.degrau.usuario.Papel;

/** Usuário logado, disponível nos controllers via @AuthenticationPrincipal. */
public record UsuarioAutenticado(Long id, String email, String nome, Papel papel) {
}
