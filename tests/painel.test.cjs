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
