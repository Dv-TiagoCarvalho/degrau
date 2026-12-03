import { api, salvarSessao, sessao } from '../api.js';
import { montarPagina, aoEnviar, painelDoPapel } from '../ui.js';

montarPagina();
const voltar = destinoSeguro(new URLSearchParams(location.search).get('voltar'));
const atual = sessao();
if (atual) window.location.replace(voltar || painelDoPapel(atual.usuario.papel));

aoEnviar(document.getElementById('form-entrar'), async (dados) => {
  const resposta = await api('/api/auth/login', { metodo: 'POST', corpo: { email: dados.email || '', senha: dados.senha || '' } });
  salvarSessao(resposta);
  window.location.href = voltar || painelDoPapel(resposta.usuario.papel);
});

/** Só aceita voltar para páginas do próprio site. */
function destinoSeguro(caminho) {
  return caminho && caminho.startsWith('/') && !caminho.startsWith('//') ? caminho : null;
}
