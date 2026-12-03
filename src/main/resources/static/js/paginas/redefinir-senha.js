import { api } from '../api.js';
import { montarPagina, aoEnviar, avisar } from '../ui.js';
import { ErroApi } from '../api.js';

montarPagina();
const token = new URLSearchParams(location.search).get('token') || '';
const form = document.getElementById('form-redefinir');
aoEnviar(form, async (dados) => {
  if (dados.senha !== dados.confirmacao) {
    throw new ErroApi('As duas senhas não são iguais.', 400, { confirmacao: 'Repita a mesma senha.' });
  }
  await api('/api/auth/redefinir-senha', { metodo: 'POST', corpo: { token, senha: dados.senha || '' } });
  avisar('Senha alterada! Entre com a nova senha.', 'ok');
  setTimeout(() => { window.location.href = '/entrar.html'; }, 1200);
});
