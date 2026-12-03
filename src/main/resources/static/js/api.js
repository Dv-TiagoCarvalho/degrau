// Comunicação com a API do Degrau e sessão do usuário (token JWT guardado no navegador).

const CHAVE_SESSAO = 'degrau.sessao';

export function sessao() {
  try {
    const bruto = localStorage.getItem(CHAVE_SESSAO);
    return bruto ? JSON.parse(bruto) : null;
  } catch {
    return null;
  }
}

export function salvarSessao(dados) {
  try {
    localStorage.setItem(CHAVE_SESSAO, JSON.stringify(dados));
  } catch {
    // navegador sem armazenamento (modo privado restrito): a sessão dura só esta página
  }
}

export function encerrarSessao() {
  try {
    localStorage.removeItem(CHAVE_SESSAO);
  } catch {
    // ignorado
  }
}

export class ErroApi extends Error {
  constructor(mensagem, status, campos) {
    super(mensagem);
    this.status = status;
    this.campos = campos || {};
  }
}

/**
 * Chama a API. Exemplos:
 *   api('/api/vagas?q=java')
 *   api('/api/empresa/vagas', { metodo: 'POST', corpo: { titulo: '...' } })
 *   api('/api/candidato/curriculo', { metodo: 'POST', formulario: formData })
 *   api('/api/candidato/curriculo', { bruto: true })  -> devolve o Response (downloads)
 */
export async function api(caminho, { metodo = 'GET', corpo, formulario, bruto = false } = {}) {
  const headers = { Accept: 'application/json' };
  const atual = sessao();
  if (atual && atual.token) {
    headers.Authorization = 'Bearer ' + atual.token;
  }
  let body;
  if (formulario) {
    body = formulario;
  } else if (corpo !== undefined) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(corpo);
  }

  let resposta;
  try {
    resposta = await fetch(caminho, { method: metodo, headers, body });
  } catch {
    throw new ErroApi('Sem conexão com o servidor. Verifique sua internet e tente de novo.', 0);
  }

  // Token vencido ou conta removida: limpa a sessão para o usuário entrar de novo
  if (resposta.status === 401 && atual && !caminho.startsWith('/api/auth/')) {
    encerrarSessao();
  }

  if (bruto) {
    if (!resposta.ok) {
      throw await erroDaResposta(resposta);
    }
    return resposta;
  }
  if (resposta.status === 204) {
    return null;
  }
  if (!resposta.ok) {
    throw await erroDaResposta(resposta);
  }
  const texto = await resposta.text();
  return texto ? JSON.parse(texto) : null;
}

async function erroDaResposta(resposta) {
  let dados = null;
  try {
    dados = await resposta.json();
  } catch {
    // resposta sem JSON
  }
  const padrao = resposta.status === 413
    ? 'O arquivo é grande demais.'
    : 'Algo deu errado. Tente novamente em instantes.';
  return new ErroApi((dados && dados.erro) || padrao, resposta.status, dados && dados.campos);
}
