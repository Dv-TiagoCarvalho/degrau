import { api } from '../api.js';
import { montarPagina, config, esc, iconeArea, cartaoVaga, opcoesHtml } from '../ui.js';
import { planosHtml } from '../planos.js';

const AREAS_DA_HOME = [
  ['TECNOLOGIA', 'Back-end, front-end, mobile e suporte'],
  ['DADOS', 'Análise de dados, BI e machine learning'],
  ['DESIGN', 'Interfaces, experiência do usuário e design gráfico'],
  ['MARKETING', 'Social media, conteúdo e performance'],
  ['VENDAS', 'SDR, inside sales e pré-vendas'],
  ['ADMINISTRATIVO', 'Rotinas, processos e apoio às equipes'],
  ['FINANCEIRO', 'Contas, faturamento e controladoria'],
  ['ENGENHARIA', 'Civil, produção, elétrica e mecânica'],
];

montarPagina({ atual: 'inicio' });
iniciar();

async function iniciar() {
  let cfg;
  try {
    cfg = await config();
  } catch (erro) {
    document.getElementById('destaques').innerHTML =
      `<div class="vazio" style="grid-column:1/-1"><strong>Não foi possível carregar as vagas.</strong><span>${esc(erro.message)}</span></div>`;
    return;
  }
  document.getElementById('busca-area').innerHTML = opcoesHtml(cfg.areas, '', 'Todas as áreas');
  document.querySelector('.busca').addEventListener('submit', (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    const q = document.getElementById('busca-q').value.trim();
    const area = document.getElementById('busca-area').value;
    if (q) params.set('q', q);
    if (area) params.set('area', area);
    window.location.href = '/vagas' + (params.toString() ? '?' + params : '');
  });
  document.getElementById('planos').innerHTML = planosHtml(cfg);
  desenharAreas(cfg, null);
  api('/api/vagas/estatisticas').then((est) => desenharAreas(cfg, est)).catch(() => {});
  carregarVagas(cfg);
}

function desenharAreas(cfg, estatisticas) {
  const totais = {};
  if (estatisticas) estatisticas.areas.forEach((a) => { totais[a.area] = a.total; });
  document.getElementById('areas').innerHTML = AREAS_DA_HOME.map(([area, descricao]) => {
    const nome = (cfg.areas.find((a) => a.valor === area) || {}).nome || area;
    const total = totais[area];
    const contagem = total ? `${total} ${total === 1 ? 'vaga aberta' : 'vagas abertas'}` : 'Ver vagas';
    return `
      <a class="area" href="/vagas?area=${area}">
        <span class="area-icone">${iconeArea(area)}</span>
        <span><strong>${esc(nome)}</strong><span class="desc">${esc(descricao)}</span><span class="contagem">${contagem}</span></span>
      </a>`;
  }).join('');
}

async function carregarVagas(cfg) {
  const grade = document.getElementById('destaques');
  try {
    let vagas = await api('/api/vagas/destaques');
    if (!vagas.length) {
      document.getElementById('sobretitulo-destaques').textContent = 'Novidades';
      document.getElementById('titulo-destaques').textContent = 'Vagas recentes';
    }
    if (vagas.length < 4) {
      // completa a grade com as vagas mais recentes
      const recentes = (await api('/api/vagas?tamanho=8')).itens.filter((r) => !vagas.some((v) => v.id === r.id));
      vagas = vagas.concat(recentes).slice(0, 4);
    }
    if (!vagas.length) {
      grade.innerHTML = `
        <div class="vazio" style="grid-column:1/-1">
          <strong>As primeiras vagas estão chegando.</strong>
          <span>Crie seu perfil para se candidatar assim que elas abrirem.</span>
          <a class="botao botao-primario" href="/cadastro.html">Criar perfil grátis</a>
        </div>`;
      return;
    }
    grade.innerHTML = vagas.slice(0, 4).map((v) => cartaoVaga(v, cfg)).join('');
    document.getElementById('vaga-hero').innerHTML = cartaoVaga(vagas[0], cfg);
  } catch (erro) {
    grade.innerHTML = `<div class="vazio" style="grid-column:1/-1"><strong>Não foi possível carregar as vagas.</strong><span>${esc(erro.message)}</span></div>`;
  }
}
