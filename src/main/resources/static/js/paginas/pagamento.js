import { api } from '../api.js';
import { montarPagina, exigirLogin, esc, dinheiro, dataCurta, icone, avisar, config } from '../ui.js';

const s = exigirLogin('EMPRESA');
const caixa = document.getElementById('pagamento');
const params = new URLSearchParams(location.search);
const id = params.get('pagamento');
let tentativas = 0;
let simulacao = false;

async function verificar() {
  if (!id) { caixa.innerHTML = '<h1>Pagamento não encontrado</h1><a class="botao botao-primario" href="/painel-empresa.html#vagas">Voltar ao painel</a>'; return; }
  try {
    // O servidor confirma consultando a order guardada no pagamento (não confia nos parâmetros da URL)
    const consulta = '/api/empresa/pagamentos/' + encodeURIComponent(id) + '/verificar';
    const p = await api(consulta, { metodo: 'POST' });
    desenhar(p);
  } catch (erro) {
    caixa.innerHTML = `<h1>Não foi possível consultar o pagamento</h1><p class="nota">${esc(erro.message)}</p>
      <a class="botao botao-primario" href="/painel-empresa.html#pagamentos">Ver meus pagamentos</a>`;
  }
}

function desenhar(p) {
  const resumo = `
    <ul class="ficha">
      <li><span>Vaga</span><span>${esc(p.vagaTitulo)}</span></li>
      <li><span>Plano</span><span>${p.dias} dias de destaque</span></li>
      <li><span>Valor</span><span>${esc(dinheiro(p.valor, true))}</span></li>
    </ul>`;
  if (p.status === 'APROVADO') {
    caixa.innerHTML = `
      <span class="icone-redondo" style="width:56px;height:56px">${icone.check()}</span>
      <h1>Pagamento aprovado!</h1>
      <p class="texto-secao" style="font-size:16px">Sua vaga já está em destaque${p.destaqueAte ? ' até ' + esc(dataCurta(p.destaqueAte)) : ''}.</p>
      ${resumo}
      <div class="acoes-form"><a class="botao botao-primario" href="${esc(p.vagaUrl)}">Ver vaga em destaque</a><a class="botao botao-secundario" href="/painel-empresa.html#vagas">Voltar ao painel</a></div>`;
    return;
  }
  if (p.status === 'RECUSADO') {
    caixa.innerHTML = `
      <h1>Pagamento não aprovado</h1>
      <p class="texto-secao" style="font-size:16px">Nenhum valor foi cobrado. Você pode tentar de novo com outra forma de pagamento.</p>
      ${resumo}
      <a class="botao botao-primario" href="/painel-empresa.html#vagas">Tentar novamente</a>`;
    return;
  }
  caixa.innerHTML = `
    <h1>Aguardando pagamento</h1>
    <p class="texto-secao" style="font-size:16px">Assim que o Mercado Pago confirmar, o destaque é ativado automaticamente. Pagamentos por Pix costumam ser confirmados em poucos segundos.</p>
    ${resumo}
    <div id="simulacao"></div>
    <div class="acoes-form"><button class="botao botao-secundario" type="button" id="atualizar">Atualizar situação</button><a class="botao botao-link" href="/painel-empresa.html#pagamentos">Ver meus pagamentos</a></div>`;
  document.getElementById('atualizar').addEventListener('click', verificar);
  mostrarSimulacao(simulacao);
  if (!simulacao && tentativas < 10) {
    tentativas += 1;
    setTimeout(verificar, 6000);
  }
}

function mostrarSimulacao(ativa) {
  const area = document.getElementById('simulacao');
  if (!ativa || !area) return;
  area.innerHTML = `
    <div class="alerta alerta-aviso">Modo de teste: o Mercado Pago ainda não foi configurado, então nenhum valor é cobrado.</div>
    <button class="botao botao-primario botao-bloco" type="button" id="simular" style="margin-top:12px">Simular pagamento aprovado</button>`;
  document.getElementById('simular').addEventListener('click', async () => {
    try {
      const p = await api('/api/empresa/pagamentos/' + encodeURIComponent(id) + '/simular', { metodo: 'POST' });
      avisar('Pagamento simulado aprovado.', 'ok');
      desenhar(p);
    } catch (erro) {
      avisar(erro.message, 'erro');
    }
  });
}

if (s) {
  montarPagina();
  config()
    .then((cfg) => { simulacao = Boolean(cfg.pagamentoSimulado); })
    .catch(() => {})
    .finally(verificar);
}
