import { api } from '../api.js';
import {
  montarPagina, exigirLogin, config, esc, rotulo, dataCurta, abas, aoEnviar, avisar, confirmar, abrirModal,
  preencherFormulario, dinheiro, local,
} from '../ui.js';
import { formVagaHtml } from '../form-vaga.js';
import { contaHtml, ligarConta } from '../conta.js';

const s = exigirLogin('ADMIN');
let cfg;
let trocarAba;
let editando = null;
let pagina = 0;

async function iniciar() {
  cfg = await config();
  trocarAba = abas(document.querySelector('.abas'), (aba) => {
    if (aba !== 'curada') {
      editando = null;
      document.getElementById('aba-curada').textContent = 'Adicionar vaga';
    }
    if (aba === 'resumo') carregarResumo();
    if (aba === 'vagas') carregarVagas();
    if (aba === 'curada') prepararCurada();
    if (aba === 'importador') carregarImportador();
    if (aba === 'empresas') carregarEmpresas();
    if (aba === 'pagamentos') carregarPagamentos();
    if (aba === 'conta') {
      const p = document.getElementById('painel-conta');
      if (!p.innerHTML) { p.innerHTML = contaHtml(s.usuario.email); ligarConta(p); }
    }
  });
  document.getElementById('atalho-curada').addEventListener('click', (e) => { e.preventDefault(); editando = null; trocarAba('curada'); });
}

const erroHtml = (erro) => `<div class="vazio"><strong>Não foi possível carregar.</strong><span>${esc(erro.message)}</span></div>`;

async function carregarResumo() {
  const painel = document.getElementById('painel-resumo');
  try {
    const [r, e] = await Promise.all([api('/api/admin/resumo'), api('/api/admin/estatisticas')]);
    painel.innerHTML = visitasHtml(e) + `
      <div class="numeros">
        <div class="numero-cartao"><strong>${r.candidatos}</strong><span>candidatos</span></div>
        <div class="numero-cartao"><strong>${r.empresas}</strong><span>empresas</span></div>
        <div class="numero-cartao"><strong>${r.vagasAtivas}</strong><span>vagas no ar (de ${r.vagasTotal})</span></div>
        <div class="numero-cartao"><strong>${r.candidaturas}</strong><span>candidaturas</span></div>
        <div class="numero-cartao"><strong>${esc(dinheiro(r.receita, true))}</strong><span>receita com destaques</span></div>
      </div>
      <div class="cartao" style="display:flex;flex-direction:column;gap:10px">
        <h2 style="font-size:20px">Próximos passos para crescer</h2>
        <ul class="lista-check">
          <li>Adicione vagas de empresas que ainda não estão aqui, com o link da candidatura original.</li>
          <li>Cadastre páginas de carreira no Importador: as vagas novas chegam sozinhas todo dia para você revisar.</li>
          <li>Verifique as empresas novas na aba Empresas para dar o selo de confiança.</li>
          <li>Divulgue as vagas em destaque em grupos de faculdades e no LinkedIn.</li>
        </ul>
      </div>`;
  } catch (erro) {
    painel.innerHTML = erroHtml(erro);
  }
}

function visitasHtml(e) {
  const dias = e.porDia;
  const soma = (lista, campo) => lista.reduce((t, d) => t + d[campo], 0);
  const hoje = dias[dias.length - 1] || { visitantes: 0, visualizacoes: 0 };
  const ultimos7 = dias.slice(-7);
  const maior = Math.max(1, ...dias.map((d) => d.visitantes));
  const barras = dias.map((d) => {
    const [, mes, dia] = d.dia.split('-');
    const altura = Math.round((d.visitantes / maior) * 100);
    return `<div title="${dia}/${mes}: ${d.visitantes} visitantes, ${d.visualizacoes} páginas vistas, ${d.cliques} cliques para candidatura"
      style="flex:1;display:flex;flex-direction:column;justify-content:flex-end;height:100%">
      <div style="height:${Math.max(altura, d.visitantes ? 4 : 1)}%;background:${d.visitantes ? 'var(--destaque)' : 'var(--linha)'};border-radius:3px 3px 0 0"></div></div>`;
  }).join('');
  const lista = (itens, vazio, rotular) => (itens.length
    ? `<ol style="margin:0;padding-left:20px;display:flex;flex-direction:column;gap:6px">${itens.map((i) =>
      `<li style="display:flex;justify-content:space-between;gap:12px"><span style="overflow-wrap:anywhere">${esc(rotular(i.chave))}</span><strong>${i.total}</strong></li>`).join('')}</ol>`
    : `<p class="nota">${vazio}</p>`);
  const pagina = (c) => (c === '/' ? 'Página inicial' : c);
  const origem = (c) => (c === 'direto' ? 'Direto (digitou o endereço, WhatsApp, apps)' : c);
  return `
    <h2 style="font-size:20px;margin-bottom:12px">Visitas</h2>
    <div class="numeros">
      <div class="numero-cartao"><strong>${hoje.visitantes}</strong><span>visitantes hoje</span></div>
      <div class="numero-cartao"><strong>${soma(ultimos7, 'visitantes')}</strong><span>visitantes em 7 dias</span></div>
      <div class="numero-cartao"><strong>${soma(dias, 'visitantes')}</strong><span>visitantes em 30 dias</span></div>
      <div class="numero-cartao"><strong>${soma(dias, 'visualizacoes')}</strong><span>páginas vistas em 30 dias</span></div>
      <div class="numero-cartao"><strong>${soma(ultimos7, 'cliques')}</strong><span>cliques para candidatura em 7 dias</span></div>
      <div class="numero-cartao"><strong>${soma(dias, 'cliques')}</strong><span>cliques para candidatura em 30 dias</span></div>
      <div class="numero-cartao"><strong>${e.cadastros7Dias}</strong><span>cadastros em 7 dias</span></div>
      <div class="numero-cartao"><strong>${e.candidaturas7Dias}</strong><span>candidaturas em 7 dias</span></div>
      <div class="numero-cartao"><strong>${e.destaquesPagos30Dias}</strong><span>destaques pagos em 30 dias</span></div>
    </div>
    <div class="cartao" style="display:flex;flex-direction:column;gap:10px;margin:16px 0">
      <h3 style="font-size:16px">Visitantes por dia (últimos 30 dias)</h3>
      <div style="display:flex;align-items:flex-end;gap:3px;height:120px" role="img" aria-label="Gráfico de visitantes por dia">${barras}</div>
      <p class="nota">Passe o mouse (ou toque) numa barra para ver o dia. Suas próprias visitas como admin não contam.</p>
    </div>
    <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,280px),1fr));gap:16px;margin-bottom:24px">
      <div class="cartao" style="display:flex;flex-direction:column;gap:10px"><h3 style="font-size:16px">Páginas mais vistas (30 dias)</h3>
        ${lista(e.paginas, 'Ainda sem visitas.', pagina)}</div>
      <div class="cartao" style="display:flex;flex-direction:column;gap:10px"><h3 style="font-size:16px">De onde as pessoas vêm (30 dias)</h3>
        ${lista(e.origens, 'Ainda sem visitas.', origem)}</div>
      <div class="cartao" style="display:flex;flex-direction:column;gap:10px"><h3 style="font-size:16px">Vagas mais clicadas</h3>
        <p class="nota" style="margin:0">Cliques em "Candidatar no site da empresa", desde a publicação.</p>
        ${(e.maisClicadas || []).length
          ? `<ol style="margin:0;padding-left:20px;display:flex;flex-direction:column;gap:6px">${e.maisClicadas.map((v) =>
            `<li style="display:flex;justify-content:space-between;gap:12px"><span style="overflow-wrap:anywhere"><a href="${esc(v.url)}" target="_blank" rel="noopener">${esc(v.titulo)}</a> <span class="nota">${esc(v.empresa)}</span></span><strong>${v.cliques}</strong></li>`).join('')}</ol>`
          : '<p class="nota">Ninguém clicou para se candidatar ainda.</p>'}</div>
    </div>
    <h2 style="font-size:20px;margin-bottom:12px">Plataforma</h2>`;
}

async function carregarVagas() {
  const painel = document.getElementById('painel-vagas');
  try {
    const r = await api('/api/admin/vagas?pagina=' + pagina);
    if (!r.itens.length) {
      painel.innerHTML = '<div class="vazio"><strong>Nenhuma vaga na plataforma ainda.</strong></div>';
      return;
    }
    painel.innerHTML = `
      <div class="tabela-caixa"><table class="tabela">
        <thead><tr><th>Vaga</th><th>Empresa</th><th>Situação</th><th>Visitas</th><th>Publicada</th><th>Ações</th></tr></thead>
        <tbody>${r.itens.map((v) => `
          <tr>
            <td><a class="titulo-celula" href="${esc(v.url)}" style="text-decoration:none">${esc(v.titulo)}</a><br><span class="nota">${esc(rotulo(cfg.niveis, v.nivel))} · ${esc(local(v))}</span></td>
            <td>${esc(v.empresaNome)}${v.curada ? ' <span class="selo selo-azul">Outro site</span>' : ''}</td>
            <td><span class="selo ${v.publica ? 'selo-verde' : 'selo-cinza'}">${v.publica ? 'No ar' : esc(rotulo(cfg.statusVaga, v.status))}</span>${v.destaque ? ' <span class="selo selo-destaque">Destaque</span>' : ''}</td>
            <td>${v.visualizacoes}${v.externa ? ` / ${v.cliques} cliques` : ''}</td>
            <td>${esc(dataCurta(v.criadaEm))}</td>
            <td><div class="acoes-celula">
              <button class="botao botao-secundario botao-pequeno" type="button" data-acao="editar" data-id="${v.id}">Editar</button>
              ${v.destaque
                ? `<button class="botao botao-secundario botao-pequeno" type="button" data-acao="tirar-destaque" data-id="${v.id}">Tirar destaque</button>`
                : `<button class="botao botao-secundario botao-pequeno" type="button" data-acao="destacar" data-id="${v.id}">Destacar</button>`}
              ${v.status === 'REMOVIDA'
                ? `<button class="botao botao-secundario botao-pequeno" type="button" data-acao="restaurar" data-id="${v.id}">Restaurar</button>`
                : `<button class="botao botao-perigo botao-pequeno" type="button" data-acao="remover" data-id="${v.id}">Remover</button>`}
            </div></td>
          </tr>`).join('')}</tbody>
      </table></div>
      <nav class="paginacao" aria-label="Páginas">
        <button class="botao botao-secundario botao-pequeno" type="button" data-pagina="-1" ${r.pagina === 0 ? 'disabled' : ''}>Anterior</button>
        <span class="nota">Página ${r.pagina + 1} de ${Math.max(r.totalPaginas, 1)}</span>
        <button class="botao botao-secundario botao-pequeno" type="button" data-pagina="1" ${r.pagina + 1 >= r.totalPaginas ? 'disabled' : ''}>Próxima</button>
      </nav>`;
    painel.querySelectorAll('[data-acao]').forEach((b) => b.addEventListener('click', () => acaoVaga(b.dataset.acao, Number(b.dataset.id))));
    painel.querySelectorAll('[data-pagina]').forEach((b) => b.addEventListener('click', () => { pagina += Number(b.dataset.pagina); carregarVagas(); }));
  } catch (erro) {
    painel.innerHTML = erroHtml(erro);
  }
}

async function acaoVaga(acao, id) {
  try {
    if (acao === 'editar') { editando = id; trocarAba('curada'); return; }
    if (acao === 'destacar') { abrirDestaqueManual(id); return; }
    if (acao === 'tirar-destaque') { await api(`/api/admin/vagas/${id}/destaque`, { metodo: 'DELETE' }); avisar('Destaque removido.'); }
    if (acao === 'remover') {
      const ok = await confirmar({ titulo: 'Remover vaga?', texto: 'A vaga sai do ar e a empresa vê o aviso de remoção pela moderação.', botao: 'Remover', perigo: true });
      if (!ok) return;
      await api(`/api/admin/vagas/${id}/status`, { metodo: 'PATCH', corpo: { status: 'REMOVIDA' } });
      avisar('Vaga removida.');
    }
    if (acao === 'restaurar') { await api(`/api/admin/vagas/${id}/status`, { metodo: 'PATCH', corpo: { status: 'ATIVA' } }); avisar('Vaga restaurada.'); }
    carregarVagas();
  } catch (erro) {
    avisar(erro.message, 'erro');
  }
}

function abrirDestaqueManual(id) {
  const { elemento, fechar } = abrirModal({
    titulo: 'Destacar sem cobrança',
    html: `
      <form class="formulario" id="form-destaque-admin" novalidate>
        <p class="nota">Use para parceiros ou cortesias. O destaque soma ao tempo que a vaga já tiver.</p>
        <div class="alerta alerta-erro" data-alerta hidden></div>
        <div class="campo"><label for="d-dias">Dias de destaque</label><input id="d-dias" name="dias" type="number" min="1" max="365" value="7" required></div>
        <div class="acoes-form"><button class="botao botao-primario" type="submit">Destacar</button><button class="botao botao-secundario" type="button" data-cancelar>Cancelar</button></div>
      </form>`,
  });
  elemento.querySelector('[data-cancelar]').addEventListener('click', fechar);
  aoEnviar(elemento.querySelector('#form-destaque-admin'), async (dados) => {
    await api(`/api/admin/vagas/${id}/destaque`, { metodo: 'POST', corpo: { dias: dados.dias } });
    fechar();
    avisar('Vaga destacada.', 'ok');
    carregarVagas();
  });
}

async function prepararCurada() {
  const painel = document.getElementById('painel-curada');
  document.getElementById('aba-curada').textContent = editando ? 'Editar vaga' : 'Adicionar vaga';
  painel.innerHTML = `
    <div><h2 style="font-size:22px">${editando ? 'Editar vaga' : 'Adicionar vaga'}</h2>
    <p class="nota" style="margin-top:4px">${editando ? 'Edite qualquer vaga da plataforma.' : 'Encontrou uma boa vaga de início de carreira em outro site? Publique aqui com o link da candidatura original. É assim que o site fica útil desde o primeiro dia.'}</p></div>
    ${editando ? '' : `
    <div class="cartao" style="display:flex;flex-direction:column;gap:10px">
      <h3 style="font-size:16px">Preencher pelo link</h3>
      <p class="nota">Cole o link da vaga no site da empresa (iFood, Nubank, Gupy, Greenhouse, Lever...). O Degrau lê a página e preenche o formulário para você revisar.</p>
      <form id="form-link" class="formulario" novalidate style="display:flex;gap:8px;flex-wrap:wrap;align-items:flex-end">
        <div class="campo" style="flex:1;min-width:220px;margin:0"><label for="l-url" class="sr-only">Link da vaga</label>
          <input id="l-url" name="url" type="url" maxlength="500" placeholder="https://..." required></div>
        <button class="botao botao-primario" type="submit">Preencher</button>
      </form>
      <div id="avisos-link"></div>
      <p class="nota" style="border-top:1px solid var(--linha);padding-top:10px">Todo dia às 7h30 o Degrau confere os links das vagas adicionadas por você e tira do ar as que a empresa encerrou.
        <button class="botao botao-link" type="button" id="conferir-links">Conferir agora</button></p>
      <div id="resultado-conferencia"></div>
    </div>`}
    ${formVagaHtml(cfg, { admin: true, edicao: Boolean(editando) })}`;
  const form = document.getElementById('form-vaga');
  if (!editando) ligarPreenchimento(form);
  if (editando) {
    try {
      const vaga = await api('/api/admin/vagas/' + editando);
      preencherFormulario(form, vaga);
      if (!vaga.linkExterno) form.elements.linkExterno.required = false;
    } catch (erro) {
      avisar(erro.message, 'erro');
    }
    form.querySelector('[data-cancelar]').addEventListener('click', () => trocarAba('vagas'));
  }
  aoEnviar(form, async (dados) => {
    if (editando) {
      await api('/api/admin/vagas/' + editando, { metodo: 'PUT', corpo: dados });
      avisar('Vaga atualizada.', 'ok');
    } else {
      await api('/api/admin/vagas', { metodo: 'POST', corpo: dados });
      avisar('Vaga publicada.', 'ok');
    }
    trocarAba('vagas');
  });
}

function ligarPreenchimento(form) {
  const formLink = document.getElementById('form-link');
  const avisos = document.getElementById('avisos-link');
  formLink.addEventListener('submit', async (evento) => {
    evento.preventDefault();
    const botao = formLink.querySelector('button');
    const url = formLink.elements.url.value.trim();
    if (!url) { avisar('Cole o link da vaga.', 'erro'); return; }
    botao.disabled = true; botao.textContent = 'Lendo a página...';
    avisos.innerHTML = '';
    try {
      const v = await api('/api/admin/curadoria/ler', { metodo: 'POST', corpo: { url } });
      form.reset();
      preencherFormulario(form, v);
      avisos.innerHTML = `<div class="alerta" style="display:block;background:var(--destaque-claro)"><strong>Formulário preenchido${v.dadosEstruturados ? '' : ' em parte'}.</strong>
        <ul style="margin:6px 0 0;padding-left:18px">${(v.avisos || []).map((a) => `<li>${esc(a)}</li>`).join('')}</ul></div>`;
      form.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } catch (erro) {
      avisos.innerHTML = `<div class="alerta alerta-erro" style="display:block">${esc(erro.message)}</div>`;
    } finally {
      botao.disabled = false; botao.textContent = 'Preencher';
    }
  });
  document.getElementById('conferir-links').addEventListener('click', async (evento) => {
    const botao = evento.currentTarget;
    const caixa = document.getElementById('resultado-conferencia');
    botao.disabled = true; botao.textContent = 'Conferindo (pode levar alguns minutos)...';
    try {
      const r = await api('/api/admin/curadoria/conferir', { metodo: 'POST' });
      caixa.innerHTML = `<p class="nota">${r.conferidas} vaga(s) conferida(s)${r.semResposta ? `, ${r.semResposta} sem resposta do site (continuam no ar)` : ''}.
        ${r.encerradas.length ? `Tiradas do ar: ${r.encerradas.length}.` : 'Nenhuma encerrada.'}</p>
        ${r.encerradas.length ? `<ul style="margin:0;padding-left:18px">${r.encerradas.map((e) => `<li>${esc(e.titulo)} (${esc(e.empresa)}): ${esc(e.motivo)}</li>`).join('')}</ul>` : ''}`;
    } catch (erro) {
      caixa.innerHTML = `<div class="alerta alerta-erro" style="display:block">${esc(erro.message)}</div>`;
    } finally {
      botao.disabled = false; botao.textContent = 'Conferir agora';
    }
  });
}

// ------------------------------------------------------------------ importador automático

const SISTEMAS = { GREENHOUSE: 'Greenhouse', LEVER: 'Lever' };

async function carregarImportador() {
  const painel = document.getElementById('painel-importador');
  try {
    const [fila, fontes] = await Promise.all([api('/api/admin/importador/fila'), api('/api/admin/importador/fontes')]);
    painel.innerHTML = `
      <div class="painel-topo" style="margin:0">
        <div><h2 style="font-size:22px">Importador automático</h2>
        <p class="nota" style="margin-top:4px;max-width:640px">Cadastre a página de carreiras de empresas que usam Greenhouse ou Lever. Todo dia às 6h o Degrau busca as vagas de estágio, aprendiz, trainee e júnior, coloca na fila abaixo e tira do ar as que a empresa encerrou.</p></div>
        <div class="acoes-celula">
          <button class="botao botao-secundario" type="button" id="buscar-todas" ${fontes.length ? '' : 'disabled'}>Buscar agora</button>
          <button class="botao botao-primario" type="button" id="nova-fonte">Adicionar empresa</button>
        </div>
      </div>
      <h3 style="font-size:18px">Fila de revisão (${fila.length})</h3>
      ${fila.length ? `<div class="tabela-caixa"><table class="tabela">
        <thead><tr><th>Vaga</th><th>Detalhes</th><th>Ações</th></tr></thead>
        <tbody>${fila.map((v) => `
          <tr>
            <td style="max-width:380px"><a class="titulo-celula" href="${esc(v.link)}" target="_blank" rel="noopener nofollow" style="text-decoration:none">${esc(v.titulo)}</a>
              <br><span class="nota">${esc(v.empresaNome)}</span>
              <p class="nota" style="margin-top:6px;white-space:pre-line">${esc(v.resumo)}</p></td>
            <td><span class="selo selo-azul">${esc(rotulo(cfg.niveis, v.nivel))}</span>
              <br><span class="nota">${esc(rotulo(cfg.modelos, v.modelo))} · ${esc(v.cidade ? `${v.cidade}, ${v.estado}` : (v.localTexto || 'local não informado'))}</span>
              <br><span class="nota">${esc(rotulo(cfg.areas, v.area))}${v.tecnologias ? ' · ' + esc(v.tecnologias) : ''}</span></td>
            <td><div class="acoes-celula">
              ${v.completa
                ? `<button class="botao botao-primario botao-pequeno" type="button" data-fila="publicar" data-id="${v.id}">Publicar</button>`
                : `<span class="nota" title="Sem cidade e estado: publique pela aba Adicionar vaga">Sem cidade</span>`}
              <button class="botao botao-secundario botao-pequeno" type="button" data-fila="ignorar" data-id="${v.id}">Ignorar</button>
            </div></td>
          </tr>`).join('')}</tbody>
      </table></div>` : `<div class="vazio"><strong>Nenhuma vaga esperando revisão.</strong><span>${fontes.length ? 'As vagas novas aparecem aqui depois da busca diária.' : 'Adicione a primeira empresa para começar.'}</span></div>`}
      <h3 style="font-size:18px">Empresas cadastradas (${fontes.length})</h3>
      ${fontes.length ? `<div class="tabela-caixa"><table class="tabela">
        <thead><tr><th>Empresa</th><th>Última busca</th><th>Vagas</th><th>Ações</th></tr></thead>
        <tbody>${fontes.map((f) => `
          <tr>
            <td class="titulo-celula">${esc(f.empresaNome)}${f.ativa ? '' : ' <span class="selo selo-cinza">Pausada</span>'}
              <br><a class="nota" href="${esc(f.pagina)}" target="_blank" rel="noopener nofollow">${esc(SISTEMAS[f.tipo])}: ${esc(f.identificador)}</a>${f.somenteBrasil ? '' : ' <span class="nota">· qualquer local</span>'}</td>
            <td><span class="nota">${f.ultimaExecucao ? esc(dataCurta(f.ultimaExecucao)) + ' — ' : ''}${esc(f.ultimoResultado || 'ainda não buscou')}</span></td>
            <td>${f.pendentes} na fila<br><span class="nota">${f.publicadas} publicadas</span></td>
            <td><div class="acoes-celula">
              <button class="botao botao-secundario botao-pequeno" type="button" data-fonte="buscar" data-id="${f.id}">Buscar</button>
              <button class="botao botao-secundario botao-pequeno" type="button" data-fonte="${f.ativa ? 'pausar' : 'ativar'}" data-id="${f.id}">${f.ativa ? 'Pausar' : 'Ativar'}</button>
              <button class="botao botao-perigo botao-pequeno" type="button" data-fonte="remover" data-id="${f.id}">Remover</button>
            </div></td>
          </tr>`).join('')}</tbody>
      </table></div>` : ''}`;
    painel.querySelector('#nova-fonte').addEventListener('click', abrirNovaFonte);
    painel.querySelector('#buscar-todas').addEventListener('click', async (e) => {
      e.target.disabled = true;
      e.target.textContent = 'Buscando...';
      try {
        const r = await api('/api/admin/importador/executar', { metodo: 'POST' });
        const novas = r.reduce((t, x) => t + x.novas, 0);
        avisar(`Busca concluída: ${novas} vaga(s) nova(s) na fila.`, 'ok');
      } catch (erro) { avisar(erro.message, 'erro'); }
      carregarImportador();
    });
    painel.querySelectorAll('[data-fila]').forEach((b) => b.addEventListener('click', () => acaoFila(b.dataset.fila, Number(b.dataset.id), b)));
    painel.querySelectorAll('[data-fonte]').forEach((b) => b.addEventListener('click', () => acaoFonte(b.dataset.fonte, Number(b.dataset.id), b)));
  } catch (erro) {
    painel.innerHTML = erroHtml(erro);
  }
}

async function acaoFila(acao, id, botao) {
  botao.disabled = true;
  try {
    if (acao === 'publicar') {
      await api(`/api/admin/importador/fila/${id}/publicar`, { metodo: 'POST' });
      avisar('Vaga publicada. Para ajustar algo, edite na aba Vagas.', 'ok');
    } else {
      await api(`/api/admin/importador/fila/${id}/ignorar`, { metodo: 'POST' });
      avisar('Vaga ignorada.');
    }
  } catch (erro) { avisar(erro.message, 'erro'); }
  carregarImportador();
}

async function acaoFonte(acao, id, botao) {
  try {
    if (acao === 'buscar') {
      botao.disabled = true;
      botao.textContent = 'Buscando...';
      const r = await api(`/api/admin/importador/fontes/${id}/executar`, { metodo: 'POST' });
      avisar(r.resumo, 'ok');
    }
    if (acao === 'pausar' || acao === 'ativar') {
      await api(`/api/admin/importador/fontes/${id}`, { metodo: 'PATCH', corpo: { ativa: acao === 'ativar' } });
    }
    if (acao === 'remover') {
      const ok = await confirmar({ titulo: 'Remover empresa do importador?', texto: 'A fila dessa empresa é apagada. As vagas já publicadas continuam no ar; encerre na aba Vagas se quiser.', botao: 'Remover', perigo: true });
      if (!ok) return;
      await api(`/api/admin/importador/fontes/${id}`, { metodo: 'DELETE' });
      avisar('Empresa removida do importador.');
    }
  } catch (erro) { avisar(erro.message, 'erro'); }
  carregarImportador();
}

function abrirNovaFonte() {
  const { elemento, fechar } = abrirModal({
    titulo: 'Adicionar empresa ao importador',
    html: `
      <div class="formulario">
        <form id="form-procurar" novalidate style="display:flex;gap:8px;flex-wrap:wrap;align-items:flex-end">
          <div class="campo" style="flex:1;min-width:200px;margin:0"><label for="p-nome">Nome da empresa</label>
            <input id="p-nome" name="nome" maxlength="80" placeholder="Ex.: iFood, C6 Bank, Stone" required></div>
          <button class="botao botao-primario" type="submit">Procurar</button>
        </form>
        <div id="achados"></div>
        <div>
          <p class="nota" style="margin-bottom:8px"><strong>Sugestões</strong> (empresas brasileiras já conferidas). Clique para adicionar:</p>
          <div id="sugestoes" style="display:flex;flex-wrap:wrap;gap:6px"><span class="nota">Carregando...</span></div>
        </div>
        <details>
          <summary class="nota" style="cursor:pointer">Tenho o endereço da página de vagas</summary>
          <form class="formulario" id="form-fonte" novalidate style="margin-top:10px">
            <div class="alerta alerta-erro" data-alerta hidden></div>
            <div class="campo"><label for="f-empresa">Nome da empresa</label><input id="f-empresa" name="empresaNome" maxlength="120" required></div>
            <div class="campo"><label for="f-tipo">Sistema</label><select id="f-tipo" name="tipo" required><option value="GREENHOUSE">Greenhouse</option><option value="LEVER">Lever</option></select></div>
            <div class="campo"><label for="f-id">Endereço (boards.greenhouse.io/... ou jobs.lever.co/...)</label><input id="f-id" name="identificador" required></div>
            <label class="marcar"><input type="checkbox" name="somenteBrasil" checked><span>Só vagas no Brasil</span></label>
            <div class="acoes-form"><button class="botao botao-primario" type="submit">Adicionar e buscar vagas</button></div>
          </form>
        </details>
        <div class="acoes-form"><button class="botao botao-secundario" type="button" data-cancelar>Fechar</button></div>
      </div>`,
  });
  elemento.querySelector('[data-cancelar]').addEventListener('click', fechar);

  const adicionar = async (empresaNome, tipo, identificador, botao) => {
    if (botao) { botao.disabled = true; botao.textContent = 'Buscando vagas...'; }
    try {
      const r = await api('/api/admin/importador/fontes', { metodo: 'POST', corpo: { empresaNome, tipo, identificador, somenteBrasil: true } });
      avisar(r.resumo, 'ok');
      if (botao) { botao.textContent = 'Adicionada ✓'; }
      carregarImportador();
    } catch (erro) {
      avisar(erro.message, 'erro');
      if (botao) { botao.disabled = false; botao.textContent = 'Adicionar'; }
    }
  };

  api('/api/admin/importador/sugestoes').then((lista) => {
    const caixa = elemento.querySelector('#sugestoes');
    caixa.innerHTML = lista.map((s, i) => `<button type="button" class="botao botao-secundario" style="padding:6px 12px;font-size:14px" data-i="${i}" ${s.jaCadastrada ? 'disabled title="Já está no importador"' : ''}>${esc(s.empresaNome)}${s.jaCadastrada ? ' ✓' : ' +'}</button>`).join('');
    caixa.querySelectorAll('[data-i]').forEach((b) => b.addEventListener('click', () => {
      const s = lista[Number(b.dataset.i)];
      adicionar(s.empresaNome, s.tipo, s.identificador, b);
    }));
  }).catch(() => { elemento.querySelector('#sugestoes').innerHTML = ''; });

  const formProcurar = elemento.querySelector('#form-procurar');
  formProcurar.addEventListener('submit', async (evento) => {
    evento.preventDefault();
    const nome = formProcurar.elements.nome.value.trim();
    const caixa = elemento.querySelector('#achados');
    if (nome.length < 2) return;
    const botao = formProcurar.querySelector('button');
    botao.disabled = true; botao.textContent = 'Procurando...';
    caixa.innerHTML = '<p class="nota">Procurando no Greenhouse e no Lever (leva alguns segundos)...</p>';
    try {
      const achados = await api('/api/admin/importador/procurar?nome=' + encodeURIComponent(nome));
      if (!achados.length) {
        caixa.innerHTML = `<div class="alerta" style="display:block;background:var(--superficie-2)">Não achei <strong>${esc(nome)}</strong> no Greenhouse nem no Lever. Ela deve usar outro sistema (Gupy, por exemplo). Publique as vagas dela pela aba <strong>Adicionar vaga</strong>, usando o "Preencher pelo link".</div>`;
        return;
      }
      caixa.innerHTML = `<div style="display:flex;flex-direction:column;gap:8px">${achados.map((a, i) => `
        <div class="cartao" style="display:flex;justify-content:space-between;align-items:center;gap:12px;padding:12px 14px">
          <div><strong>${esc(a.empresaNome)}</strong> <span class="nota">${a.tipo === 'LEVER' ? 'Lever' : 'Greenhouse'} · ${esc(a.identificador)}</span><br>
            <span class="nota">${a.vagas} vaga(s) no total, <strong>${a.vagasDeEntrada} de início de carreira no Brasil</strong> · <a href="${esc(a.pagina)}" target="_blank" rel="noopener">ver página</a></span></div>
          ${a.jaCadastrada ? '<span class="nota">Já adicionada ✓</span>' : `<button class="botao botao-primario" type="button" data-a="${i}">Adicionar</button>`}
        </div>`).join('')}</div>
        <p class="nota" style="margin-top:6px">Confira em "ver página" se é mesmo a empresa certa antes de adicionar.</p>`;
      caixa.querySelectorAll('[data-a]').forEach((b) => b.addEventListener('click', () => {
        const a = achados[Number(b.dataset.a)];
        adicionar(a.empresaNome, a.tipo, a.identificador, b);
      }));
    } catch (erro) {
      caixa.innerHTML = `<div class="alerta alerta-erro" style="display:block">${esc(erro.message)}</div>`;
    } finally {
      botao.disabled = false; botao.textContent = 'Procurar';
    }
  });

  const form = elemento.querySelector('#form-fonte');
  form.elements.identificador.addEventListener('input', () => {
    const v = form.elements.identificador.value;
    if (v.includes('lever.co')) form.elements.tipo.value = 'LEVER';
    if (v.includes('greenhouse.io')) form.elements.tipo.value = 'GREENHOUSE';
  });
  aoEnviar(form, async (dados) => {
    const r = await api('/api/admin/importador/fontes', { metodo: 'POST', corpo: dados });
    fechar();
    avisar(r.resumo, 'ok');
    carregarImportador();
  });
}

async function carregarEmpresas() {
  const painel = document.getElementById('painel-empresas');
  try {
    const lista = await api('/api/admin/empresas');
    if (!lista.length) { painel.innerHTML = '<div class="vazio"><strong>Nenhuma empresa cadastrada ainda.</strong></div>'; return; }
    painel.innerHTML = `
      <div class="tabela-caixa"><table class="tabela">
        <thead><tr><th>Empresa</th><th>Responsável</th><th>CNPJ / site</th><th>Cadastro</th><th>Verificação</th></tr></thead>
        <tbody>${lista.map((e) => `
          <tr>
            <td class="titulo-celula">${esc(e.nome)}<br><span class="nota">${esc([e.cidade, e.estado].filter(Boolean).join(', '))}</span></td>
            <td>${esc(e.responsavel)}<br><a href="mailto:${esc(e.email)}">${esc(e.email)}</a></td>
            <td>${esc(e.cnpj || '—')}<br>${e.site ? `<a href="${esc(e.site)}" target="_blank" rel="noopener nofollow">${esc(e.site.replace(/^https?:\/\//, ''))}</a>` : '<span class="nota">sem site</span>'}</td>
            <td>${esc(dataCurta(e.criadoEm))}</td>
            <td><label class="marcar"><input type="checkbox" data-empresa="${e.id}" ${e.verificada ? 'checked' : ''}><span>Verificada</span></label></td>
          </tr>`).join('')}</tbody>
      </table></div>`;
    painel.querySelectorAll('[data-empresa]').forEach((c) => c.addEventListener('change', async () => {
      try {
        await api(`/api/admin/empresas/${c.dataset.empresa}/verificacao`, { metodo: 'PATCH', corpo: { verificada: c.checked } });
        avisar(c.checked ? 'Empresa verificada.' : 'Verificação removida.', 'ok');
      } catch (erro) {
        c.checked = !c.checked;
        avisar(erro.message, 'erro');
      }
    }));
  } catch (erro) {
    painel.innerHTML = erroHtml(erro);
  }
}

async function carregarPagamentos() {
  const painel = document.getElementById('painel-pagamentos');
  try {
    const lista = await api('/api/admin/pagamentos');
    if (!lista.length) { painel.innerHTML = '<div class="vazio"><strong>Nenhum pagamento ainda.</strong></div>'; return; }
    const cor = { APROVADO: 'selo-verde', PENDENTE: 'selo-cinza', RECUSADO: 'selo-vermelho' };
    painel.innerHTML = `
      <div class="tabela-caixa"><table class="tabela">
        <thead><tr><th>Data</th><th>Empresa</th><th>Vaga</th><th>Plano</th><th>Valor</th><th>Situação</th></tr></thead>
        <tbody>${lista.map((p) => `
          <tr><td>${esc(dataCurta(p.criadoEm))}</td><td>${esc(p.empresaNome)}</td><td class="titulo-celula">${esc(p.vagaTitulo)}</td>
          <td>${p.dias} dias</td><td>${esc(dinheiro(p.valor, true))}</td><td><span class="selo ${cor[p.status]}">${esc(p.status)}</span></td></tr>`).join('')}</tbody>
      </table></div>`;
  } catch (erro) {
    painel.innerHTML = erroHtml(erro);
  }
}

if (s) {
  montarPagina();
  iniciar();
}
