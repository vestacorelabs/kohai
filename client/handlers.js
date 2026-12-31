/* The page's own handlers with no inline code. The build turns onclick="..." (and onchange, oninput and the rest)
   into data-onclick="...", and this reader runs them, so the content policy refuses every inline handler
   (script-src-attr 'none'): a handler slipped into the page does not run.
   It reads a small part of JavaScript (calls, assignments, if, const, arrows) and reaches only the page's own
   functions and state, never the browser's network, storage or code tools. */
(function(){
'use strict';
const BUILT=new Set(Object.getOwnPropertyNames(window));  // the browser's own names, before the page adds its own
const DENY=new Set(['constructor','__proto__','prototype','__defineGetter__','__defineSetter__','__lookupGetter__',
  '__lookupSetter__','eval','Function','fetch','XMLHttpRequest','WebSocket','EventSource','cookie','write','writeln',
  'opener','location','defaultView','ownerDocument','contentWindow','contentDocument','view','parent','top',
  'frames','self','window','globalThis','sendBeacon','importScripts','postMessage','srcdoc','insertAdjacentHTML',
  'outerHTML','createContextualFragment','execCommand','localStorage','sessionStorage','indexedDB','caches','navigator']);
const NEW_OK=new Set(['Event','Date','CustomEvent']);
const WIN={get __inline(){return window.__inline}};
const BUILTIN={undefined:undefined,NaN:NaN,Infinity:Infinity,Math:Math,JSON:{parse:JSON.parse,stringify:JSON.stringify},
  Object:{assign:Object.assign,keys:Object.keys,values:Object.values,entries:Object.entries},
  Array:{isArray:Array.isArray,from:Array.from},String:String,Number:Number,Boolean:Boolean,parseInt:parseInt,
  parseFloat:parseFloat,isNaN:isNaN,encodeURIComponent:encodeURIComponent,decodeURIComponent:decodeURIComponent,
  Event:Event,CustomEvent:CustomEvent,Date:Date,document:document,window:WIN,console:console,
  setTimeout:(f,t)=>typeof f==='function'?setTimeout(f,t):0,clearTimeout:clearTimeout,
  requestAnimationFrame:f=>typeof f==='function'?requestAnimationFrame(f):0,
  scrollTo:function(){return window.scrollTo.apply(window,arguments)}};
const BAD=v=>v===window||v===Function||v===eval||v===document.defaultView;
function guard(v){if(BAD(v))throw new Error('handler: blocked');return v}

/* ---- reading ---- */
const PUN=['===','!==','...','**','==','!=','<=','>=','&&','||','??','=>','++','--','+=','-=','*=','?.',
  '(',')','{','}','[',']',';',',','.','?',':','=','+','-','*','/','%','<','>','!'];
function lex(src){
  const t=[];let i=0;const n=src.length;
  while(i<n){
    const c=src[i];
    if(c===' '||c==='\n'||c==='\t'||c==='\r'){i++;continue}
    if(c>='0'&&c<='9'||(c==='.'&&src[i+1]>='0'&&src[i+1]<='9')){const m=/^(\d*\.?\d+(?:e[+-]?\d+)?)/i.exec(src.slice(i));t.push(['n',parseFloat(m[1])]);i+=m[1].length;continue}
    if(c==="'"||c==='"'){let j=i+1,s='';
      while(j<n&&src[j]!==c){
        if(src[j]==='\\'){const e=src[++j];
          if(e==='n')s+='\n';else if(e==='t')s+='\t';else if(e==='r')s+='\r';else if(e==='b')s+='\b';else if(e==='0')s+='\0';
          else if(e==='u'){if(src[j+1]==='{'){const k=src.indexOf('}',j);s+=String.fromCodePoint(parseInt(src.slice(j+2,k),16));j=k}else{s+=String.fromCharCode(parseInt(src.substr(j+1,4),16));j+=4}}
          else if(e==='x'){s+=String.fromCharCode(parseInt(src.substr(j+1,2),16));j+=2}
          else if(e==='\n'){}else s+=e;
          j++}else s+=src[j++]}
      if(j>=n)throw new Error('handler: open string');t.push(['s',s]);i=j+1;continue}
    if(/[A-Za-z_$]/.test(c)){const m=/^[A-Za-z_$][\w$]*/.exec(src.slice(i));t.push(['i',m[0]]);i+=m[0].length;continue}
    const p=PUN.find(p=>src.startsWith(p,i));
    if(!p)throw new Error('handler: cannot read "'+c+'"');
    t.push(['p',p]);i+=p.length}
  t.push(['e']);return t}

function parse(src){
  const T=lex(src);let k=0;
  const peek=(o)=>T[k+(o||0)],is=(v,o)=>{const x=T[k+(o||0)];return x[0]==='p'&&x[1]===v},isW=w=>{const x=T[k];return x[0]==='i'&&x[1]===w};
  const eat=v=>{if(!is(v))throw new Error('handler: expected '+v);k++};
  function program(){const b=[];while(peek()[0]!=='e'){if(is(';')){k++;continue}b.push(stmt())}return b}
  function stmt(){
    if(is('{')){k++;const b=[];while(!is('}')){if(is(';')){k++;continue}b.push(stmt())}k++;return['block',b]}
    if(isW('if')){k++;eat('(');const c=expr();eat(')');const a=stmt();let b=null;if(isW('else')){k++;b=stmt()}return['if',c,a,b]}
    if(isW('const')||isW('let')||isW('var')){k++;const d=[];do{const nm=peek();if(nm[0]!=='i')throw new Error('handler: name');k++;let v=null;if(is('=')){k++;v=asg()}d.push([nm[1],v])}while(is(',')&&++k);end();return['decl',d]}
    if(isW('return')){k++;const v=(is(';')||is('}')||peek()[0]==='e')?null:expr();end();return['ret',v]}
    const e=expr();end();return['ex',e]}
  function end(){if(is(';'))k++}
  function expr(){let e=asg();while(is(',')){k++;e=['seq',e,asg()]}return e}
  function arrowAhead(){
    if(peek()[0]==='i'&&is('=>',1))return true;
    if(!is('('))return false;let d=0,j=k;
    for(;T[j][0]!=='e';j++){const x=T[j];if(x[0]==='p'){if(x[1]==='(')d++;else if(x[1]===')'){d--;if(!d)break}}}
    const nx=T[j+1];return nx&&nx[0]==='p'&&nx[1]==='=>'}
  function arrow(){
    const ps=[];
    if(peek()[0]==='i'){ps.push(peek()[1]);k++}
    else{eat('(');while(!is(')')){const x=peek();if(x[0]!=='i')throw new Error('handler: parameter');ps.push(x[1]);k++;if(is(','))k++}k++}
    eat('=>');
    if(is('{')){return['fn',ps,stmt(),false]}
    return['fn',ps,asg(),true]}
  function asg(){
    if(arrowAhead())return arrow();
    const l=cond();
    if(is('=')||is('+=')||is('-=')||is('*=')){const op=peek()[1];k++;
      if(l[0]!=='id'&&l[0]!=='mem')throw new Error('handler: cannot assign');return['asg',op,l,asg()]}
    return l}
  function cond(){const c=bin(0);if(is('?')){k++;const a=asg();eat(':');return['cond',c,a,asg()]}return c}
  const LV=[['??'],['||'],['&&'],['===','!==','==','!='],['<','>','<=','>=','instanceof','in'],['+','-'],['*','/','%']];
  function bin(l){
    if(l===LV.length)return un();
    let a=bin(l+1);
    for(;;){const x=peek();const op=x[0]==='p'||(x[0]==='i'&&(x[1]==='instanceof'||x[1]==='in'))?x[1]:null;
      if(!op||LV[l].indexOf(op)<0)return a;k++;a=[l<3?'log':'bin',op,a,bin(l+1)]}}
  function un(){
    const x=peek();
    if(x[0]==='p'&&(x[1]==='!'||x[1]==='-'||x[1]==='+')){k++;return['un',x[1],un()]}
    if(x[0]==='p'&&(x[1]==='++'||x[1]==='--')){k++;return['upd',x[1],true,un()]}
    if(x[0]==='i'&&(x[1]==='typeof'||x[1]==='delete'||x[1]==='void')){k++;return['un',x[1],un()]}
    let e=post();
    if(is('++')||is('--')){const op=peek()[1];k++;e=['upd',op,false,e]}
    return e}
  function args(){const a=[];eat('(');while(!is(')')){if(is('...')){k++;a.push(['spread',asg()])}else a.push(asg());if(is(','))k++;else break}eat(')');return a}
  function post(){
    let e;
    if(isW('new')){k++;let c=prim();while(is('.')){k++;c=['mem',c,['s',peek()[1]],false,false];k++}e=['new',c,is('(')?args():[]]}
    else e=prim();
    for(;;){
      if(is('.')){k++;const x=peek();if(x[0]!=='i')throw new Error('handler: name');k++;e=['mem',e,['s',x[1]],false,false]}
      else if(is('?.')){k++;if(is('(')){e=['call',e,args(),true]}else if(is('[')){k++;const p=expr();eat(']');e=['mem',e,p,true,true]}else{const x=peek();k++;e=['mem',e,['s',x[1]],false,true]}}
      else if(is('[')){k++;const p=expr();eat(']');e=['mem',e,p,true,false]}
      else if(is('(')){e=['call',e,args(),false]}
      else return e}}
  function prim(){
    const x=peek();
    if(x[0]==='n'){k++;return['n',x[1]]}
    if(x[0]==='s'){k++;return['s',x[1]]}
    if(x[0]==='i'){k++;
      if(x[1]==='true')return['n',true];if(x[1]==='false')return['n',false];if(x[1]==='null')return['n',null];
      if(x[1]==='this')return['this'];return['id',x[1]]}
    if(is('(')){k++;const e=expr();eat(')');return e}
    if(is('[')){k++;const a=[];while(!is(']')){if(is('...')){k++;a.push(['spread',asg()])}else a.push(asg());if(is(','))k++;else break}eat(']');return['arr',a]}
    if(is('{')){k++;const o=[];while(!is('}')){const kx=peek();let key;
        if(is('[')){k++;key=expr();eat(']')}else{if(kx[0]!=='i'&&kx[0]!=='s'&&kx[0]!=='n')throw new Error('handler: key');k++;key=['s',String(kx[1])]}
        if(is(':')){k++;o.push([key,asg()])}else o.push([key,['id',kx[1]]]);
        if(is(','))k++;else break}
      eat('}');return['obj',o]}
    throw new Error('handler: unexpected '+(x[1]===undefined?'end':x[1]))}
  return program()}

/* ---- running ---- */
function Ret(v){this.v=v}
function Scope(up,self,ev){this.v=Object.create(null);this.c=Object.create(null);this.up=up;this.self=self;this.ev=ev}
function look(sc,n){
  for(let s=sc;s;s=s.up)if(n in s.v)return s.v[n];
  if(n==='event')return sc.ev;
  if(Object.prototype.hasOwnProperty.call(BUILTIN,n))return BUILTIN[n];
  const G=window.__HG;if(G&&Object.prototype.hasOwnProperty.call(G,n))return G[n]();
  if(!BUILT.has(n)&&Object.prototype.hasOwnProperty.call(window,n))return guard(window[n]);
  throw new ReferenceError(n+' is not defined')}
function store(sc,n,v){
  for(let s=sc;s;s=s.up)if(n in s.v){if(s.c[n])throw new TypeError('Assignment to constant variable.');s.v[n]=v;return v}
  const H=window.__HS;if(H&&Object.prototype.hasOwnProperty.call(H,n)){H[n](v);return v}
  if(!BUILT.has(n)&&Object.prototype.hasOwnProperty.call(window,n)){window[n]=v;return v}
  throw new ReferenceError(n+' is not defined')}
function key(p){const s=typeof p==='symbol'?p:String(p);if(DENY.has(s))throw new Error('handler: blocked '+s);return s}
function get(o,p){if(o==null)throw new TypeError('Cannot read properties of '+o);return guard(o[key(p)])}
function run(n,sc){
  switch(n[0]){
    case 'n':case 's':return n[1];
    case 'this':return sc.self;
    case 'id':return look(sc,n[1]);
    case 'mem':{const o=run(n[1],sc);if(n[4]&&o==null)return undefined;return get(o,n[3]?run(n[2],sc):n[2][1])}
    case 'call':{let f,self;
      if(n[1][0]==='mem'){self=run(n[1][1],sc);if(n[1][4]&&self==null)return undefined;f=get(self,n[1][3]?run(n[1][2],sc):n[1][2][1])}
      else{f=run(n[1],sc);self=undefined}
      if(n[3]&&f==null)return undefined;
      if(typeof f!=='function')throw new TypeError((n[1][0]==='id'?n[1][1]:'value')+' is not a function');
      guard(f);return guard(f.apply(self,list(n[2],sc)))}
    case 'new':{const c=run(n[1],sc);if(!(n[1][0]==='id'&&NEW_OK.has(n[1][1])))throw new Error('handler: blocked new');return new c(...list(n[2],sc))}
    case 'arr':return list(n[1],sc);
    case 'obj':{const o={};for(const [kk,v] of n[1])o[key(run(kk,sc))]=run(v,sc);return o}
    case 'un':{const op=n[1];
      if(op==='delete'){const t=n[2];if(t[0]!=='mem')return true;const o=run(t[1],sc);return delete o[key(t[3]?run(t[2],sc):t[2][1])]}
      if(op==='typeof'){if(n[2][0]==='id'){try{return typeof run(n[2],sc)}catch(e){if(e instanceof ReferenceError)return 'undefined';throw e}}return typeof run(n[2],sc)}
      const v=run(n[2],sc);return op==='!'?!v:op==='-'?-v:op==='+'?+v:undefined}
    case 'log':{const a=run(n[2],sc),op=n[1];
      if(op==='&&')return a&&run(n[3],sc);if(op==='||')return a||run(n[3],sc);if(op==='??')return a!=null?a:run(n[3],sc);
      throw new Error('handler: '+op)}
    case 'bin':{const a=run(n[2],sc),b=run(n[3],sc);
      switch(n[1]){case '+':return a+b;case '-':return a-b;case '*':return a*b;case '/':return a/b;case '%':return a%b;
        case '<':return a<b;case '>':return a>b;case '<=':return a<=b;case '>=':return a>=b;case 'instanceof':return a instanceof b;case 'in':return key(a) in b;
        case '===':return a===b;case '!==':return a!==b;case '==':return a==b;case '!=':return a!=b}
      throw new Error('handler: '+n[1])}
    case 'cond':return run(n[1],sc)?run(n[2],sc):run(n[3],sc);
    case 'seq':run(n[1],sc);return run(n[2],sc);
    case 'asg':{const t=n[2];let v=run(n[3],sc);
      if(n[1]!=='='){const o=run(t,sc);v=n[1]==='+='?o+v:n[1]==='-='?o-v:o*v}
      return put(t,v,sc)}
    case 'upd':{const o=+run(n[3],sc),v=n[1]==='++'?o+1:o-1;put(n[3],v,sc);return n[2]?v:o}
    case 'fn':{const ps=n[1],body=n[2],ex=n[3];
      return function(){const s=new Scope(sc,sc.self,sc.ev);ps.forEach((p,i)=>{s.v[p]=arguments[i]});
        if(ex)return run(body,s);try{exec(body,s)}catch(e){if(e instanceof Ret)return e.v;throw e}}}
    case 'spread':throw new Error('handler: spread');
  }
  throw new Error('handler: '+n[0])}
function list(a,sc){const r=[];for(const x of a){if(x[0]==='spread')r.push(...run(x[1],sc));else r.push(run(x,sc))}return r}
function put(t,v,sc){
  if(t[0]==='id')return store(sc,t[1],v);
  const o=run(t[1],sc);if(o==null)throw new TypeError('Cannot set properties of '+o);o[key(t[3]?run(t[2],sc):t[2][1])]=v;return v}
function exec(st,sc){
  switch(st[0]){
    case 'ex':run(st[1],sc);return;
    case 'block':{const s=new Scope(sc,sc.self,sc.ev);for(const x of st[1])exec(x,s);return}
    case 'if':if(run(st[1],sc))exec(st[2],sc);else if(st[3])exec(st[3],sc);return;
    case 'decl':for(const [nm,v] of st[1])sc.v[nm]=v?run(v,sc):undefined;return;
    case 'ret':throw new Ret(st[1]?run(st[1],sc):undefined);
  }}
const CACHE=new Map();
function compile(code){let p=CACHE.get(code);if(!p){p=parse(code);if(CACHE.size>3000)CACHE.clear();CACHE.set(code,p)}return p}
// the event as the handler saw it inline: currentTarget is the element itself, not the document
function local(e,el){return new Proxy(e,{get(t,p){if(p==='currentTarget')return el;if(p==='view')return undefined;const v=t[p];return typeof v==='function'?v.bind(t):v}})}
function fire(el,code,e){
  const sc=new Scope(null,el,local(e,el));let r;
  try{for(const st of compile(code))exec(st,sc)}
  catch(x){if(x instanceof Ret)r=x.v;else{if(typeof reportError==='function')reportError(x);else setTimeout(()=>{throw x});return}}
  if(r===false)e.preventDefault()}
window.__runCode=function(el,code,e){if(el&&code)fire(el,String(code),e||new Event('change'))};
// events that rise to the document: every element on the way up runs its own handler, until one stops the rise
['click','change','input','keydown','keyup','keypress','mousedown','mouseup','dragover','dragstart','dragend','drop','submit','dblclick','contextmenu','paste'].forEach(t=>{
  document.addEventListener(t,e=>{
    const a='data-on'+t;let el=e.target;if(el&&el.nodeType!==1)el=el.parentElement;
    for(;el&&el.nodeType===1;el=el.parentElement){
      if(el.hasAttribute(a)){fire(el,el.getAttribute(a),e);if(e.cancelBubble){e.stopImmediatePropagation();break}}}
  })});
// events that stay on their element: only the element itself
[['focus','focusin'],['blur','focusout'],['toggle','toggle'],['load','load'],['error','error'],['scroll','scroll']].forEach(([t,real])=>{
  document.addEventListener(real,e=>{const el=e.target;if(el&&el.nodeType===1&&el.hasAttribute('data-on'+t))fire(el,el.getAttribute('data-on'+t),e)},true)});
window.__parseHandler=parse;  // for the build's own check
})();
