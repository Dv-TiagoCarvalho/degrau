import { api } from '../api.js';
import {
  montarPagina, exigirLogin, config, esc, rotulo, dataCurta, abas, aoEnviar, avisar, confirmar,
  preencherFormulario, opcoesHtml, opcoesEstados, baixar, icone, ESTADOS,
} from '../ui.js';
import { contaHtml, ligarConta } from '../conta.js';

const s = exigirLogin('CANDIDATO');

const COR_STATUS = {
  ENVIADA: 'selo-cinza', EM_ANALISE: 'selo-azul', ENTREVISTA: 'selo-destaque', APROVADA: 'selo-verde', NAO_SELECIONADA: 'selo-vermelho',
};
const ETAPAS = ['ENVIADA', 'EM_ANALISE', 'ENTREVISTA', 'APROVADA'];
let cfg;

async function iniciar() {
  document.getElementById('saudacao').textContent = `Olá, ${s.usuario.nome.split(' ')[0]}!`;
  cfg = await config();
  const carregados = {};
  abas(document.querySelector('.abas'), (aba) => {
    if (carregados[aba]) return;
    carregados[aba] = true;
    if (aba === 'candidaturas') carregarCandidaturas();
    if (aba === 'perfil') carregarPerfil();
    if (aba === 'conta') {
      const p = document.getElementById('painel-conta');
      p.innerHTML = contaHtml(s.usuario.email);
      ligarConta(p);
    }
  });
}

// ------------------------------------------------------------------ candidaturas

async function carregarCandidaturas() {
  const painel = document.getElementById('painel-candidaturas');
  painel.innerHTML = '<div class="esqueleto" style="min-height:120px"></div>';
  try {
    const lista = await api('/api/candidato/candidaturas');
    if (!lista.length) {
      painel.innerHTML = `
        <div class="vazio">
          <strong>Você ainda não se candidatou a nenhuma vaga.</strong>
          <span>Complete seu perfil e encontre uma vaga com a sua cara.</span>
          <a class="botao botao-primario" href="/vagas">Buscar vagas</a>
        </div>`;
      return;
    }
    painel.innerHTML = `<div class="lista-vagas">${lista.map(cartaoCandidatura).join('')}</div>`;
    painel.querySelectorAll('[data-desistir]').forEach((b) => b.addEventListener('click', () => desistir(b.dataset.desistir)));
  } catch (erro) {
    painel.innerHTML = `<div class="vazio"><strong>Não foi possível carregar.</strong><span>${esc(erro.message)}</span></div>`;
  }
}

function cartaoCandidatura(c) {
  const etapaAtual = ETAPAS.indexOf(c.status);
  const recusada = c.status === 'NAO_SELECIONADA';
  const passos = ETAPAS.map((etapa, i) => {
    const feito = !recusada && i <= etapaAtual;
    return `<span style="flex:1;height:6px;border-radius:999px;background:${feito ? 'var(--verde)' : 'var(--tag)'}"></span>`;
  }).join('');
  return `
    <article class="cartao" style="display:flex;flex-direction:column;gap:12px">
      <div style="display:flex;flex-wrap:wrap;justify-content:space-between;gap:10px;align-items:flex-start">
        <div>
          <h3 style="font-size:18px">${c.vagaDisponivel ? `<a href="${esc(c.vagaUrl)}" style="color:var(--tinta);text-decoration:none">${esc(c.vagaTitulo)}</a>` : esc(c.vagaTitulo)}</h3>
          <span class="nota">${esc(c.empresaNome)} · enviada em ${esc(dataCurta(c.criadaEm))}</span>
        </div>
        <span class="selo ${COR_STATUS[c.status] || 'selo-cinza'}">${esc(rotulo(cfg.statusCandidatura, c.status))}</span>
      </div>
      <div style="display:flex;gap:6px" aria-hidden="true">${passos}</div>
      <div style="display:flex;flex-wrap:wrap;justify-content:space-between;gap:10px;align-items:center">
        <span class="nota">${c.vagaDisponivel ? 'Vaga aberta' : 'Vaga encerrada'}${c.atualizadaEm !== c.criadaEm ? ' · atualizada em ' + esc(dataCurta(c.atualizadaEm)) : ''}</span>
        <button class="botao botao-link" type="button" data-desistir="${c.id}" style="color:var(--vermelho)">Desistir da vaga</button>
      </div>
    </article>`;
}

async function desistir(id) {
  const ok = await confirmar({ titulo: 'Desistir da vaga?', texto: 'A empresa deixará de ver sua candidatura.', botao: 'Desistir', perigo: true });
  if (!ok) return;
  try {
    await api('/api/candidato/candidaturas/' + id, { metodo: 'DELETE' });
    avisar('Candidatura removida.');
    carregarCandidaturas();
  } catch (erro) {
    avisar(erro.message, 'erro');
  }
}

// ------------------------------------------------------------------ perfil

async function carregarPerfil() {
  const painel = document.getElementById('painel-perfil');
  painel.innerHTML = '<div class="esqueleto"></div>';
  let perfil;
  try {
    perfil = await api('/api/candidato/perfil');
  } catch (erro) {
    painel.innerHTML = `<div class="vazio"><strong>Não foi possível carregar.</strong><span>${esc(erro.message)}</span></div>`;
    return;
  }
  painel.innerHTML = `
    <div class="cartao" style="display:flex;flex-direction:column;gap:10px">
      <div style="display:flex;justify-content:space-between;gap:10px;flex-wrap:wrap"><strong>Seu perfil está <span id="completude">${perfil.completude}</span>% completo</strong><span class="nota">Perfis completos chamam mais atenção das empresas.</span></div>
      <div class="progresso" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="${perfil.completude}" aria-label="Perfil completo"><div id="barra" style="width:${perfil.completude}%"></div></div>
    </div>
    <div class="cartao" style="display:flex;flex-direction:column;gap:14px" id="caixa-curriculo"></div>
    <form class="formulario cartao" id="form-perfil" novalidate style="padding:clamp(20px,3vw,32px)">
      <h2 style="font-size:20px">Seus dados</h2>
      <div class="alerta alerta-erro" data-alerta hidden></div>
      <div class="grade-campos">
        <div class="campo"><label for="p-nome">Nome completo</label><input id="p-nome" name="nome" maxlength="120" required autocomplete="name"></div>
        <div class="campo"><label for="p-titulo">Título profissional</label><input id="p-titulo" name="titulo" maxlength="120" placeholder="Ex.: Estudante de Ciência da Computação"></div>
        <div class="campo"><label for="p-telefone">Telefone / WhatsApp</label><input id="p-telefone" name="telefone" maxlength="30" inputmode="tel" autocomplete="tel"></div>
        <div class="campo"><label for="p-cidade">Cidade</label><input id="p-cidade" name="cidade" maxlength="80" autocomplete="address-level2"></div>
        <div class="campo"><label for="p-estado">Estado</label><select id="p-estado" name="estado">${opcoesEstados('', 'Escolha')}</select></div>
        <div class="campo"><label for="p-area">Área de interesse</label><select id="p-area" name="area">${opcoesHtml(cfg.areas, '', 'Escolha')}</select></div>
        <div class="campo"><label for="p-nivel">Nível que procura</label><select id="p-nivel" name="nivel">${opcoesHtml(cfg.niveis, '', 'Escolha')}</select></div>
        <div class="campo"><label for="p-formacao">Formação</label><input id="p-formacao" name="formacao" maxlength="160" placeholder="Ex.: Ciência da Computação — previsão 2029"></div>
        <div class="campo"><label for="p-linkedin">LinkedIn</label><input id="p-linkedin" name="linkedin" maxlength="200" placeholder="linkedin.com/in/seu-perfil"></div>
        <div class="campo"><label for="p-github">GitHub</label><input id="p-github" name="github" maxlength="200" placeholder="github.com/seu-usuario"></div>
        <div class="campo"><label for="p-portfolio">Portfólio ou site</label><input id="p-portfolio" name="portfolio" maxlength="200"></div>
        <div class="campo largo"><label for="p-habilidades">Habilidades</label><input id="p-habilidades" name="habilidades" maxlength="600" placeholder="Separe por vírgula. Ex.: Java, SQL, Git, Inglês básico"></div>
        <div class="campo largo"><label for="p-sobre">Sobre você</label><textarea id="p-sobre" name="sobre" maxlength="3000" rows="5" placeholder="Conte o que você estuda, seus projetos e o que procura."></textarea></div>
      </div>
      <div class="acoes-form"><button class="botao botao-primario botao-grande" type="submit">Salvar perfil</button></div>
    </form>`;
  const form = document.getElementById('form-perfil');
  preencherFormulario(form, perfil);
  if (perfil.estado && !ESTADOS.includes(perfil.estado)) form.elements.estado.value = '';
  aoEnviar(form, async (dados) => {
    const atualizado = await api('/api/candidato/perfil', { metodo: 'PUT', corpo: dados });
    preencherFormulario(form, atualizado);
    atualizarCompletude(atualizado.completude);
    s.usuario.nome = atualizado.nome;
    avisar('Perfil salvo.', 'ok');
  });
  desenharCurriculo(perfil.curriculo);
}

function atualizarCompletude(valor) {
  document.getElementById('completude').textContent = valor;
  document.getElementById('barra').style.width = valor + '%';
  document.querySelector('[role="progressbar"]').setAttribute('aria-valuenow', valor);
}

function desenharCurriculo(curriculo) {
  const caixa = document.getElementById('caixa-curriculo');
  const tamanho = !curriculo ? '' : curriculo.tamanho >= 1024 * 1024
    ? (curriculo.tamanho / 1024 / 1024).toFixed(1).replace('.', ',') + ' MB'
    : Math.max(1, Math.round(curriculo.tamanho / 1024)) + ' KB';
  caixa.innerHTML = `
    <h2 style="font-size:20px">Currículo</h2>
    ${curriculo ? `
      <div class="arquivo">
        <span style="color:var(--destaque)">${icone.arquivo()}</span>
        <span class="nome">${esc(curriculo.nomeArquivo)}<br><span class="nota">${tamanho} · enviado em ${esc(dataCurta(curriculo.enviadoEm))}</span></span>
        <button class="botao botao-secundario botao-pequeno" type="button" id="ver-curriculo">Ver</button>
        <button class="botao botao-perigo botao-pequeno" type="button" id="remover-curriculo">Remover</button>
      </div>` : '<p class="nota">Envie seu currículo em PDF (até 5 MB). Ele vai junto em todas as candidaturas.</p>'}
    <div class="acoes-form">
      <label class="botao ${curriculo ? 'botao-secundario' : 'botao-primario'}" for="arquivo-curriculo" style="cursor:pointer">${curriculo ? 'Trocar currículo' : 'Enviar currículo em PDF'}</label>
      <input class="sr-only" type="file" id="arquivo-curriculo" accept="application/pdf,.pdf">
      <span class="nota" id="status-envio" aria-live="polite"></span>
    </div>`;
  document.getElementById('arquivo-curriculo').addEventListener('change', enviarCurriculo);
  const ver = document.getElementById('ver-curriculo');
  if (ver) ver.addEventListener('click', () => baixar('/api/candidato/curriculo', 'curriculo.pdf'));
  const remover = document.getElementById('remover-curriculo');
  if (remover) remover.addEventListener('click', removerCurriculo);
}

async function enviarCurriculo(e) {
  const arquivo = e.target.files[0];
  if (!arquivo) return;
  const status = document.getElementById('status-envio');
  if (arquivo.size > 5 * 1024 * 1024) { avisar('O currículo deve ter no máximo 5 MB.', 'erro'); return; }
  status.textContent = 'Enviando...';
  const dados = new FormData();
  dados.append('arquivo', arquivo);
  try {
    const info = await api('/api/candidato/curriculo', { metodo: 'POST', formulario: dados });
    desenharCurriculo(info);
    const perfil = await api('/api/candidato/perfil');
    atualizarCompletude(perfil.completude);
    avisar('Currículo enviado.', 'ok');
  } catch (erro) {
    status.textContent = '';
    avisar(erro.message, 'erro');
  }
}

async function removerCurriculo() {
  const ok = await confirmar({ titulo: 'Remover currículo?', texto: 'As empresas deixarão de ver seu currículo nas candidaturas.', botao: 'Remover', perigo: true });
  if (!ok) return;
  try {
    await api('/api/candidato/curriculo', { metodo: 'DELETE' });
    desenharCurriculo(null);
    const perfil = await api('/api/candidato/perfil');
    atualizarCompletude(perfil.completude);
  } catch (erro) {
    avisar(erro.message, 'erro');
  }
}

if (s) {
  montarPagina();
  iniciar();
}
