import { montarPagina, config } from '../ui.js';
import { planosHtml } from '../planos.js';

montarPagina({ atual: 'empresas' });
config().then((cfg) => {
  document.getElementById('planos').innerHTML = planosHtml(cfg);
}).catch(() => {
  document.getElementById('planos').innerHTML = '<p class="nota">Não foi possível carregar os planos agora.</p>';
});
