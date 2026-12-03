// Formulário de vaga, usado pela empresa e pelo admin (vagas curadas).
import { opcoesHtml, opcoesEstados, preencherFormulario } from './ui.js';

export function formVagaHtml(cfg, { admin = false, edicao = false } = {}) {
  return `
    <form class="formulario cartao" id="form-vaga" novalidate style="padding:clamp(20px,3vw,32px)">
      <div class="alerta alerta-erro" data-alerta hidden></div>
      <div class="grade-campos">
        ${admin ? `
        <div class="campo"><label for="v-empresa">Nome da empresa</label><input id="v-empresa" name="empresaNome" maxlength="120" placeholder="Empresa que está contratando"></div>` : ''}
        <div class="campo largo"><label for="v-titulo">Título da vaga</label><input id="v-titulo" name="titulo" maxlength="140" required placeholder="Ex.: Estágio em Desenvolvimento Back-end"></div>
        <div class="campo"><label for="v-area">Área</label><select id="v-area" name="area" required>${opcoesHtml(cfg.areas, '', 'Escolha a área')}</select></div>
        <div class="campo"><label for="v-nivel">Nível</label><select id="v-nivel" name="nivel" required>${opcoesHtml(cfg.niveis, '', 'Escolha o nível')}</select></div>
        <div class="campo"><label for="v-modelo">Modelo de trabalho</label><select id="v-modelo" name="modelo" required>${opcoesHtml(cfg.modelos, '', 'Escolha o modelo')}</select></div>
        <div class="campo"><label for="v-contrato">Contrato</label><select id="v-contrato" name="contrato" required>${opcoesHtml(cfg.contratos, '', 'Escolha o contrato')}</select></div>
        <div class="campo"><label for="v-cidade">Cidade</label><input id="v-cidade" name="cidade" maxlength="80" placeholder="Obrigatória se não for remota"></div>
        <div class="campo"><label for="v-estado">Estado</label><select id="v-estado" name="estado">${opcoesEstados('', 'Escolha o estado')}</select></div>
        <div class="campo"><label for="v-min">Salário ou bolsa mínima (R$)</label><input id="v-min" name="salarioMin" type="number" min="0" step="50" inputmode="numeric" placeholder="Opcional"></div>
        <div class="campo"><label for="v-max">Salário ou bolsa máxima (R$)</label><input id="v-max" name="salarioMax" type="number" min="0" step="50" inputmode="numeric" placeholder="Opcional"></div>
        <div class="campo largo"><label for="v-tecnologias">Tecnologias e habilidades</label><input id="v-tecnologias" name="tecnologias" maxlength="600" placeholder="Separe por vírgula. Ex.: Java, Spring Boot, SQL"><span class="ajuda">Ajudam a vaga a aparecer nas buscas.</span></div>
        <div class="campo largo"><label for="v-descricao">Descrição da vaga</label><textarea id="v-descricao" name="descricao" maxlength="10000" required rows="7" placeholder="O que a pessoa vai fazer no dia a dia, com quem vai trabalhar, o que vai aprender."></textarea></div>
        <div class="campo largo"><label for="v-requisitos">Requisitos</label><textarea id="v-requisitos" name="requisitos" maxlength="5000" rows="4" placeholder="Curso, período, conhecimentos. Lembre que é início de carreira."></textarea></div>
        <div class="campo largo"><label for="v-beneficios">Benefícios</label><textarea id="v-beneficios" name="beneficios" maxlength="3000" rows="3" placeholder="Vale-transporte, alimentação, horário flexível..."></textarea></div>
        <div class="campo largo"><label for="v-link">${admin ? 'Link para candidatura no site da empresa' : 'Link externo para candidatura (opcional)'}</label><input id="v-link" name="linkExterno" maxlength="500" placeholder="https://..." ${admin ? 'required' : ''}><span class="ajuda">${admin ? 'O candidato será levado para este endereço.' : 'Deixe em branco para receber as candidaturas aqui no seu painel.'}</span></div>
      </div>
      <div class="acoes-form">
        <button class="botao botao-primario botao-grande" type="submit">${edicao ? 'Salvar alterações' : 'Publicar vaga'}</button>
        ${edicao ? '<button class="botao botao-secundario botao-grande" type="button" data-cancelar>Cancelar edição</button>' : ''}
      </div>
    </form>`;
}

export function preencherVaga(form, vaga) {
  preencherFormulario(form, vaga);
}

