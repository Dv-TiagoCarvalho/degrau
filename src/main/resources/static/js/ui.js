// Peças de interface compartilhadas por todas as páginas.
import { api, sessao, encerrarSessao } from './api.js';

// ------------------------------------------------------------------ texto e formatos

/** Escapa texto antes de colocar em HTML (evita injeção de código). */
export function esc(valor) {
  return String(valor ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

/** Só permite links http(s). */
export function linkSeguro(url) {
  return /^https?:\/\//i.test(String(url || '')) ? url : '#';
}

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 });
const moedaCentavos = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export function dinheiro(valor, centavos = false) {
  if (valor === null || valor === undefined || valor === '') return '';
  return (centavos ? moedaCentavos : moeda).format(Number(valor));
}

export function salario(vaga) {
  const bolsa = vaga.contrato === 'ESTAGIO' || vaga.contrato === 'APRENDIZ';
  const prefixo = bolsa ? 'Bolsa ' : '';
  const { salarioMin: min, salarioMax: max } = vaga;
  if (min && max && Number(min) !== Number(max)) return `${prefixo}${dinheiro(min)} – ${Number(max).toLocaleString('pt-BR')}`;
  if (min || max) return prefixo + dinheiro(min || max);
  return 'A combinar';
}

/** Converte a data do Java (pode vir com microssegundos) em Date, de forma compatível com todos os navegadores. */
export function paraData(iso) {
  return new Date(String(iso).replace(/(\.\d{3})\d+/, '$1'));
}

export function dataCurta(iso) {
  if (!iso) return '';
  return paraData(iso).toLocaleDateString('pt-BR', { day: '2-digit', month: 'short', year: 'numeric' });
}

export function tempoAtras(iso) {
  if (!iso) return '';
  const dias = Math.floor((Date.now() - paraData(iso).getTime()) / 86400000);
  if (dias <= 0) return 'Publicada hoje';
  if (dias === 1) return 'Publicada ontem';
  if (dias < 30) return `Publicada há ${dias} dias`;
  return 'Publicada em ' + dataCurta(iso);
}

export function iniciais(nome) {
  const partes = String(nome || '?').trim().split(/\s+/).filter(Boolean);
  return ((partes[0] || '?')[0] + (partes[1] ? partes[1][0] : '')).toUpperCase();
}

const CORES_LOGO = [
  ['#14171F', '#FFFFFF'], ['#2346F5', '#FFFFFF'], ['#F5A524', '#14171F'],
  ['#E3E4DD', '#14171F'], ['#047857', '#FFFFFF'], ['#6D28D9', '#FFFFFF'],
];
export function corLogo(nome) {
  let soma = 0;
  for (const c of String(nome || '')) soma = (soma + c.charCodeAt(0)) % 997;
  return CORES_LOGO[soma % CORES_LOGO.length];
}

/** Evita repetir "Estágio · Estágio" quando nível e contrato têm o mesmo nome. */
export function contratoDiferente(v, cfg) {
  return rotulo(cfg.contratos, v.contrato) !== rotulo(cfg.niveis, v.nivel);
}

/** Logo da empresa: a imagem enviada por ela ou as iniciais coloridas. */
export function logoHtml(nome, logoUrl, tamanho = 44) {
  if (logoUrl && /^https?:\/\//i.test(logoUrl)) {
    return `<img class="logo-empresa logo-imagem" src="${esc(logoUrl)}" alt="Logo da ${esc(nome)}" width="${tamanho}" height="${tamanho}" loading="lazy">`;
  }
  const [fundo, texto] = corLogo(nome);
  return `<span class="logo-empresa" style="background:${fundo};color:${texto};width:${tamanho}px;height:${tamanho}px" aria-hidden="true">${esc(iniciais(nome))}</span>`;
}

export function local(v) {
  if (v.modelo === 'REMOTO' && !v.cidade) return 'Todo o Brasil';
  return [v.cidade, v.estado].filter(Boolean).join(', ');
}

// ------------------------------------------------------------------ ícones (SVG em linha)

const svg = (d, tamanho = 18, extra = '') =>
  `<svg width="${tamanho}" height="${tamanho}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" ${extra}>${d}</svg>`;

export const icone = {
  check: (cor = '#047857') => `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="${cor}" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20 6 9 17l-5-5"/></svg>`,
  local: () => svg('<path d="M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11Z"/><circle cx="12" cy="10" r="2.5"/>', 14),
  seta: () => svg('<path d="M5 12h14M13 6l6 6-6 6"/>'),
  voltar: () => svg('<path d="M19 12H5M11 18l-6-6 6-6"/>'),
  busca: () => svg('<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>', 18, 'stroke-width="2.2"'),
  fechar: () => svg('<path d="M18 6 6 18M6 6l12 12"/>', 20),
  externo: () => svg('<path d="M14 4h6v6"/><path d="M20 4 10 14"/><path d="M19 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1h5"/>', 16),
  compartilhar: () => svg('<circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="m8.6 13.5 6.8 4M15.4 6.5l-6.8 4"/>', 16),
  verificada: () => svg('<path d="M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5Z"/><path d="m9 12 2 2 4-4"/>', 15),
  arquivo: () => svg('<path d="M14 3H6a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8Z"/><path d="M14 3v5h5"/>', 20),
};

export const ICONES_AREA = {
  TECNOLOGIA: '<path d="m8 6-6 6 6 6"/><path d="m16 6 6 6-6 6"/>',
  DADOS: '<path d="M3 21h18"/><path d="M6 17v-5"/><path d="M11 17V7"/><path d="M16 17v-8"/><path d="M21 17V4"/>',
  DESIGN: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
  MARKETING: '<path d="M3 11v2a1 1 0 0 0 1 1h2l5 4V6L6 10H4a1 1 0 0 0-1 1Z"/><path d="M15 9a4 4 0 0 1 0 6"/><path d="M18 6a8 8 0 0 1 0 12"/>',
  VENDAS: '<path d="m3 17 6-6 4 4 8-8"/><path d="M15 7h6v6"/>',
  ADMINISTRATIVO: '<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><path d="M3 13h18"/>',
  FINANCEIRO: '<rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20"/><path d="M6 15h4"/>',
  ENGENHARIA: '<path d="M2 20h20"/><path d="M5 20V9l7-5 7 5v11"/><path d="M10 20v-6h4v6"/>',
};
export const iconeArea = (area) => svg(ICONES_AREA[area] || ICONES_AREA.TECNOLOGIA, 22);

const LOGO = (corTopo = '#14171F') => `<svg width="28" height="28" viewBox="0 0 24 24" aria-hidden="true"><rect x="1" y="14" width="6.5" height="9" rx="1.2" fill="#ABB9FB"/><rect x="8.75" y="8.5" width="6.5" height="14.5" rx="1.2" fill="#2346F5"/><rect x="16.5" y="2" width="6.5" height="21" rx="1.2" fill="${corTopo}"/></svg>`;

// ------------------------------------------------------------------ configuração (listas do back-end)

let configPromessa = null;
export function config() {
  if (!configPromessa) {
    configPromessa = api('/api/config').catch((erro) => {
      configPromessa = null;
      throw erro;
    });
  }
  return configPromessa;
}

/** Nome legível de um valor de enum, ex.: rotulo(cfg.niveis, 'ESTAGIO') -> 'Estágio'. */
export function rotulo(lista, valor) {
  const item = (lista || []).find((o) => o.valor === valor);
  return item ? item.nome : valor || '';
}

export function opcoesHtml(lista, selecionado, vazio) {
  const primeira = vazio ? `<option value="">${esc(vazio)}</option>` : '';
  return primeira + (lista || []).map((o) =>
    `<option value="${esc(o.valor)}"${o.valor === selecionado ? ' selected' : ''}>${esc(o.nome)}</option>`).join('');
}

export const ESTADOS = ['AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR',
  'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO'];
export const opcoesEstados = (selecionado, vazio = 'Estado') =>
  `<option value="">${esc(vazio)}</option>` + ESTADOS.map((uf) => `<option${uf === selecionado ? ' selected' : ''}>${uf}</option>`).join('');

// ------------------------------------------------------------------ topo e rodapé

export function painelDoPapel(papel) {
  return { CANDIDATO: '/painel-candidato.html', EMPRESA: '/painel-empresa.html', ADMIN: '/admin.html' }[papel] || '/';
}

/** Conta a visita (só totais por dia; sem cookie e sem identificar ninguém). Não conta o admin. */
function registrarVisita(s) {
  try {
    if (s && s.usuario && s.usuario.papel === 'ADMIN') return;
    if (/^(localhost|127\.)/.test(location.hostname)) return;
    const hoje = new Date().toLocaleDateString('sv-SE');
    let novoNoDia = false;
    let entrada = false;
    try {
      novoNoDia = localStorage.getItem('degrau.ultimaVisita') !== hoje;
      if (novoNoDia) localStorage.setItem('degrau.ultimaVisita', hoje);
      entrada = !sessionStorage.getItem('degrau.navegando');
      sessionStorage.setItem('degrau.navegando', '1');
    } catch { /* navegador sem armazenamento: conta só a visualização */ }
    let origem = new URLSearchParams(location.search).get('utm_source') || '';
    if (!origem && document.referrer) {
      const host = new URL(document.referrer).hostname;
      if (host !== location.hostname) origem = host;
    }
    fetch('/api/visitas', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ caminho: location.pathname, origem: origem.slice(0, 200), novoNoDia, entrada }),
      keepalive: true,
    }).catch(() => {});
  } catch { /* contador nunca pode quebrar a página */ }
}

export function montarPagina({ atual = '' } = {}) {
  const topo = document.getElementById('topo');
  const rodape = document.getElementById('rodape');
  const s = sessao();
  const marcado = (nome) => (atual === nome ? ' aria-current="page"' : '');
  registrarVisita(s);
  if (topo) {
    const acoes = s
      ? `<a class="botao botao-secundario" href="${painelDoPapel(s.usuario.papel)}">Meu painel</a>
         <button class="botao botao-link" type="button" id="botao-sair">Sair</button>`
      : `<a class="botao botao-secundario" href="/entrar.html">Entrar</a>
         <a class="botao botao-primario" href="/cadastro.html?tipo=empresa">Publicar vaga</a>`;
    topo.outerHTML = `
      <header class="topo"><div class="container">
        <a class="marca" href="/" aria-label="Degrau, página inicial">${LOGO()}<span>degrau</span></a>
        <nav class="nav-principal" aria-label="Principal">
          <a href="/vagas"${marcado('vagas')}>Vagas</a>
          <a href="/#como-funciona">Como funciona</a>
          <a href="/para-empresas"${marcado('empresas')}>Para empresas</a>
        </nav>
        <div class="acoes-topo">${acoes}</div>
      </div></header>`;
    const sairBotao = document.getElementById('botao-sair');
    if (sairBotao) {
      sairBotao.addEventListener('click', () => {
        encerrarSessao();
        window.location.href = '/';
      });
    }
  }
  if (rodape) {
    rodape.outerHTML = `
      <footer class="rodape"><div class="container">
        <div class="rodape-topo">
          <div class="rodape-marca">
            <a class="marca" href="/" aria-label="Degrau, página inicial">${LOGO('#FFFFFF')}<span>degrau</span></a>
            <p>Vagas de estágio, trainee, júnior e jovem aprendiz para quem está começando.</p>
          </div>
          <nav aria-label="Rodapé">
            <div><strong>Candidatos</strong><a href="/vagas">Buscar vagas</a><a href="/cadastro.html">Criar perfil</a><a href="/entrar.html">Entrar</a></div>
            <div><strong>Empresas</strong><a href="/cadastro.html?tipo=empresa">Publicar vaga</a><a href="/para-empresas">Planos de destaque</a></div>
            <div><strong>Degrau</strong><a href="/termos">Termos de uso</a><a href="/privacidade">Política de privacidade</a><a href="mailto:contato@degrau.com.br">Contato</a></div>
          </nav>
        </div>
        <div class="rodape-base"><span>© ${new Date().getFullYear()} Degrau. Todos os direitos reservados.</span><span>Feito em Belo Horizonte, MG</span></div>
      </div></footer>`;
  }
  if (!document.getElementById('avisos')) {
    const avisos = document.createElement('div');
    avisos.id = 'avisos';
    avisos.className = 'avisos';
    avisos.setAttribute('role', 'status');
    avisos.setAttribute('aria-live', 'polite');
    document.body.appendChild(avisos);
  }
  return s;
}

/** Exige login (e o tipo de conta certo). Sem login, manda para a página de entrar e volta depois. */
export function exigirLogin(papel) {
  const s = sessao();
  if (!s) {
    window.location.replace('/entrar.html?voltar=' + encodeURIComponent(location.pathname + location.search + location.hash));
    return null;
  }
  if (papel && s.usuario.papel !== papel) {
    window.location.replace(painelDoPapel(s.usuario.papel));
    return null;
  }
  return s;
}

// ------------------------------------------------------------------ avisos e modal

export function avisar(mensagem, tipo = '') {
  const caixa = document.getElementById('avisos');
  if (!caixa) return;
  const item = document.createElement('div');
  item.className = 'aviso ' + tipo;
  item.textContent = mensagem;
  caixa.appendChild(item);
  setTimeout(() => item.remove(), 4500);
}

export function abrirModal({ titulo, html }) {
  const anterior = document.activeElement;
  const fundo = document.createElement('div');
  fundo.className = 'modal-fundo';
  fundo.innerHTML = `
    <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-titulo">
      <div class="modal-cabecalho">
        <h2 id="modal-titulo">${esc(titulo)}</h2>
        <button class="fechar" type="button" aria-label="Fechar">${icone.fechar()}</button>
      </div>
      <div class="modal-corpo">${html}</div>
    </div>`;
  document.body.appendChild(fundo);
  document.body.style.overflow = 'hidden';
  const fechar = () => {
    fundo.remove();
    document.body.style.overflow = '';
    document.removeEventListener('keydown', aoTeclar);
    if (anterior && anterior.focus) anterior.focus();
  };
  const aoTeclar = (e) => { if (e.key === 'Escape') fechar(); };
  document.addEventListener('keydown', aoTeclar);
  fundo.addEventListener('click', (e) => { if (e.target === fundo) fechar(); });
  fundo.querySelector('.fechar').addEventListener('click', fechar);
  const primeiro = fundo.querySelector('.modal-corpo input, .modal-corpo textarea, .modal-corpo select, .modal-corpo button');
  (primeiro || fundo.querySelector('.fechar')).focus();
  return { elemento: fundo.querySelector('.modal'), fechar };
}

export function confirmar({ titulo, texto, botao = 'Confirmar', perigo = false }) {
  return new Promise((resolver) => {
    const { elemento, fechar } = abrirModal({
      titulo,
      html: `<p style="color:var(--suave);line-height:1.6">${esc(texto)}</p>
        <div class="acoes-form" style="margin-top:20px">
          <button class="botao ${perigo ? 'botao-perigo' : 'botao-primario'}" type="button" data-sim>${esc(botao)}</button>
          <button class="botao botao-secundario" type="button" data-nao>Cancelar</button>
        </div>`,
    });
    elemento.querySelector('[data-sim]').addEventListener('click', () => { fechar(); resolver(true); });
    elemento.querySelector('[data-nao]').addEventListener('click', () => { fechar(); resolver(false); });
  });
}

// ------------------------------------------------------------------ formulários

/** Lê os campos de um formulário. Texto vazio vira null; type=number vira número; checkbox vira true/false. */
export function lerFormulario(form) {
  const dados = {};
  for (const el of form.elements) {
    if (!el.name || el.disabled || el.type === 'submit' || el.type === 'button' || el.type === 'file') continue;
    if (el.type === 'checkbox') { dados[el.name] = el.checked; continue; }
    if (el.type === 'radio') { if (el.checked) dados[el.name] = el.value; continue; }
    const valor = el.value.trim();
    if (valor === '') { dados[el.name] = null; continue; }
    dados[el.name] = el.type === 'number' ? Number(valor) : valor;
  }
  return dados;
}

export function preencherFormulario(form, dados) {
  for (const el of form.elements) {
    if (!el.name || !(el.name in dados) || el.type === 'file') continue;
    const valor = dados[el.name];
    if (el.type === 'checkbox') el.checked = Boolean(valor);
    else el.value = valor === null || valor === undefined ? '' : valor;
  }
}

export function limparErros(form) {
  form.querySelectorAll('.campo.erro').forEach((c) => c.classList.remove('erro'));
  form.querySelectorAll('.msg-erro').forEach((m) => m.remove());
  const alerta = form.querySelector('[data-alerta]');
  if (alerta) { alerta.hidden = true; alerta.textContent = ''; }
}

export function mostrarErros(form, erro) {
  limparErros(form);
  const campos = erro.campos || {};
  for (const [nome, mensagem] of Object.entries(campos)) {
    const el = form.elements[nome];
    const campo = el && el.closest ? el.closest('.campo') : null;
    if (campo) {
      campo.classList.add('erro');
      const msg = document.createElement('span');
      msg.className = 'msg-erro';
      msg.textContent = mensagem;
      campo.appendChild(msg);
    }
  }
  const alerta = form.querySelector('[data-alerta]');
  if (alerta) {
    alerta.textContent = erro.message;
    alerta.hidden = false;
    alerta.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  } else {
    avisar(erro.message, 'erro');
  }
}

/** Liga um formulário a uma ação assíncrona, com botão "carregando" e exibição de erros. */
export function aoEnviar(form, acao) {
  form.addEventListener('submit', async (evento) => {
    evento.preventDefault();
    const botao = form.querySelector('[type="submit"]');
    const textoOriginal = botao ? botao.textContent : '';
    limparErros(form);
    if (botao) { botao.disabled = true; botao.textContent = 'Aguarde...'; }
    try {
      await acao(lerFormulario(form));
    } catch (erro) {
      mostrarErros(form, erro);
    } finally {
      if (botao && document.body.contains(botao)) { botao.disabled = false; botao.textContent = textoOriginal; }
    }
  });
}

// ------------------------------------------------------------------ vagas

export function cartaoVaga(v, cfg) {
  const tags = (v.tecnologias || []).slice(0, 3).map((t) => `<span class="tag">${esc(t)}</span>`).join('');
  return `
    <article class="cartao cartao-vaga${v.destaque ? ' em-destaque' : ''}">
      <div class="cartao-vaga-topo">
        ${logoHtml(v.empresaNome, v.empresaLogo)}
        ${v.destaque ? '<span class="selo selo-destaque">Destaque</span>' : `<span class="meta">${esc(tempoAtras(v.criadaEm))}</span>`}
      </div>
      <div>
        <h3><a href="${esc(v.url || '/vaga/' + v.id)}">${esc(v.titulo)}</a></h3>
        <span class="empresa">${esc(v.empresaNome)}${v.empresaVerificada ? ` <span class="verificada">${icone.verificada()}Verificada</span>` : ''}</span>
      </div>
      <div class="meta">
        <span>${esc(rotulo(cfg.niveis, v.nivel))} · ${esc(rotulo(cfg.modelos, v.modelo))}</span>
        <span>${icone.local()}${esc(local(v))}</span>
      </div>
      ${tags ? `<div class="tags">${tags}</div>` : ''}
      <div class="cartao-vaga-rodape">
        <span class="salario">${esc(salario(v))}</span>
        <span class="ver-vaga">Ver vaga</span>
      </div>
    </article>`;
}

export function linhaVaga(v, cfg) {
  const tags = (v.tecnologias || []).slice(0, 5).map((t) => `<span class="tag">${esc(t)}</span>`).join('');
  return `
    <article class="cartao cartao-vaga linha-vaga${v.destaque ? ' em-destaque' : ''}">
      ${logoHtml(v.empresaNome, v.empresaLogo)}
      <div class="corpo">
        <div>
          <h3><a href="${esc(v.url || '/vaga/' + v.id)}">${esc(v.titulo)}</a></h3>
          <span class="empresa">${esc(v.empresaNome)}${v.empresaVerificada ? ` <span class="verificada">${icone.verificada()}Verificada</span>` : ''}</span>
        </div>
        <div class="meta">
          <span>${esc(rotulo(cfg.niveis, v.nivel))}</span>
          <span>${esc(rotulo(cfg.modelos, v.modelo))}</span>
          ${contratoDiferente(v, cfg) ? `<span>${esc(rotulo(cfg.contratos, v.contrato))}</span>` : ''}
          <span>${icone.local()}${esc(local(v))}</span>
        </div>
        ${tags ? `<div class="tags">${tags}</div>` : ''}
      </div>
      <div class="lado">
        ${v.destaque ? '<span class="selo selo-destaque">Destaque</span>' : ''}
        <span class="salario">${esc(salario(v))}</span>
        <span class="meta">${esc(tempoAtras(v.criadaEm))}</span>
      </div>
    </article>`;
}

// ------------------------------------------------------------------ arquivos

/** Baixa um arquivo protegido (precisa do token) e abre em nova aba ou salva. */
export async function baixar(caminho, nomePadrao) {
  try {
    const resposta = await api(caminho, { bruto: true });
    const blob = await resposta.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = nomeDoArquivo(resposta) || nomePadrao;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 30000);
  } catch (erro) {
    avisar(erro.message, 'erro');
  }
}

function nomeDoArquivo(resposta) {
  const cabecalho = resposta.headers.get('Content-Disposition') || '';
  const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(cabecalho);
  if (utf8) return decodeURIComponent(utf8[1]);
  const simples = /filename="?([^";]+)"?/i.exec(cabecalho);
  return simples ? simples[1] : null;
}

// ------------------------------------------------------------------ abas (painéis)

/** Abas controladas pelo endereço (#aba). Chama aoTrocar(nome) sempre que muda. */
export function abas(container, aoTrocar) {
  const botoes = [...container.querySelectorAll('[role="tab"]')];
  const ativar = (nome, atualizarEndereco = true) => {
    const alvo = botoes.find((b) => b.dataset.aba === nome) || botoes[0];
    for (const b of botoes) {
      const ativo = b === alvo;
      b.setAttribute('aria-selected', String(ativo));
      b.tabIndex = ativo ? 0 : -1;
      const painel = document.getElementById(b.getAttribute('aria-controls'));
      if (painel) painel.hidden = !ativo;
    }
    if (atualizarEndereco) history.replaceState(null, '', '#' + alvo.dataset.aba);
    aoTrocar(alvo.dataset.aba);
  };
  botoes.forEach((b, i) => {
    b.addEventListener('click', () => ativar(b.dataset.aba));
    b.addEventListener('keydown', (e) => {
      if (e.key !== 'ArrowRight' && e.key !== 'ArrowLeft') return;
      const proximo = botoes[(i + (e.key === 'ArrowRight' ? 1 : botoes.length - 1)) % botoes.length];
      proximo.focus();
      ativar(proximo.dataset.aba);
    });
  });
  const inicial = location.hash.replace('#', '').split('-')[0];
  ativar(inicial || botoes[0].dataset.aba, false);
  window.addEventListener('hashchange', () => {
    const nome = location.hash.replace('#', '').split('-')[0];
    if (nome && botoes.some((b) => b.dataset.aba === nome)) ativar(nome, false);
  });
  return ativar;
}
