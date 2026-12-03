import { api } from '../api.js';
import {
  montarPagina, exigirLogin, config, esc, rotulo, dataCurta, abas, aoEnviar, avisar, confirmar, abrirModal,
  preencherFormulario, opcoesEstados, baixar, dinheiro, linkSeguro, local, limparErros,
} from '../ui.js';
import { formVagaHtml } from '../form-vaga.js';
import { contaHtml, ligarConta } from '../conta.js';

const s = exigirLogin('EMPRESA');
const COR_STATUS_VAGA = { ATIVA: 'selo-verde', PAUSADA: 'selo-cinza', ENCERRADA: 'selo-cinza', REMOVIDA: 'selo-vermelho' };
let cfg;
let vagas = [];
let editando = null;
let trocarAba;

async function iniciar() {
  cfg = await config();
  trocarAba = abas(document.querySelector('.abas'), (aba) => {
    if (aba !== 'nova') {
      editando = null;
      document.getElementById('aba-nova').textContent = 'Nova vaga';
    }
    if (aba === 'vagas') carregarVagas();
    if (aba === 'nova') prepararFormulario();
    if (aba === 'candidatos') carregarCandidatos();
    if (aba === 'perfil') carregarPerfil();
    if (aba === 'pagamentos') carregarPagamentos();
    if (aba === 'conta') {
      const p = document.getElementById('painel-conta');
      if (!p.innerHTML) { p.innerHTML = contaHtml(s.usuario.email); ligarConta(p); }
    }
  });
  document.getElementById('atalho-nova').addEventListener('click', (e) => { e.preventDefault(); editando = null; trocarAba('nova'); });
}

// ------------------------------------------------------------------ minhas vagas

async function buscarVagas() {
  vagas = await api('/api/empresa/vagas');
  return vagas;
}

async function carregarVagas() {
  const painel = document.getElementById('painel-vagas');
  if (!painel.innerHTML) painel.innerHTML = '<div class="esqueleto" style="min-height:140px"></div>';
  try {
    await buscarVagas();
  } catch (erro) {
    painel.innerHTML = `<div class="vazio"><strong>Não foi possível carregar suas vagas.</strong><span>${esc(erro.message)}</span></div>`;
    return;
  }
  if (!vagas.length) {
    painel.innerHTML = `
      <div class="vazio">
        <strong>Você ainda não publicou vagas.</strong>
        <span>Publicar é grátis e leva poucos minutos.</span>
        <button class="botao botao-primario" type="button" id="primeira-vaga">Publicar primeira vaga</button>
      </div>`;
    document.getElementById('primeira-vaga').addEventListener('click', () => { editando = null; trocarAba('nova'); });
    return;
  }
  const ativas = vagas.filter((v) => v.publica).length;
  const total = vagas.reduce((n, v) => n + v.candidaturas, 0);
  const novas = vagas.reduce((n, v) => n + v.candidaturasNovas, 0);
  const visitas = vagas.reduce((n, v) => n + v.visualizacoes, 0);
  painel.innerHTML = `
    <div class="numeros">
      <div class="numero-cartao"><strong>${ativas}</strong><span>${ativas === 1 ? 'vaga no ar' : 'vagas no ar'}</span></div>
      <div class="numero-cartao"><strong>${total}</strong><span>candidaturas</span></div>
      <div class="numero-cartao"><strong>${novas}</strong><span>${novas === 1 ? 'candidatura nova' : 'candidaturas novas'}</span></div>
      <div class="numero-cartao"><strong>${visitas}</strong><span>visualizações</span></div>
    </div>
    <div class="lista-vagas">${vagas.map(cartaoGestao).join('')}</div>`;
  painel.querySelectorAll('[data-acao]').forEach((b) => b.addEventListener('click', () => executar(b.dataset.acao, Number(b.dataset.id))));
}

function cartaoGestao(v) {
  const vencida = !v.publica && v.status === 'ATIVA';
  const situacao = vencida ? '<span class="selo selo-vermelho">Vencida</span>'
    : `<span class="selo ${COR_STATUS_VAGA[v.status]}">${esc(rotulo(cfg.statusVaga, v.status))}</span>`;
  const destaque = v.destaque ? `<span class="selo selo-destaque">Destaque até ${esc(dataCurta(v.destaqueAte))}</span>` : '';
  const botoes = [];
  if (v.status !== 'REMOVIDA') {
    if (!v.externa) botoes.push(`<button class="botao botao-primario botao-pequeno" type="button" data-acao="candidatos" data-id="${v.id}">Candidatos${v.candidaturasNovas ? ` (${v.candidaturasNovas} ${v.candidaturasNovas === 1 ? 'nova' : 'novas'})` : ''}</button>`);
    if (v.publica && !v.destaque) botoes.push(`<button class="botao botao-escuro botao-pequeno" type="button" data-acao="destacar" data-id="${v.id}">Destacar vaga</button>`);
    if (v.publica && v.destaque) botoes.push(`<button class="botao botao-secundario botao-pequeno" type="button" data-acao="destacar" data-id="${v.id}">Estender destaque</button>`);
    botoes.push(`<button class="botao botao-secundario botao-pequeno" type="button" data-acao="editar" data-id="${v.id}">Editar</button>`);
    if (v.status === 'ATIVA' && v.publica) botoes.push(`<button class="botao botao-secundario botao-pequeno" type="button" data-acao="pausar" data-id="${v.id}">Pausar</button>`);
    if (v.status === 'PAUSADA') botoes.push(`<button class="botao botao-secundario botao-pequeno" type="button" data-acao="ativar" data-id="${v.id}">Reativar</button>`);
    if (vencida || v.status === 'ENCERRADA') botoes.push(`<button class="botao botao-secundario botao-pequeno" type="button" data-acao="renovar" data-id="${v.id}">Renovar por ${cfg.diasValidade} dias</button>`);
    if (v.status !== 'ENCERRADA') botoes.push(`<button class="botao botao-perigo botao-pequeno" type="button" data-acao="encerrar" data-id="${v.id}">Encerrar</button>`);
  }
  return `
    <article class="cartao" style="display:flex;flex-direction:column;gap:14px">
      <div style="display:flex;flex-wrap:wrap;justify-content:space-between;gap:10px;align-items:flex-start">
        <div style="min-width:0">
          <h3 style="font-size:18px"><a href="${esc(v.url)}" style="color:var(--tinta);text-decoration:none">${esc(v.titulo)}</a></h3>
          <span class="nota">${esc(rotulo(cfg.niveis, v.nivel))} · ${esc(rotulo(cfg.modelos, v.modelo))} · ${esc(local(v))} · aberta até ${esc(dataCurta(v.expiraEm))}</span>
        </div>
        <div style="display:flex;gap:6px;flex-wrap:wrap">${situacao}${destaque}</div>
      </div>
      ${v.status === 'REMOVIDA' ? '<div class="alerta alerta-erro">Esta vaga foi removida pela moderação por não seguir as regras da plataforma.</div>' : ''}
      <div class="meta" style="font-size:14px">
        <span><strong style="color:var(--tinta)">${v.visualizacoes}</strong>&nbsp;visualizações</span>
        ${v.externa ? `<span><strong style="color:var(--tinta)">${v.cliques}</strong>&nbsp;cliques no link</span>`
          : `<span><strong style="color:var(--tinta)">${v.candidaturas}</strong>&nbsp;candidaturas</span>`}
      </div>
      <div class="acoes-form">${botoes.join('')}</div>
    </article>`;
}

async function executar(acao, id) {
  const vaga = vagas.find((v) => v.id === id);
  try {
    if (acao === 'candidatos') { history.replaceState(null, '', '#candidatos-' + id); trocarAba('candidatos', false); return; }
    if (acao === 'editar') { editando = id; trocarAba('nova'); return; }
    if (acao === 'destacar') { abrirDestaque(vaga); return; }
    if (acao === 'pausar') await mudarStatus(id, 'PAUSADA', 'Vaga pausada. Ela some da busca até você reativar.');
    if (acao === 'ativar') await mudarStatus(id, 'ATIVA', 'Vaga reativada.');
    if (acao === 'encerrar') {
      const ok = await confirmar({ titulo: 'Encerrar vaga?', texto: 'A vaga sai do ar. Você ainda poderá ver os candidatos e renová-la depois.', botao: 'Encerrar', perigo: true });
      if (ok) await mudarStatus(id, 'ENCERRADA', 'Vaga encerrada.');
    }
    if (acao === 'renovar') {
      await api(`/api/empresa/vagas/${id}/renovar`, { metodo: 'POST' });
      avisar(`Vaga renovada e no ar por mais ${cfg.diasValidade} dias.`, 'ok');
    }
    carregarVagas();
  } catch (erro) {
    avisar(erro.message, 'erro');
  }
}

async function mudarStatus(id, status, mensagem) {
  await api(`/api/empresa/vagas/${id}/status`, { metodo: 'PATCH', corpo: { status } });
  avisar(mensagem, 'ok');
}

function abrirDestaque(vaga) {
  const opcoes = cfg.planos.map((p, i) => `
    <label class="opcao-plano">
      <input type="radio" name="plano" value="${esc(p.codigo)}" ${i === cfg.planos.length - 1 ? 'checked' : ''}>
      <span class="info"><strong>${esc(p.nome)}</strong><span>${p.dias} dias no topo da busca e da página inicial</span></span>
      <strong>${esc(dinheiro(p.valor, true))}</strong>
    </label>`).join('');
  const { elemento, fechar } = abrirModal({
    titulo: 'Destacar vaga',
    html: `
      <form class="formulario" id="form-destaque">
        <p style="color:var(--suave);line-height:1.6">"${esc(vaga.titulo)}" vai aparecer antes das outras vagas, com selo de destaque.</p>
        <div class="opcoes-plano">${opcoes}</div>
        ${cfg.pagamentoSimulado ? '<div class="alerta alerta-aviso">Modo de teste: nenhum valor será cobrado.</div>' : '<p class="nota">Você será levado ao Mercado Pago para pagar com Pix ou cartão.</p>'}
        <div class="alerta alerta-erro" data-alerta hidden></div>
        <div class="acoes-form">
          <button class="botao botao-primario botao-grande" type="submit">Ir para o pagamento</button>
          <button class="botao botao-secundario botao-grande" type="button" data-cancelar>Cancelar</button>
        </div>
      </form>`,
  });
  elemento.querySelector('[data-cancelar]').addEventListener('click', fechar);
  aoEnviar(elemento.querySelector('#form-destaque'), async (dados) => {
    const checkout = await api(`/api/empresa/vagas/${vaga.id}/destaque`, { metodo: 'POST', corpo: { plano: dados.plano } });
    window.location.href = checkout.url;
  });
}

// ------------------------------------------------------------------ nova vaga / edição

async function prepararFormulario() {
  const painel = document.getElementById('painel-nova');
  const aba = document.getElementById('aba-nova');
  aba.textContent = editando ? 'Editar vaga' : 'Nova vaga';
  painel.innerHTML = `
    <div><h2 style="font-size:22px">${editando ? 'Editar vaga' : 'Publicar nova vaga'}</h2>
    <p class="nota" style="margin-top:4px">${editando ? 'As mudanças aparecem na hora para os candidatos.' : `Grátis e sem limite. A vaga fica no ar por ${cfg.diasValidade} dias e pode ser renovada.`}</p></div>
    ${formVagaHtml(cfg, { edicao: Boolean(editando) })}`;
  const form = document.getElementById('form-vaga');
  if (editando) {
    try {
      preencherFormulario(form, await api('/api/empresa/vagas/' + editando));
    } catch (erro) {
      avisar(erro.message, 'erro');
    }
    form.querySelector('[data-cancelar]').addEventListener('click', () => { editando = null; trocarAba('vagas'); });
  }
  aoEnviar(form, async (dados) => {
    delete dados.empresaNome;
    if (editando) {
      await api('/api/empresa/vagas/' + editando, { metodo: 'PUT', corpo: dados });
      avisar('Vaga atualizada.', 'ok');
    } else {
      await api('/api/empresa/vagas', { metodo: 'POST', corpo: dados });
      avisar('Vaga publicada! Ela já aparece na busca.', 'ok');
    }
    editando = null;
    limparErros(form);
    trocarAba('vagas');
  });
}

// ------------------------------------------------------------------ candidatos

async function carregarCandidatos() {
  const painel = document.getElementById('painel-candidatos');
  try {
    if (!vagas.length) await buscarVagas();
  } catch (erro) {
    painel.innerHTML = `<div class="vazio"><strong>Não foi possível carregar.</strong><span>${esc(erro.message)}</span></div>`;
    return;
  }
  const internas = vagas.filter((v) => !v.externa);
  if (!internas.length) {
    painel.innerHTML = `<div class="vazio"><strong>Nenhuma vaga recebendo candidaturas por aqui.</strong><span>Publique uma vaga para começar a receber candidatos.</span></div>`;
    return;
  }
  const doEndereco = Number(location.hash.split('-')[1]);
  const selecionada = internas.some((v) => v.id === doEndereco) ? doEndereco : internas[0].id;
  painel.innerHTML = `
    <div class="campo" style="max-width:520px">
      <label for="escolher-vaga">Vaga</label>
      <select id="escolher-vaga">${internas.map((v) => `<option value="${v.id}"${v.id === selecionada ? ' selected' : ''}>${esc(v.titulo)} (${v.candidaturas})</option>`).join('')}</select>
    </div>
    <div id="lista-candidatos" class="lista-vagas" aria-live="polite"></div>`;
  const escolha = document.getElementById('escolher-vaga');
  escolha.addEventListener('change', () => {
    history.replaceState(null, '', '#candidatos-' + escolha.value);
    listarCandidatos(Number(escolha.value));
  });
  listarCandidatos(selecionada);
}

async function listarCandidatos(vagaId) {
  const lista = document.getElementById('lista-candidatos');
  lista.innerHTML = '<div class="esqueleto" style="min-height:160px"></div>';
  try {
    const candidaturas = await api(`/api/empresa/vagas/${vagaId}/candidaturas`);
    if (!candidaturas.length) {
      lista.innerHTML = '<div class="vazio"><strong>Ainda sem candidatos nesta vaga.</strong><span>Dica: vagas em destaque aparecem primeiro na busca e na página inicial.</span></div>';
      return;
    }
    lista.innerHTML = candidaturas.map(cartaoCandidato).join('');
    lista.querySelectorAll('select[data-candidatura]').forEach((sel) => sel.addEventListener('change', async () => {
      try {
        await api(`/api/empresa/candidaturas/${sel.dataset.candidatura}/status`, { metodo: 'PATCH', corpo: { status: sel.value } });
        avisar('Etapa atualizada. O candidato foi avisado por e-mail.', 'ok');
      } catch (erro) {
        avisar(erro.message, 'erro');
      }
    }));
    lista.querySelectorAll('[data-curriculo]').forEach((b) => b.addEventListener('click', () =>
      baixar(`/api/empresa/candidaturas/${b.dataset.curriculo}/curriculo`, 'curriculo.pdf')));
  } catch (erro) {
    lista.innerHTML = `<div class="vazio"><strong>Não foi possível carregar os candidatos.</strong><span>${esc(erro.message)}</span></div>`;
  }
}

function cartaoCandidato(c) {
  const p = c.candidato;
  const links = [
    p.linkedin && `<a href="${esc(linkSeguro(p.linkedin))}" target="_blank" rel="noopener nofollow">LinkedIn</a>`,
    p.github && `<a href="${esc(linkSeguro(p.github))}" target="_blank" rel="noopener nofollow">GitHub</a>`,
    p.portfolio && `<a href="${esc(linkSeguro(p.portfolio))}" target="_blank" rel="noopener nofollow">Portfólio</a>`,
    `<a href="mailto:${esc(p.email)}">${esc(p.email)}</a>`,
    p.telefone && `<a href="tel:${esc(p.telefone.replace(/[^\d+]/g, ''))}">${esc(p.telefone)}</a>`,
  ].filter(Boolean).join('');
  return `
    <article class="cartao candidato-cartao">
      <div class="candidato-cabecalho">
        <div>
          <h3>${esc(p.nome)}</h3>
          <span class="nota">${esc([p.titulo, [p.cidade, p.estado].filter(Boolean).join(', ')].filter(Boolean).join(' · '))}</span>
        </div>
        <div class="campo" style="min-width:190px">
          <label class="sr-only" for="etapa-${c.id}">Etapa</label>
          <select id="etapa-${c.id}" data-candidatura="${c.id}">${cfg.statusCandidatura.map((o) => `<option value="${o.valor}"${o.valor === c.status ? ' selected' : ''}>${esc(o.nome)}</option>`).join('')}</select>
        </div>
      </div>
      ${p.formacao ? `<span style="font-size:15px"><strong>Formação:</strong> ${esc(p.formacao)}</span>` : ''}
      ${(p.habilidades || []).length ? `<div class="tags">${p.habilidades.map((h) => `<span class="tag">${esc(h)}</span>`).join('')}</div>` : ''}
      ${p.sobre ? `<p class="texto-longo" style="font-size:15px">${esc(p.sobre)}</p>` : ''}
      ${c.mensagem ? `<div class="mensagem-candidato"><strong>Mensagem:</strong> ${esc(c.mensagem)}</div>` : ''}
      <div class="links-candidato">${links}</div>
      <div class="acoes-form" style="justify-content:space-between">
        <span class="nota">Candidatou-se em ${esc(dataCurta(c.criadaEm))}</span>
        ${p.temCurriculo ? `<button class="botao botao-secundario botao-pequeno" type="button" data-curriculo="${c.id}">Baixar currículo (PDF)</button>` : '<span class="nota">Sem currículo anexado</span>'}
      </div>
    </article>`;
}

// ------------------------------------------------------------------ perfil da empresa

async function carregarPerfil() {
  const painel = document.getElementById('painel-perfil');
  if (painel.innerHTML) return;
  painel.innerHTML = `
    <form class="formulario cartao" id="form-empresa" novalidate style="padding:clamp(20px,3vw,32px)">
      <h2 style="font-size:20px">Dados da empresa</h2>
      <p class="nota">Estas informações aparecem na página de cada vaga. Empresas com CNPJ e site informados podem receber o selo de verificada.</p>
      <div class="alerta alerta-erro" data-alerta hidden></div>
      <div class="grade-campos">
        <div class="campo"><label for="e-nome">Nome da empresa</label><input id="e-nome" name="nome" maxlength="120" required></div>
        <div class="campo"><label for="e-responsavel">Responsável</label><input id="e-responsavel" name="responsavel" maxlength="120" required></div>
        <div class="campo"><label for="e-cnpj">CNPJ</label><input id="e-cnpj" name="cnpj" maxlength="18" inputmode="numeric" placeholder="00.000.000/0000-00"></div>
        <div class="campo"><label for="e-site">Site</label><input id="e-site" name="site" maxlength="200" placeholder="www.suaempresa.com.br"></div>
        <div class="campo"><label for="e-cidade">Cidade</label><input id="e-cidade" name="cidade" maxlength="80"></div>
        <div class="campo"><label for="e-estado">Estado</label><select id="e-estado" name="estado">${opcoesEstados('', 'Escolha')}</select></div>
        <div class="campo"><label for="e-tamanho">Tamanho</label><select id="e-tamanho" name="tamanho"><option value="">Escolha</option><option>1 a 10 pessoas</option><option>11 a 50 pessoas</option><option>51 a 200 pessoas</option><option>201 a 1000 pessoas</option><option>Mais de 1000 pessoas</option></select></div>
        <div class="campo"><label for="e-logo">Link do logo (opcional)</label><input id="e-logo" name="logoUrl" maxlength="500" placeholder="https://suaempresa.com.br/logo.png"><span class="ajuda">Imagem quadrada, aparece nas vagas e no Google.</span></div>
        <div class="campo"><label for="e-segmento">Segmento</label><input id="e-segmento" name="segmento" maxlength="80" placeholder="Ex.: Tecnologia, Varejo, Saúde"></div>
        <div class="campo largo"><label for="e-descricao">Sobre a empresa</label><textarea id="e-descricao" name="descricao" maxlength="3000" rows="5" placeholder="O que a empresa faz e como é trabalhar aí."></textarea></div>
      </div>
      <div class="acoes-form"><button class="botao botao-primario botao-grande" type="submit">Salvar dados</button><span id="selo-verificada"></span></div>
    </form>`;
  const form = document.getElementById('form-empresa');
  try {
    const perfil = await api('/api/empresa/perfil');
    preencherFormulario(form, perfil);
    marcarVerificada(perfil.verificada);
  } catch (erro) {
    avisar(erro.message, 'erro');
  }
  aoEnviar(form, async (dados) => {
    const perfil = await api('/api/empresa/perfil', { metodo: 'PUT', corpo: dados });
    preencherFormulario(form, perfil);
    vagas = [];
    avisar('Dados da empresa salvos.', 'ok');
  });
}

function marcarVerificada(verificada) {
  document.getElementById('selo-verificada').innerHTML = verificada
    ? '<span class="selo selo-verde">Empresa verificada</span>'
    : '<span class="nota">Verificação pendente</span>';
}

// ------------------------------------------------------------------ pagamentos

async function carregarPagamentos() {
  const painel = document.getElementById('painel-pagamentos');
  painel.innerHTML = '<div class="esqueleto" style="min-height:120px"></div>';
  try {
    const lista = await api('/api/empresa/pagamentos');
    if (!lista.length) {
      painel.innerHTML = '<div class="vazio"><strong>Nenhum pagamento ainda.</strong><span>Quando você destacar uma vaga, o pagamento aparece aqui.</span></div>';
      return;
    }
    const cor = { APROVADO: 'selo-verde', PENDENTE: 'selo-cinza', RECUSADO: 'selo-vermelho' };
    const nome = { APROVADO: 'Aprovado', PENDENTE: 'Pendente', RECUSADO: 'Recusado' };
    painel.innerHTML = `
      <div class="tabela-caixa"><table class="tabela">
        <thead><tr><th>Data</th><th>Vaga</th><th>Plano</th><th>Valor</th><th>Situação</th><th></th></tr></thead>
        <tbody>${lista.map((p) => `
          <tr>
            <td>${esc(dataCurta(p.criadoEm))}</td>
            <td class="titulo-celula">${esc(p.vagaTitulo)}</td>
            <td>${p.dias} dias</td>
            <td>${esc(dinheiro(p.valor, true))}</td>
            <td><span class="selo ${cor[p.status]}">${nome[p.status]}</span></td>
            <td>${p.status === 'PENDENTE' ? `<a class="botao botao-secundario botao-pequeno" href="/pagamento.html?pagamento=${p.id}">Ver situação</a>` : ''}</td>
          </tr>`).join('')}</tbody>
      </table></div>`;
  } catch (erro) {
    painel.innerHTML = `<div class="vazio"><strong>Não foi possível carregar.</strong><span>${esc(erro.message)}</span></div>`;
  }
}

if (s) {
  montarPagina();
  iniciar();
}
