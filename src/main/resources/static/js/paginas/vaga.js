import { api, sessao } from '../api.js';
import {
  montarPagina, config, esc, rotulo, salario, local, dataCurta, tempoAtras, iniciais, corLogo,
  icone, linkSeguro, abrirModal, avisar, painelDoPapel, contratoDiferente, logoHtml,
} from '../ui.js';

montarPagina({ atual: 'vagas' });
const caixa = document.getElementById('vaga');
const id = idDaVaga();
let cfg;
let vaga;

iniciar();

function idDaVaga() {
  const doCaminho = /\/vaga\/(?:[^/]*-)?(\d+)\/?$/.exec(location.pathname);
  if (doCaminho) return doCaminho[1];
  return new URLSearchParams(location.search).get('id');
}

async function iniciar() {
  if (!id) { indisponivel(); return; }
  try {
    [cfg, vaga] = await Promise.all([config(), api('/api/vagas/' + encodeURIComponent(id))]);
  } catch (erro) {
    if (erro.status === 404) indisponivel();
    else caixa.innerHTML = `<div class="vazio" style="margin:24px 0 72px"><strong>Não foi possível abrir a vaga.</strong><span>${esc(erro.message)}</span></div>`;
    return;
  }
  document.title = `${vaga.titulo} - ${vaga.empresaNome} | Degrau`;
  desenhar();
}

function indisponivel() {
  caixa.innerHTML = `
    <div class="vazio" style="margin:24px 0 72px">
      <strong>Esta vaga não está mais disponível.</strong>
      <span>Ela pode ter sido encerrada ou ter passado da validade.</span>
      <a class="botao botao-primario" href="/vagas">Ver outras vagas</a>
    </div>`;
}

function desenhar() {
  const v = vaga;
  const e = v.empresa;
  const secao = (titulo, conteudo) => conteudo
    ? `<div class="bloco-texto"><h2>${titulo}</h2><div class="texto-longo">${esc(conteudo)}</div></div>` : '';
  caixa.innerHTML = `
    <div class="vaga-layout">
      <article class="vaga-principal">
        <div class="cartao" style="padding:clamp(20px,3vw,32px);display:flex;flex-direction:column;gap:18px">
          ${!v.publica ? '<div class="alerta alerta-aviso">Pré-visualização: esta vaga não está visível para candidatos agora.</div>' : ''}
          <div style="display:flex;gap:14px;align-items:center;flex-wrap:wrap">
            ${logoHtml(v.empresaNome, e && e.logoUrl, 56)}
            <div style="display:flex;flex-direction:column;gap:2px">
              <span style="font-weight:600">${esc(v.empresaNome)}</span>
              ${e && e.verificada ? `<span class="verificada">${icone.verificada()}Empresa verificada</span>` : ''}
            </div>
            ${v.destaque ? '<span class="selo selo-destaque" style="margin-left:auto">Destaque</span>' : ''}
          </div>
          <h1 class="vaga-titulo">${esc(v.titulo)}</h1>
          <div class="meta" style="font-size:14px">
            <span>${esc(rotulo(cfg.niveis, v.nivel))}</span>
            <span>${esc(rotulo(cfg.modelos, v.modelo))}</span>
            ${contratoDiferente(v, cfg) ? `<span>${esc(rotulo(cfg.contratos, v.contrato))}</span>` : ''}
            <span>${icone.local()}${esc(local(v))}</span>
            <span>${esc(tempoAtras(v.criadaEm))}</span>
          </div>
          ${(v.tecnologias || []).length ? `<div class="tags">${v.tecnologias.map((t) => `<span class="tag">${esc(t)}</span>`).join('')}</div>` : ''}
        </div>
        <div class="cartao" style="padding:clamp(20px,3vw,32px);display:flex;flex-direction:column;gap:28px">
          ${secao('Sobre a vaga', v.descricao)}
          ${secao('Requisitos', v.requisitos)}
          ${secao('Benefícios', v.beneficios)}
        </div>
        ${e && e.descricao ? `
          <div class="cartao" style="padding:clamp(20px,3vw,32px);display:flex;flex-direction:column;gap:10px">
            <h2 style="font-size:20px">Sobre a ${esc(e.nome)}</h2>
            <p class="texto-longo">${esc(e.descricao)}</p>
            ${e.site ? `<a href="${esc(linkSeguro(e.site))}" target="_blank" rel="noopener nofollow">${esc(e.site.replace(/^https?:\/\//, ''))}</a>` : ''}
          </div>` : ''}
      </article>
      <aside class="vaga-lateral">
        <div class="cartao" style="display:flex;flex-direction:column;gap:16px">
          <div>
            <span style="font-size:13px;color:var(--suave)">Remuneração</span>
            <div style="font-family:var(--fonte-titulo);font-size:26px;font-weight:700;letter-spacing:-0.02em">${esc(salario(v))}</div>
          </div>
          <div id="acao-candidatura"></div>
          <button class="botao botao-secundario botao-bloco" type="button" id="compartilhar">${icone.compartilhar()}Compartilhar vaga</button>
          <ul class="ficha">
            <li><span>Nível</span><span>${esc(rotulo(cfg.niveis, v.nivel))}</span></li>
            <li><span>Contrato</span><span>${esc(rotulo(cfg.contratos, v.contrato))}</span></li>
            <li><span>Modelo</span><span>${esc(rotulo(cfg.modelos, v.modelo))}</span></li>
            <li><span>Área</span><span>${esc(rotulo(cfg.areas, v.area))}</span></li>
            <li><span>Aberta até</span><span>${esc(dataCurta(v.expiraEm))}</span></li>
          </ul>
        </div>
      </aside>
    </div>
    <div class="barra-fixa" id="barra-fixa"><div><span class="nota">Remuneração</span><br><strong>${esc(salario(v))}</strong></div><div id="barra-acao"></div></div>`;
  document.querySelector('main').classList.add('com-barra-fixa');
  desenharAcao();
  document.getElementById('compartilhar').addEventListener('click', compartilhar);
}

/** No celular, repete o botão principal numa barra fixa no rodapé da tela. */
function espelharAcao() {
  const destino = document.getElementById('barra-acao');
  if (!destino) return;
  const principal = document.querySelector('#acao-candidatura .botao-primario');
  if (!principal) {
    destino.innerHTML = '';
    const link = document.querySelector('#acao-candidatura .botao-secundario');
    if (link) destino.innerHTML = `<a class="botao botao-secundario" href="${link.getAttribute('href')}">${esc(link.textContent.trim())}</a>`;
    return;
  }
  const rotuloBotao = principal.textContent.trim().replace('Candidatar no site da empresa', 'Candidatar');
  if (principal.tagName === 'A') {
    destino.innerHTML = `<a class="botao botao-primario" href="${principal.getAttribute('href')}"${principal.target ? ` target="${principal.target}" rel="noopener nofollow"` : ''}>${esc(rotuloBotao)}</a>`;
    destino.querySelector('a').addEventListener('click', (e) => { if (principal.target) { e.preventDefault(); principal.click(); } });
  } else {
    destino.innerHTML = `<button class="botao botao-primario" type="button">${esc(rotuloBotao)}</button>`;
    destino.querySelector('button').addEventListener('click', () => principal.click());
  }
}

function desenharAcao() {
  desenharAcaoPrincipal();
  espelharAcao();
}

function desenharAcaoPrincipal() {
  const area = document.getElementById('acao-candidatura');
  const s = sessao();
  const v = vaga;
  if (v.externa) {
    area.innerHTML = `
      <a class="botao botao-primario botao-grande botao-bloco" id="candidatar-externo" href="${esc(linkSeguro(v.linkExterno))}" target="_blank" rel="noopener nofollow">Candidatar no site da empresa ${icone.externo()}</a>
      <p class="nota" style="margin-top:8px">Você será levado ao site da empresa para concluir a candidatura.</p>`;
    document.getElementById('candidatar-externo').addEventListener('click', () => {
      try { navigator.sendBeacon('/api/vagas/' + v.id + '/clique'); } catch { /* sem contagem */ }
    });
    return;
  }
  if (!s) {
    const voltar = encodeURIComponent(location.pathname);
    area.innerHTML = `
      <a class="botao botao-primario botao-grande botao-bloco" href="/cadastro.html?voltar=${voltar}">Quero me candidatar</a>
      <p class="nota" style="margin-top:8px">Crie sua conta grátis ou <a href="/entrar.html?voltar=${voltar}">entre</a> para se candidatar.</p>`;
    return;
  }
  if (s.usuario.papel !== 'CANDIDATO') {
    area.innerHTML = `<div class="alerta alerta-info">Você está logado como ${s.usuario.papel === 'EMPRESA' ? 'empresa' : 'administrador'}. Só candidatos podem se candidatar.</div>
      <a class="botao botao-secundario botao-bloco" style="margin-top:10px" href="${painelDoPapel(s.usuario.papel)}">Ir para meu painel</a>`;
    return;
  }
  if (v.jaCandidatou) {
    area.innerHTML = `<div class="alerta alerta-ok">${icone.check()} Você já se candidatou a esta vaga.</div>
      <a class="botao botao-secundario botao-bloco" style="margin-top:10px" href="/painel-candidato.html#candidaturas">Acompanhar candidatura</a>`;
    return;
  }
  area.innerHTML = `<button class="botao botao-primario botao-grande botao-bloco" type="button" id="candidatar">Candidatar-me</button>`;
  document.getElementById('candidatar').addEventListener('click', abrirCandidatura);
}

async function abrirCandidatura() {
  let perfil = null;
  try { perfil = await api('/api/candidato/perfil'); } catch { /* segue sem os dados do perfil */ }
  const semCurriculo = perfil && !perfil.curriculo;
  const { elemento, fechar } = abrirModal({
    titulo: 'Candidatar-se à vaga',
    html: `
      <form class="formulario" id="form-candidatura">
        <p style="color:var(--suave);line-height:1.6">A empresa vai receber seu perfil${semCurriculo ? '' : ' e seu currículo'}. ${perfil ? `Seu perfil está ${perfil.completude}% completo.` : ''}</p>
        ${semCurriculo ? `<div class="alerta alerta-aviso">Você ainda não enviou currículo. <a href="/painel-candidato.html#perfil">Enviar agora</a> aumenta suas chances.</div>` : ''}
        <div class="campo">
          <label for="mensagem">Mensagem para a empresa (opcional)</label>
          <textarea id="mensagem" name="mensagem" maxlength="2000" placeholder="Conte em poucas linhas por que você quer esta vaga."></textarea>
        </div>
        <div class="alerta alerta-erro" data-alerta hidden></div>
        <div class="acoes-form">
          <button class="botao botao-primario botao-grande" type="submit">Enviar candidatura</button>
          <button class="botao botao-secundario botao-grande" type="button" data-cancelar>Cancelar</button>
        </div>
      </form>`,
  });
  elemento.querySelector('[data-cancelar]').addEventListener('click', fechar);
  const form = elemento.querySelector('#form-candidatura');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const botao = form.querySelector('[type="submit"]');
    botao.disabled = true;
    botao.textContent = 'Enviando...';
    try {
      await api('/api/candidato/candidaturas', {
        metodo: 'POST',
        corpo: { vagaId: vaga.id, mensagem: form.elements.mensagem.value.trim() || null },
      });
      fechar();
      vaga.jaCandidatou = true;
      desenharAcao();
      avisar('Candidatura enviada! Acompanhe pelo seu painel.', 'ok');
    } catch (erro) {
      const alerta = form.querySelector('[data-alerta]');
      alerta.textContent = erro.message;
      alerta.hidden = false;
      botao.disabled = false;
      botao.textContent = 'Enviar candidatura';
    }
  });
}

async function compartilhar() {
  const url = location.origin + (vaga.url || '/vaga/' + vaga.id);
  if (navigator.share) {
    try { await navigator.share({ title: vaga.titulo, text: `${vaga.titulo} - ${vaga.empresaNome}`, url }); } catch { /* cancelado */ }
    return;
  }
  try {
    await navigator.clipboard.writeText(url);
    avisar('Link da vaga copiado.', 'ok');
  } catch {
    avisar(url);
  }
}
