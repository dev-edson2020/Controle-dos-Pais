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
test('edição abre somente os detalhes oficiais do alvo sem marcar rádio nem aplicar',()=>{
  const {doc,read} = editorPage(row(2,'Outro',false,true) + row(9,'Alvo',false,true) +
    editorMode(9) + '<button id="apply">Aplicar</button>');
  const clicks = [];
  doc.addEventListener('click',e=>clicks.push(e.target.id));
  assert.equal(read(0,editorRequest).tipo,'editar');
  assert.deepEqual(clicks,['instName_ParentCtrl:9']);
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
