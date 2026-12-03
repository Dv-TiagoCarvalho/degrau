// Cartões dos planos (grátis + destaques vindos da configuração do back-end).
import { esc, dinheiro, icone } from './ui.js';
import { sessao } from './api.js';

export function planosHtml(cfg) {
  const s = sessao();
  const empresa = s && s.usuario.papel === 'EMPRESA';
  const linkGratis = empresa ? '/painel-empresa.html#nova' : '/cadastro.html?tipo=empresa';
  const linkDestaque = empresa ? '/painel-empresa.html#vagas' : '/cadastro.html?tipo=empresa';
  const planos = cfg.planos || [];
  const porDia = planos.map((p) => Number(p.valor) / p.dias);
  const melhor = planos.length > 1 ? porDia.indexOf(Math.min(...porDia)) : -1;

  const item = (texto, cor) => `<li>${icone.check(cor)}${esc(texto)}</li>`;
  const gratis = `
    <div class="plano">
      <div><h3>Grátis</h3><div class="preco"><strong>R$ 0</strong><span>para sempre</span></div></div>
      <ul class="lista-check">
        ${item('Vagas ilimitadas')}
        ${item('Painel com todos os candidatos')}
        ${item('Currículos em PDF e perfil completo')}
        ${item('Aviso por e-mail a cada candidatura')}
      </ul>
      <a class="botao botao-secundario" href="${linkGratis}">Publicar vaga grátis</a>
    </div>`;

  const pagos = planos.map((p, i) => {
    const escuro = i === melhor;
    const cor = escuro ? '#F5A524' : undefined;
    const itens = i === 0
      ? [item('Topo da busca e da página inicial', cor), item('Selo de destaque na vaga', cor), item('Pagamento por Pix ou cartão', cor)]
      : [item(`Tudo do destaque de ${planos[0].dias} dias`, cor), item(`${p.dias} dias no topo da busca`, cor),
        item(`Equivale a ${dinheiro(porDia[i], true)} por dia`, cor)];
    return `
      <div class="plano${escuro ? ' escuro' : ''}">
        <div>
          <div class="plano-cabecalho"><h3>${esc(p.nome)}</h3>${escuro ? '<span class="selo" style="background:#F5A524;color:#14171F">Melhor custo por dia</span>' : ''}</div>
          <div class="preco"><strong>${esc(dinheiro(p.valor, true))}</strong><span>por vaga</span></div>
        </div>
        <ul class="lista-check">${itens.join('')}</ul>
        <a class="botao ${escuro ? 'botao-branco' : 'botao-primario'}" href="${linkDestaque}">Destacar por ${p.dias} dias</a>
      </div>`;
  });
  return gratis + pagos.join('');
}
