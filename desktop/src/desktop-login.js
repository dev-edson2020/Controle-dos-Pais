(function focusLogin(enable) {
    if (location.origin !== 'http://192.168.1.1') return false;
    const id='controlepais-desktop-login';
    function clear() {
        document.getElementById(id)?.remove();
        document.documentElement.classList.remove('cp-desktop-login');
        document.body?.classList.remove('cp-desktop-login');
        document.querySelectorAll('.cp-desktop-ancestor').forEach(el=>el.classList.remove('cp-desktop-ancestor'));
    }
    if(!enable){clear();return false;}
    const card=document.querySelector('.controlepais-neon-form');
    const visible=el=>el.getClientRects().length>0&&getComputedStyle(el).visibility==='visible';
    // Só decora quando o formulário original foi identificado com segurança.
    const alerts=[...document.querySelectorAll('[role=alert],[role=alertdialog],dialog[open],iframe')]
        .filter(el=>visible(el) && (!card || !card.contains(el)));
    if(!card||!card.querySelector('input[type=password]')||alerts.length){
        clear();return false;
    }
    if(document.getElementById(id)) return true;
    for(let node=card.parentElement;node&&node!==document.body&&node!==document.documentElement;node=node.parentElement)
        node.classList.add('cp-desktop-ancestor');

    const style=document.createElement('style');style.id=id;
    style.textContent=[
        'html.cp-desktop-login,body.cp-desktop-login{height:100%!important;min-height:0!important;',
        'margin:0!important;overflow:hidden!important;background:#080f19!important}',
        '.cp-desktop-login body::before{content:"";position:fixed;inset:0;background:#080f19;z-index:2147483000}',
        '.cp-desktop-ancestor{position:static!important;overflow:visible!important;transform:none!important;',
        'filter:none!important;perspective:none!important;z-index:auto!important;contain:none!important;isolation:auto!important;',
        'clip-path:none!important;opacity:1!important;will-change:auto!important}',
        '.cp-desktop-login .controlepais-neon-form{position:fixed!important;z-index:2147483001!important;',
        'top:50%!important;left:50%!important;right:auto!important;bottom:auto!important;',
        'transform:translate(-50%,-50%)!important;box-sizing:border-box!important;margin:0!important;',
        'width:min(400px,calc(100vw - 28px))!important;max-width:none!important;min-width:0!important;',
        'max-height:calc(100vh - 24px)!important;height:auto!important;overflow:auto!important;',
        'padding:24px!important;background:#111e2c!important;border:1px solid #2d475b!important;',
        'border-radius:18px!important}',
        '.cp-desktop-login .controlepais-neon-form div,.cp-desktop-login .controlepais-neon-form table,',
        '.cp-desktop-login .controlepais-neon-form tbody,.cp-desktop-login .controlepais-neon-form tr,',
        '.cp-desktop-login .controlepais-neon-form td,.cp-desktop-login .controlepais-neon-form th{',
        'box-sizing:border-box!important;max-width:100%!important;min-width:0!important;',
        'background-color:transparent!important;color:#edf8ff!important}',
        '.cp-desktop-login .controlepais-neon-form table,.cp-desktop-login .controlepais-neon-form td{background-image:none!important}',
        '.cp-desktop-login .controlepais-neon-form label{color:#b8d9e8!important}',
        '.cp-desktop-login .controlepais-neon-form .controlepais-campo{width:100%!important}',
        '.cp-desktop-login .controlepais-neon-form button,.cp-desktop-login .controlepais-neon-form input[type=submit],',
        '.cp-desktop-login .controlepais-neon-form input[type=button]{max-width:100%!important}'
    ].join(' ');
    document.head.appendChild(style);
    document.documentElement.classList.add('cp-desktop-login');
    document.body.classList.add('cp-desktop-login');
    return true;
})
