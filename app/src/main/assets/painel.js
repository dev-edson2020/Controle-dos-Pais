(function ler(etapa) {
    if (location.origin !== 'http://192.168.1.1') return {tipo:'bloqueado'};
    const visivel = el => el.getClientRects().length > 0 &&
        getComputedStyle(el).visibility === 'visible';
    const lista = (raiz, seletor) => Array.from(raiz.querySelectorAll(seletor)).filter(visivel);
    const unica = (raiz, seletor) => {
        const itens = lista(raiz, seletor);
        return itens.length === 1 ? itens[0] : null;
    };
    // Só detecta a presença do formulário. Nunca consulta o conteúdo dos campos.
    if (unica(document,'input[type=password]')) return {tipo:'login'};
    const rodape = document.querySelector('#page_footer');
    if (!rodape || !rodape.textContent.includes('F670L') ||
        !rodape.textContent.includes('V9.0.11P3N10')) return {tipo:'aguarde'};

    const painel = unica(document,'#ParentCtrl_container');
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
            return {nome, estado};
        });
        if (regras.includes(null)) return {tipo:'ambiguo'};
        if (!regras.length && !painel.innerText.includes('Criar Novo Item')) return {tipo:'aguarde'};
        for (const regra of regras) {
            regra.duplicada = regras.some(r => r !== regra && r.nome === regra.nome);
        }
        return {tipo:'lista', regras};
    }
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
