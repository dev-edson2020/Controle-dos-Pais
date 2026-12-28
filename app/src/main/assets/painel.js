(function ler(etapa, editar, pendente, aplicarTema, loginAction) {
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
    const campoSenha = !painel ? unica(document,'input[type=password]') : null;
    const temaId = 'controlepais-neon-login';
    const limparTema = () => {
        const tema = document.getElementById(temaId);
        if (tema) tema.remove();
        for (const botao of document.querySelectorAll('.controlepais-entrar')) {
            botao.classList.remove('controlepais-entrar');
            botao.style.removeProperty('--controlepais-centralizar');
        }
        const classes = ['controlepais-neon-form','controlepais-enfeite','controlepais-campo',
            'controlepais-rotulo','controlepais-linha','controlepais-tabela'];
        for (const el of document.querySelectorAll('.'+classes.join(',.'))) {
            el.classList.remove(...classes);
        }
    };
    const centralizarEntrada = () => {
        const cartao = document.querySelector('.controlepais-neon-form');
        if (!cartao) return;
        const acoes = lista(cartao,'button,input[type=submit],input[type=button],a[role=button]');
        const peloNome = acoes.filter(botao=>{
            // O atributo value só é consultado em botões, nunca em campos.
            const rotulo = botao.getAttribute('aria-label') ||
                (botao.tagName==='INPUT' ? botao.getAttribute('value') : botao.textContent) || '';
            return /^(entrar|acessar|login|log in|sign in)$/i.test(rotulo.trim());
        });
        const submits = acoes.filter(botao=>botao.type==='submit');
        const botao = peloNome.length===1 ? peloNome[0] :
            peloNome.length===0 && submits.length===1 ? submits[0] : null;
        if (!botao) return;
        botao.classList.add('controlepais-entrar');
        if (typeof CSS!=='undefined' && !CSS.supports('translate','1px 0')) return;
        const a = cartao.getBoundingClientRect(), b = botao.getBoundingClientRect();
        // Centraliza pelo cartão, mesmo se o firmware pôs o botão numa célula lateral.
        if (a.width < 1 || b.width < 1 || b.width > a.width) return;
        const erro = (a.left+a.width/2)-(b.left+b.width/2);
        if (Math.abs(erro)<0.75) return;
        const anterior = parseFloat(botao.style.getPropertyValue('--controlepais-centralizar'))||0;
        botao.style.setProperty('--controlepais-centralizar', (anterior+erro).toFixed(1)+'px');
    };
    if (campoSenha && !unica(document,'#LogOffLnk') && !unica(document,'#ParentCtrlBar')) {
        delete window[Symbol.for('controlepais.referencias')];
        // Only an explicit native action may read or fill credentials. The usual
        // reader never reads their values. Accept one unambiguous original form only.
        if (loginAction) {
            const users = 'input[type=text],input[type=email],input:not([type])';
            const actions = 'button,input[type=submit],input[type=button],a[role=button]';
            const safe = el => el && unica(el,users) && unica(el,'input[type=password]')===campoSenha
                && !el.querySelector('iframe') && lista(el,actions).length>0;
            let form=campoSenha.closest('form');
            if (!safe(form)) {
                form=campoSenha.parentElement;
                for (let i=0;i<5 && form && form!==document.body && !safe(form);i++) form=form.parentElement;
            }
            if (!safe(form) || form===document.body || form===document.documentElement ||
                form.querySelector('input[type=password][disabled]') || (form.action && new URL(form.action,location.href).origin!==location.origin))
                return {tipo:'login_inseguro'};
            const user=unica(form,users), buttons=lista(form,actions);
            const named=buttons.filter(b=>/^(entrar|acessar|login|log in|sign in)$/i.test(
                (b.getAttribute('aria-label')||(b.tagName==='INPUT'?b.getAttribute('value'):b.textContent)||'').trim()));
            const submits=buttons.filter(b=>b.type==='submit');
            const button=named.length===1?named[0]:named.length===0&&submits.length===1?submits[0]:null;
            if (!button || button.disabled || user.disabled || user.readOnly || campoSenha.readOnly)
                return {tipo:'login_inseguro'};
            if (button.formAction && button.hasAttribute('formaction') &&
                new URL(button.formAction,location.href).origin!==location.origin) return {tipo:'login_inseguro'};
            if (loginAction.mode==='capture') {
                if (!user.value || !campoSenha.value) return {tipo:'login_vazio'};
                return {tipo:'login_capturado',usuario:user.value,senha:campoSenha.value};
            }
            if (loginAction.mode==='submit') {
                if (typeof loginAction.usuario!=='string' || typeof loginAction.senha!=='string' ||
                    !loginAction.usuario || !loginAction.senha) return {tipo:'login_vazio'};
                // Don't overwrite anything the user has started entering.
                if (loginAction.auto && (user.value || campoSenha.value)) return {tipo:'login_editado'};
                if (!loginAction.auto && (user.value!==loginAction.usuario || campoSenha.value!==loginAction.senha))
                    return {tipo:'login_editado'};
                if (loginAction.auto) {
                    for (const [field,value] of [[user,loginAction.usuario],[campoSenha,loginAction.senha]]) {
                        field.value=value;
                        field.dispatchEvent(new Event('input',{bubbles:true}));
                        field.dispatchEvent(new Event('change',{bubbles:true}));
                    }
                    if (!button.isConnected || !visivel(button) || button.disabled ||
                        user.value!==loginAction.usuario || campoSenha.value!==loginAction.senha) return {tipo:'login_inseguro'};
                }
                button.click();
                return {tipo:'login_enviado'};
            }
            return {tipo:'login_inseguro'};
        }

        if (aplicarTema === -1) limparTema();
        if (aplicarTema > 0 && !document.getElementById(temaId) && document.head) {
            // Os controles e o envio permanecem exatamente no lugar original no DOM.
            const usuario = 'input[type=text],input[type=email],input:not([type])';
            const enviar = 'button,input[type=submit],input[type=button]';
            const seguro = el => el && unica(el,usuario) && unica(el,'input[type=password]')===campoSenha
                && lista(el,enviar).length>=1 && !el.querySelector('iframe');
            let cartao = campoSenha.closest('form');
            if (!seguro(cartao)) {
                cartao = campoSenha.parentElement;
                for (let nivel=0; nivel<5 && cartao && cartao!==document.body && !seguro(cartao); nivel++)
                    cartao = cartao.parentElement;
                if (!cartao || cartao===document.body || cartao===document.documentElement || !seguro(cartao))
                    return {tipo:'login',tema:false};
            }
            cartao.classList.add('controlepais-neon-form');
            // Alinha somente as duas entradas já identificadas. Não troca a ordem ou
            // a identidade dos controles do firmware; não lê rótulos privados nem valores.
            for (const campo of [unica(cartao,usuario),campoSenha]) {
                if (!campo) continue;
                campo.classList.add('controlepais-campo');
                for (const rotulo of campo.labels || [])
                    if (cartao.contains(rotulo)) rotulo.classList.add('controlepais-rotulo');
                const linha = campo.closest('tr'), tabela = campo.closest('table');
                if (linha && tabela && cartao.contains(tabela) &&
                    lista(linha,usuario+',input[type=password],button,select,textarea,input[type=button],input[type=submit]').length===1) {
                    linha.classList.add('controlepais-linha');
                    tabela.classList.add('controlepais-tabela');
                }
            }
            // Oculta apenas cabeçalhos/rodapés decorativos, nunca alertas ou controles.
            for (const bloco of document.querySelectorAll('header,footer,#page_footer')) {
                if (bloco.contains(cartao) || cartao.contains(bloco) ||
                    bloco.querySelector('a,button,input,iframe,[role=alert],[aria-live]')) continue;
                bloco.classList.add('controlepais-enfeite');
            }
            const style = document.createElement('style');
            style.id = temaId;
            style.textContent = [
                'html,body{background:#080f19!important;color:#e8f3fa!important;color-scheme:dark}',
                'body{margin:0!important;min-width:0!important}',
                '.controlepais-enfeite{display:none!important}',
                '.controlepais-neon-form{box-sizing:border-box!important;float:none!important;',
                'width:calc(100% - 16px)!important;max-width:380px!important;min-width:0!important;',
                'height:auto!important;margin:20px auto!important;padding:22px 18px!important;',
                'background:#111e2c!important;color:#edf8ff!important;border:1px solid #2d475b!important;',
                'border-radius:18px!important;box-shadow:0 10px 26px #0005;font-family:system-ui,sans-serif!important}',
                '.controlepais-neon-form table,.controlepais-neon-form td{background-color:transparent!important}',
                '.controlepais-neon-form table{max-width:100%!important;min-width:0!important}',
                '.controlepais-tabela,.controlepais-tabela > tbody{display:block!important;width:100%!important}',
                '.controlepais-linha{display:block!important;width:100%!important}',
                '.controlepais-linha > td,.controlepais-linha > th{display:block!important;width:100%!important;',
                'text-align:left!important;padding:0!important;box-sizing:border-box!important}',
                '.controlepais-neon-form .controlepais-rotulo{display:block!important;text-align:left!important;float:none!important}',
                '.controlepais-neon-form .controlepais-campo{display:block!important;float:none!important;width:100%!important;',
                'margin:6px 0 14px!important}',
                '.controlepais-neon-form label{color:#e8f3fa!important;font-size:14px!important}',
                '.controlepais-neon-form input[type=text],.controlepais-neon-form input[type=email],',
                '.controlepais-neon-form input:not([type]),.controlepais-neon-form input[type=password]{',
                'box-sizing:border-box!important;max-width:100%!important;min-width:0!important;',
                'min-height:42px!important;padding:8px 10px!important;background:#0a1521!important;',
                'color:#edf8ff!important;border:1px solid #4d6c80!important;border-radius:9px!important;',
                'font-size:16px!important}',
                '.controlepais-neon-form button[type=submit],.controlepais-neon-form button:not([type]),',
                '.controlepais-neon-form input[type=submit],.controlepais-neon-form .controlepais-entrar{',
                'background:#6de9eb!important;color:#09151e!important;border:0!important;',
                'border-radius:10px!important;min-height:44px!important;padding:8px 15px!important;font-weight:700!important}',
                '.controlepais-neon-form .controlepais-entrar{display:block!important;margin-inline:auto!important;',
                'min-width:min(128px,calc(100vw - 72px))!important;text-align:center!important;translate:var(--controlepais-centralizar,0px) 0!important}',
                '.controlepais-neon-form input:focus-visible,.controlepais-neon-form button:focus-visible',
                '{outline:2px solid #6de9eb!important;outline-offset:2px}'
            ].join(' ');
            document.head.appendChild(style);
        }
        if (document.getElementById(temaId)) centralizarEntrada();
        return {tipo:'login',tema:!!document.getElementById(temaId)};
    }
    if (loginAction) return {tipo:'login_inseguro'};
    if (document.getElementById(temaId)) limparTema();
    if (campoSenha) return {tipo:'aguarde'};
    const rodape = document.querySelector('#page_footer');
    if (!rodape || !rodape.textContent.includes('F670L') ||
        !rodape.textContent.includes('V9.0.11P3N10')) return {tipo:'aguarde'};

    // Retorno ou atualização: abandonar a lista antiga pelo menu, sem recarregar a raiz.
    if (etapa < 0) {
        if (!autenticado) return {tipo:'aguarde'};
        const homeReady = !painel && document.body.innerText.includes('Dispositivos WLAN');
        if (homeReady && (etapa===-3 || etapa===-1))
            return {tipo:'passo', numero:0};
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
        // O painel pode ignorar o primeiro clique enquanto conclui o Ajax.
        // Só avançar quando a seção anterior tiver saído da tela.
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
        if (!regras.length) {
            // O título e "Criar Novo Item" aparecem antes das linhas. Não apagar
            // referências de uma operação por causa desse quadro intermediário.
            return painel.innerText.includes('Criar Novo Item') ? {tipo:'lista',regras:[]} : {tipo:'aguarde'};
        }
        for (const regra of regras) {
            regra.duplicada = regras.some(r => r !== regra && r.nome === regra.nome);
        }
        // Vínculo e política nunca saem do documento. O Android só recebe uma
        // referência aleatória válida enquanto esse documento existir.
        const chave = Symbol.for('controlepais.referencias');
        if (!window[chave]) {
            let anteriores = new Map();
            window[chave] = (assinaturas,pendente) => {
                const atuais = new Map();
                const refs = assinaturas.map(a => {
                    if (!a) return '';
                    const ref = anteriores.get(a) ||
                        Array.from(crypto.getRandomValues(new Uint32Array(4))).join('-');
                    atuais.set(a,ref);
                    return ref;
                });
                // Durante a montagem parcial, retenha a última identidade até
                // a consulta terminar. Só as linhas atuais recebem referências.
                if (pendente) for (const [a,ref] of anteriores) {
                    if (ref===pendente) atuais.set(a,ref);
                }
                anteriores = atuais;
                return refs;
            };
        }
        const detalhes = linhas.map((linha,i) => {
            const n = linha.id.split(':').pop();
            const grupo = linha.closest('.form_content');
            if (!grupo || grupo.querySelectorAll('[id^="topLine_ParentCtrl:"]').length!==1 ||
                grupo.querySelectorAll('[id^="Btn_apply_ParentCtrl:"]').length!==1) return null;
            const campo = k => {
                const itens = painel.querySelectorAll('[id="'+k+':'+n+'"]');
                return itens.length===1 && grupo.contains(itens[0]) ? itens[0] : null;
            };
            const partes = Array.from({length:6},(_,j)=>campo('sub_ChildId'+j));
            if (partes.some(p=>!p || !/^[a-f0-9]{2}$/i.test(p.value))) return null;
            const vinculo = partes.map(p=>p.value.toLowerCase()).join('');
            if (/^(0{12}|f{12})$/.test(vinculo)) return null;
            const dias = ['EveryDay','Time_Day_Su','Time_Day_M','Time_Day_T','Time_Day_We',
                'Time_Day_Th','Time_Day_Fri','Time_Day_Sa'].map(campo);
            const tempos = ['StartHour','StartMin','EndHour','EndMin','FilterMode'].map(campo);
            const aplicar = campo('Btn_apply_ParentCtrl');
            const area = campo('changeArea_MACFilter');
            const nome = campo('Name:ParentCtrl');
            const titulo = campo('instName_ParentCtrl');
            if (!area || !aplicar || !area.contains(aplicar) || aplicar.value!=='Aplicar' ||
                !nome || nome.value!==regras[i].nome || !titulo || !linha.contains(titulo) ||
                dias.some(d=>!d || d.type!=='checkbox') ||
                tempos.some(t=>!t || !t.selectedOptions || t.selectedOptions.length!==1)) return null;
            const assinatura = JSON.stringify([vinculo,nome.value,dias.map(d=>d.checked),
                tempos.map(t=>[t.value,t.selectedOptions[0].textContent])]);
            return {vinculo,assinatura,aplicar,titulo,grupo};
        });
        const refs = window[chave](detalhes.map((d,i)=>{
            if (!d || detalhes.some(outro=>!outro) ||
                detalhes.filter(outro=>outro.vinculo===d.vinculo).length!==1 ||
                regras[i].duplicada || regras[i].tipo!=='internet' || regras[i].estado==='incerto') return '';
            return d.assinatura;
        }),pendente);
        regras.forEach((r,i)=>{r.ref=refs[i]});
        if (editar) {
            const falha = {tipo:'mudou'};
            if (!autenticado || !visivel(autenticado) || lista(document,'input[type=password]').length ||
                !editar.ref || refs.filter(ref=>ref===editar.ref).length!==1) return falha;
            const i = refs.indexOf(editar.ref), alvo = regras[i], d = detalhes[i];
            if (alvo.estado!==editar.esperado || alvo.tipo!=='internet' ||
                !['ligado','desligado'].includes(alvo.estado)) return falha;
            if (editar.fase==='abrir') {
                if (!visivel(d.aplicar)) d.titulo.click();
                return {tipo:'aberto'};
            }
            if (editar.fase==='pronto')
                return {tipo:visivel(d.aplicar) && !d.aplicar.disabled ? 'pronto' : 'aguarde'};
            if (editar.fase!=='aplicar' || !visivel(d.aplicar) || d.aplicar.disabled) return falha;
            const radio = estado => unica(linhas[i],estado==='ligado' ?
                'input[type=radio][id^="Enable1:ParentCtrl:"]' : 'input[type=radio][id^="Enable0:ParentCtrl:"]');
            const antigo = radio(alvo.estado);
            const novo = radio(alvo.estado==='ligado'?'desligado':'ligado');
            if (!novo || !antigo || novo.disabled || !antigo.checked || novo.checked) return falha;
            novo.click();
            if (!novo.checked || antigo.checked || !d.aplicar.isConnected ||
                !d.grupo.contains(d.aplicar) || !visivel(d.aplicar) || d.aplicar.disabled) return falha;
            const conferido = ler(0);
            if (conferido.tipo!=='lista' || !conferido.regras[i] || conferido.regras[i].ref!==editar.ref ||
                conferido.regras[i].estado===alvo.estado || !visivel(autenticado) ||
                lista(document,'input[type=password]').length) return falha;
            d.aplicar.click();
            return {tipo:'enviado'};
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
