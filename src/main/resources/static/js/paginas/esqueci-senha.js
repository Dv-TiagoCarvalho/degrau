import { api } from '../api.js';
import { montarPagina, aoEnviar } from '../ui.js';

montarPagina();
const form = document.getElementById('form-esqueci');
aoEnviar(form, async (dados) => {
  const r = await api('/api/auth/esqueci-senha', { metodo: 'POST', corpo: { email: dados.email || '' } });
  const ok = document.getElementById('enviado');
  ok.textContent = r.mensagem;
  ok.hidden = false;
  form.querySelector('[type="submit"]').hidden = true;
});
