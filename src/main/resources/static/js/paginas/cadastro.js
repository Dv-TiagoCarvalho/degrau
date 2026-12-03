import { api, salvarSessao } from '../api.js';
import { montarPagina, aoEnviar, painelDoPapel } from '../ui.js';

montarPagina();
const params = new URLSearchParams(location.search);
const voltarParam = params.get('voltar');
const voltar = voltarParam && voltarParam.startsWith('/') && !voltarParam.startsWith('//') ? voltarParam : null;
const form = document.getElementById('form-cadastro');
let tipo = params.get('tipo') === 'empresa' ? 'empresa' : 'candidato';

document.querySelectorAll('[data-tipo]').forEach((b) => b.addEventListener('click', () => trocar(b.dataset.tipo)));
trocar(tipo);

function trocar(novo) {
  tipo = novo;
  const empresa = tipo === 'empresa';
  document.querySelectorAll('[data-tipo]').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.tipo === tipo)));
  document.querySelectorAll('[data-so="empresa"]').forEach((el) => { el.hidden = !empresa; });
  form.elements.empresa.required = empresa;
  document.getElementById('titulo-cadastro').textContent = empresa ? 'Publique vagas de graça' : 'Crie sua conta grátis';
  document.getElementById('sub-cadastro').textContent = empresa
    ? 'Cadastre sua empresa e receba candidatos de início de carreira.'
    : 'Monte seu perfil e candidate-se em um clique.';
  document.getElementById('rotulo-nome').textContent = empresa ? 'Nome do responsável' : 'Seu nome completo';
  document.getElementById('botao-cadastro').textContent = empresa ? 'Criar conta da empresa' : 'Criar conta';
  const url = new URL(location.href);
  if (empresa) url.searchParams.set('tipo', 'empresa'); else url.searchParams.delete('tipo');
  history.replaceState(null, '', url);
}

aoEnviar(form, async (dados) => {
  const corpo = { nome: dados.nome || '', email: dados.email || '', senha: dados.senha || '', aceitouTermos: dados.aceitouTermos };
  if (tipo === 'empresa') corpo.empresa = dados.empresa || '';
  const resposta = await api('/api/auth/cadastro/' + tipo, { metodo: 'POST', corpo });
  salvarSessao(resposta);
  if (voltar) { window.location.href = voltar; return; }
  window.location.href = painelDoPapel(resposta.usuario.papel) + (tipo === 'empresa' ? '#nova' : '#perfil');
});
