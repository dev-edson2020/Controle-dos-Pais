const {test} = require('node:test');
const assert = require('node:assert/strict');
const {JSDOM} = require('../.tools/tests/node_modules/jsdom');
const js = require('node:fs').readFileSync('app/src/main/assets/painel.js','utf8');

function page(url='http://192.168.1.1/') {
  const w = new JSDOM('<footer id="page_footer">F670L V9.0.11P3N10</footer>',{url,runScripts:'outside-only'}).window;
  w.Element.prototype.getClientRects = function(){return this.closest('[hidden]') ? [] : [{}]};
  Object.defineProperty(w.HTMLElement.prototype,'innerText',{get(){return this.textContent}});
  const read = w.eval(js);
  return {doc:w.document, read, render(html){
    w.document.body.innerHTML = '<footer id="page_footer">F670L V9.0.11P3N10</footer><h1 id="ParentCtrlBar"></h1><div id="ParentCtrl_container">'+html+'</div>';
    return read(0);
  }};
}
function row(n,name,a,b){
  return '<div id="topLine_ParentCtrl:'+n+'"><span id="instName_ParentCtrl:'+n+'">'+name+'</span>'+
    [a,b].map((v,i)=>v==null?'':'<input type="radio" id="Enable'+(1-i)+':ParentCtrl:'+n+'" '+(v?'checked':'')+'>').join('')+'</div>';
}
test('inclusão, renomeação, reordenação e exclusão',()=>{
  const {render}=page();
  const a=row(42,'A',true,false), b=row(5,'B',false,true);
  assert.equal(render(a).regras[0].estado,'ligado');
  assert.equal(render(a+b).regras[1].estado,'desligado');
  assert.equal(render(b+row(42,'C',true,false)).regras[1].nome,'C');
  assert.equal(render(b).regras.length,1);
});
test('não inclui clientes Wi-Fi ou moldes ocultos',()=>{
  assert.equal(page().render('<div>Cliente online</div><div hidden>'+row(3,'Z',true,false)+'</div>'+row(8,'Y',false,true)).regras.length,1);
});
test('estados ausentes ou contraditórios',()=>{
  for (const pair of [[true,true],[false,false],[null,true],[false,null],[null,null]])
    assert.equal(page().render(row(1,'A',...pair)).regras[0].estado,'incerto');
});
test('identificadores ambíguos e nomes ausentes',()=>{
  const {render}=page();
  for(const html of [row(2,'A')+row(2,'B'),row('x','A'),row(3,''),row(1,'A').replace('instName_ParentCtrl:1','instName_ParentCtrl:2')])
    assert.equal(render(html).tipo,'ambiguo');
});
test('nomes repetidos não mesclam linhas',()=>{
  const r=page().render(row(8,'A',false,true)+row(9,'A',true,false)).regras;
  assert.equal(r.length,2);
  assert.ok(r.every(x=>x.duplicada));
});
test('lista vazia e painel incompleto',()=>{
  assert.equal(page().render('').tipo,'aguarde');
  assert.equal(page().render('Criar Novo Item').regras.length,0);
});
test('login sem ler valor e bloqueio de outra origem',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<input type="password">';
  Object.defineProperty(doc.querySelector('input'),'value',{get(){throw Error('acesso proibido')}});
  assert.equal(read(0).tipo,'login');
  assert.equal(page('http://192.168.1.1.example/').read(0).tipo,'bloqueado');
});
test('navegação oficial sem clicar em aplicar',()=>{
  const {doc,read}=page();
  doc.body.insertAdjacentHTML('beforeend','<div id="LogOffLnk"></div><button aria-label="Abrir Menu"></button><a id="internet" hidden></a><a id="parentCtrl" hidden></a><button id="apply"></button>');
  let hits=[];
  doc.addEventListener('click',e=>{hits.push(e.target.id);e.target.nextElementSibling.hidden=false});
  for(let i=0;i<3;i++) assert.equal(read(i).numero,i+1);
  read(3);
  assert.deepEqual(hits,['','internet','parentCtrl']);
});
test('a atualização ignora cards antigos até sair e voltar pelo menu',()=>{
  const {doc,read,render}=page();
  render(row(1,'Antiga',false,true));
  doc.body.insertAdjacentHTML('afterbegin','<button id="LogOffLnk"></button><button aria-label="Abrir Menu"></button><a id="homePage" hidden></a>');
  const home=doc.querySelector('#homePage');
  doc.querySelector('[aria-label]').onclick=()=>home.hidden=false;
  let clicks=0;
  home.onclick=()=>clicks++;
  assert.equal(read(-3).numero,-2);
  assert.equal(read(-2).numero,-1);
  assert.equal(clicks,1);
  assert.equal(read(-1).tipo,'aguarde');
  doc.getElementById('ParentCtrl_container').remove();
  doc.body.append('Dispositivos WLAN');
  assert.equal(read(-1).numero,0);
});
test('login durante atualização e transição com sinais conflitantes',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<input type="password"><button id="LogOffLnk"></button>';
  assert.equal(read(-3).tipo,'aguarde');
  doc.querySelector('button').remove();
  assert.equal(read(-3).tipo,'login');
});
test('classifica a ação individual sem interpretar filtro como bloqueio',()=>{
  const {render}=page();
  const mode=(id,t)=>'<select hidden id="FilterMode:'+id+'"><option selected>'+t+'</option></select>';
  const html=[0,1,2,3,4].map(i=>row(i,'Nome '+i,true,false)).join('')+
    mode(2,'URL Lista Branca')+mode(1,'URL Lista Negra')+mode(0,'Banir Acesso à Internet')+
    mode(4,'Banir Acesso à Internet')+mode(4,'URL Lista Negra');
  assert.deepEqual(Array.from(render(html).regras,r=>r.tipo),['internet','sites','sites','desconhecido','desconhecido']);
});
test('campo de senha secundário não invalida painel autenticado',()=>{
  const {render}=page();
  assert.equal(render(row(1,'Exemplo',false,true)+'<input type="password">').tipo,'lista');
});
test('menu móvel pode ocultar Sair sem expirar durante atualização',()=>{
  const {doc,read}=page();
  doc.body.insertAdjacentHTML('beforeend','<button id="LogOffLnk" hidden></button><a id="homePage"></a>');
  assert.equal(read(-3).numero,-1);
});

const editorMode = id => '<select hidden id="FilterMode:'+id+'"><option selected>Banir Acesso à Internet</option></select>';
const editorRequest = {nome:'Alvo',tipo:'internet',esperado:'desligado'};
function editorPage(html) {
  const f = page();
  f.render(html);
  f.doc.body.insertAdjacentHTML('afterbegin','<button id="LogOffLnk" hidden></button>');
  return f;
}
test('nome e estado sem vínculo nunca autorizam edição',()=>{
  const {doc,read} = editorPage(row(2,'Outro',false,true) + row(9,'Alvo',false,true) +
    editorMode(9) + '<button id="apply">Aplicar</button>');
  const clicks = [];
  doc.addEventListener('click',e=>clicks.push(e.target.id));
  assert.equal(read(0,editorRequest).tipo,'mudou');
  assert.deepEqual(clicks,[]);
  assert.equal(doc.getElementById('Enable0:ParentCtrl:9').checked,true);
});
test('não abre edição se regra sumir, duplicar, trocar estado ou perder ação',()=>{
  for (const html of [
    row(9,'Outro',false,true)+editorMode(9),
    row(9,'Alvo',false,true)+row(10,'Alvo',false,true)+editorMode(9),
    row(9,'Alvo',true,false)+editorMode(9),
    row(9,'Alvo',false,true)
  ]) {
    const {doc,read}=editorPage(html);
    doc.addEventListener('click',()=> assert.fail('clique inesperado'));
    assert.equal(read(0,editorRequest).tipo,'mudou');
  }
});
test('edição exige sessão autenticada',()=>{
  const {read,render}=page();
  render(row(9,'Alvo',false,true)+editorMode(9));
  assert.equal(read(0,editorRequest).tipo,'mudou');
});
function form(n,name,unit,on=false){
  const line=row(n,name,on,!on).replaceAll('type="radio"','type="radio" name="pair'+n+'"');
  const id=k=>k+':'+n;
  const parts=['02','00','00','00','00',unit].map((v,j)=>
    '<input id="'+id('sub_ChildId'+j)+'" value="'+v+'">').join('');
  const days=['EveryDay','Time_Day_Su','Time_Day_M','Time_Day_T','Time_Day_We',
    'Time_Day_Th','Time_Day_Fri','Time_Day_Sa'].map(k=>'<input type="checkbox" id="'+id(k)+'" checked>').join('');
  const time=['StartHour','StartMin','EndHour','EndMin'].map(k=>
    '<select id="'+id(k)+'"><option>01</option><option>02</option></select>').join('');
  return '<div class="form_content">'+line+'<div id="changeArea_MACFilter:'+n+'">'+
    '<input id="Name:ParentCtrl:'+n+'" value="'+name+'">'+parts+days+time+editorMode(n)+
    '<input type="button" value="Aplicar" id="Btn_apply_ParentCtrl:'+n+'"></div></div>';
}
function fixture(){
  const f=page(), saves=[];
  const show=html=>{
    f.render(html);
    f.doc.body.insertAdjacentHTML('afterbegin','<button id="LogOffLnk">Sair</button>');
    return f.read(0).regras;
  };
  f.doc.addEventListener('click',e=>{if(e.target.value==='Aplicar')saves.push(e.target.id)});
  const [r]=show(form(1,'Alvo','01')+form(2,'Outra','02'));
  assert.ok(r.ref);
  return {...f,show,saves,req:{ref:r.ref,esperado:'desligado',fase:'aplicar'}};
}
test('reordenação e novo índice mantêm identidade, somente um Aplicar e releitura nos dois sentidos',()=>{
  const {doc,read,show,saves,req}=fixture();
  const html=form(1,'Outra','02')+form(8,'Alvo','01');
  const rows=show(html);
  assert.equal(rows[1].ref,req.ref);
  assert.equal(read(0,{...req,fase:'abrir'}).tipo,'aberto');
  assert.equal(read(0,req).tipo,'enviado');
  assert.equal(read(0,req).tipo,'mudou');
  assert.deepEqual(saves,['Btn_apply_ParentCtrl:8']);
  const after=show(form(3,'Alvo','01',true)+form(2,'Outra','02'));
  assert.equal(after[0].ref,req.ref);
  assert.equal(after[0].estado,'ligado');
  assert.equal(read(0,{...req,esperado:'ligado'}).tipo,'enviado');
  assert.deepEqual(saves,['Btn_apply_ParentCtrl:8','Btn_apply_ParentCtrl:3']);
  assert.equal(show(html)[1].estado,'desligado');
  assert.ok(!JSON.stringify(read(0)).includes('020000000001'));
});
test('mudanças concorrentes, duplicações ou sessão inválida impedem Aplicar',()=>{
  for(const mutate of [
    f=>f.show(form(1,'Alvo','03')),
    f=>f.show(form(1,'Alvo','01')+form(2,'Outra','01')),
    f=>f.show(form(1,'Alvo','01')+form(2,'Alvo','02')),
    f=>f.show(form(1,'Alvo','01').replace('Banir Acesso à Internet','URL Lista Negra')),
    f=>f.doc.getElementById('StartHour:1').selectedIndex=1,
    f=>f.doc.getElementById('Time_Day_M:1').checked=false,
    f=>f.doc.getElementById('LogOffLnk').remove(),
    f=>f.doc.getElementById('Btn_apply_ParentCtrl:1').remove(),
    f=>f.doc.getElementById('Enable1:ParentCtrl:1').onclick=()=>f.doc.getElementById('EndHour:1').selectedIndex=1
  ]){
    const f=fixture();
    mutate(f);
    assert.equal(f.read(0,f.req).tipo,'mudou');
    assert.deepEqual(f.saves,[]);
  }
});
test('leitura vazia ou parcial após Aplicar conserva o alvo sem repetir o envio',()=>{
  const {doc,read,saves,req}=fixture();
  assert.equal(read(0,req).tipo,'enviado');
  const root=doc.querySelector('#ParentCtrl_container');
  root.innerHTML='Criar Novo Item';
  assert.equal(read(3,null,req.ref).regras.length,0);
  root.innerHTML=form(1,'Outra','02');
  assert.notEqual(read(3,null,req.ref).regras[0].ref,req.ref);
  root.innerHTML+=form(5,'Alvo','01',true);
  const result=read(3,null,req.ref).regras[1];
  assert.equal(result.ref,req.ref);
  assert.equal(result.estado,'ligado');
  assert.equal(saves.length,1);
});
test('esperar pelo botão habilitado não dispara gravação',()=>{
  const {doc,read,saves,req}=fixture();
  const apply=doc.getElementById('Btn_apply_ParentCtrl:1');
  apply.disabled=true;
  const probe={...req,fase:'pronto'};
  assert.equal(read(0,probe).tipo,'aguarde');
  apply.disabled=false;
  assert.equal(read(0,probe).tipo,'pronto');
  assert.equal(saves.length,0);
  assert.equal(read(0,req).tipo,'enviado');
  assert.equal(saves.length,1);
});

test('primeira consulta retoma da página inicial já carregada sem clicar em Início',()=>{
  const {doc,read}=page();
  doc.body.insertAdjacentHTML('beforeend',
    '<div id="LogOffLnk"></div><button id="homePage">Início</button><h1>Dispositivos WLAN</h1>');
  let clicks=0;
  doc.getElementById('homePage').onclick=()=>clicks++;
  assert.equal(read(-3).numero,0);
  assert.equal(clicks,0);
});

test('releitura não aceita tela home enquanto lista antiga está visível',()=>{
  const {doc,read,render}=page();
  render(row(1,'Aurora',true,false));
  doc.body.insertAdjacentHTML('beforeend',
    '<div id="LogOffLnk"></div><button id="homePage">Início</button><h1>Dispositivos WLAN</h1>');
  assert.equal(read(-3).numero,-1);
  assert.equal(read(-1).tipo,'aguarde');
  doc.getElementById('ParentCtrl_container').hidden=true;
  assert.equal(read(-1).numero,0);
});

test('tema Neon preserva o formulário original e não toca na senha ou no envio',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<form method="post" action="/original"><input name="usuario" type="text"><input type="password"><button type="submit">Entrar</button></form>';
  const form=doc.querySelector('form'), senha=form.querySelector('input[type=password]');
  let submissions=0;
  form.addEventListener('submit',()=>submissions++);
  Object.defineProperty(senha,'value',{get(){throw Error('senha não pode ser lida')},set(){throw Error('senha não pode ser alterada')}});
  assert.equal(read(0,null,null,true).tipo,'login');
  assert.ok(doc.getElementById('controlepais-neon-login'));
  assert.equal(read(0,null,null,-1).tema,false);
  assert.equal(doc.querySelector('form'),form);
  assert.equal(read(0,null,null,1).tema,true);
  assert.equal(read(0,null,null,1).tipo,'login');
  assert.equal(doc.querySelectorAll('#controlepais-neon-login').length,1);
  assert.equal(doc.querySelector('form'),form);
  assert.equal(form.getAttribute('action'),'/original');
  assert.equal(submissions,0);
  form.remove();
  read(0);
  assert.equal(doc.getElementById('controlepais-neon-login'),null);
});

test('tema não estiliza tela autenticada ou outra origem',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<input type="password"><button id="LogOffLnk">Sair</button>';
  assert.equal(read(0,null,null,true).tipo,'aguarde');
  assert.equal(doc.getElementById('controlepais-neon-login'),null);
  const outside=page('https://example.invalid/');
  outside.doc.body.innerHTML='<input type="password">';
  assert.equal(outside.read(0,null,null,true).tipo,'bloqueado');
  assert.equal(outside.doc.getElementById('controlepais-neon-login'),null);
});


test('cartão mantém alertas e só esconde elementos decorativos',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<header>Marca</header><footer><span role="alert">Confira seu login</span></footer>'+
    '<div><input type="text"><input type="password"><input type="button" value="Entrar"></div>';
  assert.equal(read(0,null,null,1).tema,true);
  assert.ok(doc.querySelector('header').classList.contains('controlepais-enfeite'));
  assert.ok(!doc.querySelector('footer').classList.contains('controlepais-enfeite'));
  assert.equal(read(0,null,null,-1).tema,false);
  assert.ok(!doc.querySelector('header').classList.contains('controlepais-enfeite'));
});

test('estrutura desconhecida continua com o acesso oficial sem alterações',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<div><input type="password"></div>';
  assert.equal(read(0,null,null,1).tema,false);
  assert.equal(doc.querySelector('.controlepais-neon-form'),null);
});

test('Entrar fica no centro do cartão mesmo quando a célula original está deslocada',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<form><input type="text"><input type="password"><button type="button">Ajuda</button><button type="submit">Entrar</button></form>';
  const form=doc.querySelector('form'), entrar=doc.querySelector('[type=submit]');
  let largura=300;
  form.getBoundingClientRect=()=>({left:10,width:largura});
  entrar.getBoundingClientRect=()=>({left:36+(parseFloat(entrar.style.getPropertyValue('--controlepais-centralizar'))||0),width:100});
  assert.equal(read(0,null,null,1).tema,true);
  assert.equal(entrar.style.getPropertyValue('--controlepais-centralizar'),'74.0px');
  read(0);
  assert.equal(entrar.style.getPropertyValue('--controlepais-centralizar'),'74.0px');
  largura=360;
  read(0);
  assert.equal(entrar.style.getPropertyValue('--controlepais-centralizar'),'104.0px');
  assert.ok(!doc.querySelector('[type=button]').classList.contains('controlepais-entrar'));
  read(0,null,null,-1);
  assert.equal(entrar.style.getPropertyValue('--controlepais-centralizar'),'');
  assert.equal(entrar.closest('form'),form);
});

test('tema alinha os dois campos e remove as alterações no formulário original',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<form><table><tr><td><label for="u">Usuário</label></td><td><input id="u" type="text"></td></tr>'+
    '<tr><td><label for="p">Senha</label></td><td><input id="p" type="password"></td></tr>'+
    '<tr><td><button type="submit">Entrar</button></td></tr></table></form>';
  const inputs=[...doc.querySelectorAll('input')];
  for(const input of inputs) Object.defineProperty(input,'value',{get(){throw Error('campo não deve ser lido')}});
  assert.equal(read(0,null,null,1).tema,true);
  assert.equal(doc.querySelectorAll('.controlepais-campo').length,2);
  assert.equal(doc.querySelectorAll('.controlepais-rotulo').length,2);
  assert.equal(doc.querySelectorAll('.controlepais-linha').length,2);
  assert.equal(doc.querySelectorAll('.controlepais-tabela').length,1);
  assert.equal(read(0,null,null,-1).tema,false);
  assert.equal(doc.querySelectorAll('[class^="controlepais"]').length,0);
  assert.deepEqual([...doc.querySelectorAll('input')],inputs);
});

test('login salvo: captura explícita e envio original, sem ler campos no ciclo normal',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<form action="/original"><input name="u" type="text"><input name="p" type="password"><button type="submit">Entrar</button></form>';
  const user=doc.querySelector('[name=u]'), pass=doc.querySelector('[name=p]');
  let submits=0;
  doc.forms[0].addEventListener('submit',e=>{e.preventDefault();submits++;});
  user.value='teste'; pass.value='senha-ficticia';
  assert.equal(read(0).tipo,'login');
  const captured=read(0,null,null,0,{mode:'capture'});
  assert.equal(captured.tipo,'login_capturado');
  assert.equal(captured.usuario,'teste');
  assert.equal(captured.senha,'senha-ficticia');
  assert.equal(submits,0);
  assert.equal(read(0,null,null,0,{mode:'submit',usuario:'teste',senha:'senha-ficticia',auto:false}).tipo,'login_enviado');
  assert.equal(submits,1);
});
test('relogin automático preenche formulário original só se vazio e não repete envio',()=>{
  const {doc,read}=page();
  doc.body.innerHTML='<form action="/original"><input type="text"><input type="password"><button type="submit">Entrar</button></form>';
  let submits=0;
  doc.forms[0].addEventListener('submit',e=>{e.preventDefault();submits++;});
  const action={mode:'submit',usuario:'teste',senha:'senha-ficticia',auto:true};
  assert.equal(read(0,null,null,0,action).tipo,'login_enviado');
  assert.equal(doc.querySelector('[type=password]').value,'senha-ficticia');
  assert.equal(read(0,null,null,0,action).tipo,'login_editado');
  assert.equal(submits,1);
});
test('login salvo não envia credenciais a outra origem ou formulário ambíguo',()=>{
  const action={mode:'submit',usuario:'teste',senha:'senha-ficticia',auto:true};
  for(const html of [
    '<form action="https://example.invalid/"><input type="text"><input type="password"><button type="submit">Entrar</button></form>',
    '<form><input type="text"><input type="text"><input type="password"><button type="submit">Entrar</button></form>',
    '<form><input type="text"><input type="password"><button type="submit">Entrar</button><button type="submit">Entrar</button></form>',
    '<form><input type="text"><input type="password"><button type="submit" disabled>Entrar</button></form>'
  ]){
    const {doc,read}=page(); doc.body.innerHTML=html;
    assert.equal(read(0,null,null,0,action).tipo,'login_inseguro');
    assert.equal(doc.querySelector('[type=password]').value,'');
  }
  const other=page('https://example.invalid/');other.doc.body.innerHTML='<input type=password>';
  assert.equal(other.read(0,null,null,0,action).tipo,'bloqueado');
});
