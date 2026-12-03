// Aba "Conta", igual para candidato, empresa e admin: senha e direitos da LGPD.
import { api, encerrarSessao, ErroApi } from './api.js';
import { aoEnviar, avisar, baixar, abrirModal } from './ui.js';

export function contaHtml(email) {
  return `
    <div class="duas-colunas">
      <form class="formulario cartao" id="form-senha" novalidate>
        <h2 style="font-size:20px">Alterar senha</h2>
        <p class="nota">Conta: ${email ? email.replace(/[<>&"]/g, '') : ''}</p>
        <div class="alerta alerta-erro" data-alerta hidden></div>
        <div class="campo"><label for="c-atual">Senha atual</label><input id="c-atual" name="senhaAtual" type="password" autocomplete="current-password" required></div>
        <div class="campo"><label for="c-nova">Nova senha</label><input id="c-nova" name="novaSenha" type="password" autocomplete="new-password" minlength="8" maxlength="72" required><span class="ajuda">Pelo menos 8 caracteres.</span></div>
        <div class="acoes-form"><button class="botao botao-primario" type="submit">Salvar nova senha</button></div>
      </form>
      <div class="cartao" style="display:flex;flex-direction:column;gap:16px">
        <h2 style="font-size:20px">Seus dados (LGPD)</h2>
        <p class="nota" style="line-height:1.6">Você pode baixar uma cópia de todos os dados da sua conta ou excluir a conta de vez. A exclusão apaga perfil, currículo, vagas e candidaturas e não pode ser desfeita.</p>
        <div class="acoes-form">
          <button class="botao botao-secundario" type="button" id="exportar-dados">Baixar meus dados</button>
          <button class="botao botao-perigo" type="button" id="excluir-conta">Excluir minha conta</button>
        </div>
      </div>
    </div>`;
}

export function ligarConta(raiz) {
  const formSenha = raiz.querySelector('#form-senha');
  aoEnviar(formSenha, async (dados) => {
    await api('/api/conta/senha', { metodo: 'PUT', corpo: { senhaAtual: dados.senhaAtual || '', novaSenha: dados.novaSenha || '' } });
    formSenha.reset();
    avisar('Senha alterada.', 'ok');
  });
  raiz.querySelector('#exportar-dados').addEventListener('click', () => baixar('/api/conta/exportar', 'meus-dados-degrau.json'));
  raiz.querySelector('#excluir-conta').addEventListener('click', () => {
    const { elemento, fechar } = abrirModal({
      titulo: 'Excluir conta',
      html: `
        <form class="formulario" id="form-excluir" novalidate>
          <div class="alerta alerta-aviso">Isso apaga todos os seus dados do Degrau e não pode ser desfeito.</div>
          <div class="alerta alerta-erro" data-alerta hidden></div>
          <div class="campo"><label for="x-senha">Digite sua senha para confirmar</label><input id="x-senha" name="senha" type="password" autocomplete="current-password" required></div>
          <div class="acoes-form">
            <button class="botao botao-perigo" type="submit">Excluir definitivamente</button>
            <button class="botao botao-secundario" type="button" data-cancelar>Cancelar</button>
          </div>
        </form>`,
    });
    elemento.querySelector('[data-cancelar]').addEventListener('click', fechar);
    aoEnviar(elemento.querySelector('#form-excluir'), async (dados) => {
      if (!dados.senha) throw new ErroApi('Digite sua senha.', 400, { senha: 'Obrigatória.' });
      await api('/api/conta/excluir', { metodo: 'POST', corpo: { senha: dados.senha } });
      encerrarSessao();
      window.location.href = '/?conta=excluida';
    });
  });
}
