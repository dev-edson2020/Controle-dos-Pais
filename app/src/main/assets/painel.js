(function ler(etapa, editar) {
    if (location.origin !== 'http://192.168.1.1') return {tipo:'bloqueado'};
    const visivel = el => el.getClientRects().length > 0 &&
        getComputedStyle(el).visibility === 'visible';
    const lista = (raiz, seletor) => Array.from(raiz.querySelectorAll(seletor)).filter(visivel);
    const unica = (raiz, seletor) => {
        const itens = lista(raiz, seletor);
        return itens.length === 1 ? itens[0] : null;
    };
    // Só detecta a presença do formulário. Nunca consulta o conteúdo dos campos.
    const autenticado = document.getElementById('LogOffLnk');
    const painel = unica(document,'#ParentCtrl_container');
    if (!painel && unica(document,'input[type=password]')) {
        if (unica(document,'#LogOffLnk') || unica(document,'#ParentCtrlBar'))
            return {tipo:'aguarde'};
        return {tipo:'login'};
    }
    const rodape = document.querySelector('#page_footer');
    if (!rodape || !rodape.textContent.includes('F670L') ||
        !rodape.textContent.includes('V9.0.11P3N10')) return {tipo:'aguarde'};

    // Retorno ou atualização: abandonar a lista antiga pelo menu, sem recarregar a raiz.
    if (etapa < 0) {
        if (!autenticado) return {tipo:'aguarde'};
        const inicio = unica(document,'#homePage');
        const abrir = unica(document,'[aria-label="Abrir Menu"],[title="Abrir Menu"]');
        if (etapa === -3 && inicio) {
            inicio.click();
            return {tipo:'passo', numero:-1};
        }
        if (etapa === -3 && abrir) {
            abrir.click();
            return {tipo:'passo', numero:-2};
        }
        if (etapa === -2 && inicio) {
            inicio.click();
            return {tipo:'passo', numero:-1};
        }
        if (etapa === -1 && !painel && document.body.innerText.includes('Dispositivos WLAN'))
            return {tipo:'passo', numero:0};
        return {tipo:'aguarde'};
    }
    if (painel && unica(document,'#ParentCtrlBar')) {
        const linhas = lista(painel,'[id^="topLine_ParentCtrl:"]');
        const ids = new Set();
        const regras = linhas.map(linha => {
            const n = linha.id.slice('topLine_ParentCtrl:'.length);
            if (!/^\d+$/.test(n) || ids.has(n)) return null;
            ids.add(n);
            const titulo = unica(linha,'[id="instName_ParentCtrl:'+n+'"]');
            const nome = titulo && titulo.textContent.trim();
            if (!nome) return null;
            const opcao = valor => unica(linha,'input[type=radio][id="Enable'+valor+':ParentCtrl:'+n+'"]');
            const sim = opcao(1), nao = opcao(0);
            const estado = sim && nao && sim.checked !== nao.checked ?
                (sim.checked ? 'ligado' : 'desligado') : 'incerto';
            // Ação pode estar no detalhe recolhido. Não inferir pelo nome ou posição.
            const modos = painel.querySelectorAll('select[id="FilterMode:'+n+'"]');
            const selecionada = modos.length === 1 && modos[0].selectedOptions.length === 1
                ? modos[0].selectedOptions[0].textContent.trim() : '';
            const tipo = selecionada === 'Banir Acesso à Internet' ? 'internet' :
                ['URL Lista Negra','URL Lista Branca'].includes(selecionada) ? 'sites' : 'desconhecido';
            return {nome, estado, tipo};
        });
        if (regras.includes(null)) return {tipo:'ambiguo'};
        if (!regras.length && !painel.innerText.includes('Criar Novo Item')) return {tipo:'aguarde'};
        for (const regra of regras) {
            regra.duplicada = regras.some(r => r !== regra && r.nome === regra.nome);
        }
        if (editar) {
            if (!autenticado) return {tipo:'mudou'};
            // Abre os detalhes oficiais para conferência humana. O botão Aplicar
            // e as opções do firmware continuam sob controle do usuário.
            const alvo = regras.filter(r => r.nome === editar.nome);
            if (!['ligado','desligado'].includes(editar.esperado) ||
                alvo.length !== 1 || alvo[0].duplicada ||
                alvo[0].tipo !== editar.tipo || alvo[0].estado !== editar.esperado ||
                !['internet','sites'].includes(alvo[0].tipo))
                return {tipo:'mudou'};
            const linha = linhas[regras.indexOf(alvo[0])];
            const titulo = unica(linha,'[id^="instName_ParentCtrl:"]');
            const n = linha.id.slice('topLine_ParentCtrl:'.length);
            if (!titulo || !titulo.isConnected) return {tipo:'mudou'};
            const modo = painel.querySelectorAll('select[id="FilterMode:'+n+'"]');
            if (modo.length !== 1) return {tipo:'mudou'};
            if (!visivel(modo[0])) titulo.click();
            return {tipo:'editar'};
        }
        return {tipo:'lista', regras};
    }
    if (editar) return {tipo:'mudou'};
    // Apenas ações de navegação observadas no painel. Não clicar nos controles de regras.
    if (!document.getElementById('LogOffLnk')) return {tipo:'aguarde'};
    const alvo = unica(document,'#parentCtrl');
    const internet = unica(document,'#internet');
    const menu = unica(document,'[aria-label="Abrir Menu"],[title="Abrir Menu"]');
    if (alvo && etapa < 3) { alvo.click(); return {tipo:'passo', numero:3}; }
    if (internet && etapa < 2) { internet.click(); return {tipo:'passo', numero:2}; }
    if (menu && etapa < 1) { menu.click(); return {tipo:'passo', numero:1}; }
    return {tipo:'aguarde'};
})
