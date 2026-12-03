import { api } from '../api.js';
import { montarPagina, config, esc, linhaVaga, opcoesHtml, opcoesEstados } from '../ui.js';

const FILTROS = ['q', 'area', 'nivel', 'modelo', 'contrato', 'estado', 'cidade'];
const POR_PAGINA = 12;

montarPagina({ atual: 'vagas' });
const form = document.getElementById('filtros');
const lista = document.getElementById('lista');
const contagem = document.getElementById('contagem');
const paginacao = document.getElementById('paginacao');
let cfg;

iniciar();

async function iniciar() {
  try {
    cfg = await config();
  } catch (erro) {
    contagem.textContent = erro.message;
    lista.innerHTML = '';
    return;
  }
  const params = new URLSearchParams(location.search);
  form.elements.area.innerHTML = opcoesHtml(cfg.areas, params.get('area'), 'Todas as áreas');
  form.elements.nivel.innerHTML = opcoesHtml(cfg.niveis, params.get('nivel'), 'Todos os níveis');
  form.elements.modelo.innerHTML = opcoesHtml(cfg.modelos, params.get('modelo'), 'Todos os modelos');
  form.elements.contrato.innerHTML = opcoesHtml(cfg.contratos, params.get('contrato'), 'Todos os contratos');
  form.elements.estado.innerHTML = opcoesEstados(params.get('estado'), 'Todos os estados');
  form.elements.q.value = params.get('q') || '';
  form.elements.cidade.value = params.get('cidade') || '';

  form.addEventListener('submit', (e) => { e.preventDefault(); navegar(0); });
  ['area', 'nivel', 'modelo', 'contrato', 'estado'].forEach((n) => form.elements[n].addEventListener('change', () => navegar(0)));
  document.getElementById('limpar').addEventListener('click', () => {
    form.reset();
    FILTROS.forEach((n) => { form.elements[n].value = ''; });
    navegar(0);
  });
  window.addEventListener('popstate', () => buscar());
  if (window.matchMedia('(max-width: 899px)').matches) document.getElementById('mais-filtros').open = false;
  buscar();
}

function navegar(pagina) {
  const params = new URLSearchParams();
  FILTROS.forEach((n) => {
    const valor = form.elements[n].value.trim();
    if (valor) params.set(n, valor);
  });
  if (pagina > 0) params.set('pagina', String(pagina));
  history.pushState(null, '', '/vagas' + (params.toString() ? '?' + params : ''));
  buscar();
}

async function buscar() {
  const params = new URLSearchParams(location.search);
  FILTROS.forEach((n) => { form.elements[n].value = params.get(n) || ''; });
  const ativos = ['area', 'nivel', 'modelo', 'contrato', 'estado', 'cidade'].filter((n) => params.get(n)).length;
  document.getElementById('filtros-ativos').textContent = ativos ? `(${ativos} ${ativos === 1 ? 'ativo' : 'ativos'})` : '';
  params.set('tamanho', String(POR_PAGINA));
  contagem.textContent = 'Buscando vagas...';
  try {
    const r = await api('/api/vagas?' + params.toString());
    contagem.textContent = r.total === 0 ? 'Nenhuma vaga encontrada'
      : `${r.total} ${r.total === 1 ? 'vaga encontrada' : 'vagas encontradas'}`;
    lista.innerHTML = r.itens.length ? r.itens.map((v) => linhaVaga(v, cfg)).join('') : `
      <div class="vazio">
        <strong>Nenhuma vaga com esses filtros agora.</strong>
        <span>Tente outra palavra-chave ou remova algum filtro.</span>
        <button class="botao botao-secundario" type="button" id="vazio-limpar">Limpar filtros</button>
      </div>`;
    const limpar = document.getElementById('vazio-limpar');
    if (limpar) limpar.addEventListener('click', () => document.getElementById('limpar').click());
    desenharPaginacao(r);
    const pagina = Number(params.get('pagina') || 0);
    if (pagina > 0) window.scrollTo({ top: 0 });
  } catch (erro) {
    contagem.textContent = '';
    lista.innerHTML = `<div class="vazio"><strong>Não foi possível buscar as vagas.</strong><span>${esc(erro.message)}</span></div>`;
    paginacao.innerHTML = '';
  }
}

function desenharPaginacao(r) {
  if (r.totalPaginas <= 1) { paginacao.innerHTML = ''; return; }
  paginacao.innerHTML = `
    <button class="botao botao-secundario botao-pequeno" type="button" data-pagina="${r.pagina - 1}" ${r.pagina === 0 ? 'disabled' : ''}>Anterior</button>
    <span style="color:var(--suave);font-size:14px">Página ${r.pagina + 1} de ${r.totalPaginas}</span>
    <button class="botao botao-secundario botao-pequeno" type="button" data-pagina="${r.pagina + 1}" ${r.pagina + 1 >= r.totalPaginas ? 'disabled' : ''}>Próxima</button>`;
  paginacao.querySelectorAll('[data-pagina]').forEach((b) => b.addEventListener('click', () => navegar(Number(b.dataset.pagina))));
}
