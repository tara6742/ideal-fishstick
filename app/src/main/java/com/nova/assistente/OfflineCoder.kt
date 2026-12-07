package com.nova.assistente

/**
 * Programa sem chave: monta mini apps prontos (uma página HTML) a partir do que você pede.
 * Funciona 100% no celular. Só faz os modelos abaixo; para qualquer outra ideia, use a chave da Claude.
 */
object OfflineCoder {

    private class T(val title: String, val css: String, val body: String, val js: String)

    val NAMES = "calculadora, jogo da velha, cronômetro, timer, lista de tarefas, lista de compras, contador, sorteador, " +
        "dado, jogo da memória, pedra papel e tesoura, adivinhe o número, IMC, gerador de senha, jogo da cobrinha, " +
        "bloco de notas, desenho, conversor de unidades, relógio, lanterna e tabuada"

    /** Devolve a resposta com um bloco de código HTML, ou null se não tiver modelo para o pedido. */
    fun generate(request: String): String? {
        val n = NovaBrain.norm(request)
        val t = pick(n) ?: return null
        val html = page(t)
        return "Fiz o app ${t.title}. Ele roda dentro do celular, sem internet.\n```html\n$html\n```"
    }

    fun unavailable(): String =
        "Sem a chave da Claude eu só sei montar apps prontos: $NAMES. " +
            "Diga, por exemplo: criar um app de cronômetro. Para outras ideias, use a chave nos Ajustes."

    private fun has(n: String, re: String) = Regex(re).containsMatchIn(n)

    private fun pick(n: String): T? = when {
        has(n, "\\bcalculadora\\b") -> CALC
        has(n, "\\b(velha|jogo da velha)\\b") -> VELHA
        has(n, "\\b(cronometro)\\b") -> CRONO
        has(n, "\\b(timer|temporizador|regressiv\\w*|contagem regressiva)\\b") -> TIMER
        has(n, "\\b(compras)\\b") -> todo("Lista de compras")
        has(n, "\\b(tarefas?|to do|todo|afazeres|lembretes?)\\b") -> todo("Lista de tarefas")
        has(n, "\\b(contador|placar)\\b") -> CONTADOR
        has(n, "\\b(sorteador|sorteio|sortear|roleta|dado|dados)\\b") -> SORTEIO
        has(n, "\\b(memoria)\\b") -> MEMORIA
        has(n, "\\b(pedra papel|pedra papel e tesoura|jokenpo)\\b") -> PPT
        has(n, "\\b(adivinh\\w*|numero secreto|descubra o numero)\\b") -> ADIVINHE
        has(n, "\\b(imc|massa corporal)\\b") -> IMC
        has(n, "\\b(senha|senhas)\\b") -> SENHA
        has(n, "\\b(cobra|cobrinha|snake)\\b") -> COBRA
        has(n, "\\b(notas|anotacoes|bloco de notas|caderno)\\b") -> NOTAS
        has(n, "\\b(desenho|desenhar|pintar|paint|quadro|rabisco)\\b") -> DESENHO
        has(n, "\\b(conversor|converter|conversao)\\b") -> CONVERSOR
        has(n, "\\b(relogio|horas)\\b") -> RELOGIO
        has(n, "\\b(lanterna)\\b") -> LANTERNA
        has(n, "\\b(tabuada)\\b") -> TABUADA
        else -> null
    }

    private fun page(t: T): String = """<!doctype html>
<html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${t.title}</title><style>
*{box-sizing:border-box}body{margin:0;font-family:sans-serif;background:#0b1620;color:#e8f4f8;display:flex;flex-direction:column;align-items:center;padding:16px;min-height:100vh}
h1{font-size:20px;margin:8px 0 16px;color:#00e5ff}
button{background:#00bcd4;color:#001;border:0;border-radius:12px;padding:12px 16px;font-size:18px;margin:4px}
button:active{filter:brightness(.8)}
input,textarea,select{background:#12232f;color:#e8f4f8;border:1px solid #2a4a5c;border-radius:10px;padding:10px;font-size:18px;width:100%;max-width:420px;margin:4px 0}
${t.css}
</style></head><body><h1>${t.title}</h1>${t.body}<script>${t.js}</script></body></html>"""

    // ------------------------------------------------------------------

    private val CALC = T("Calculadora",
        ".g{display:grid;grid-template-columns:repeat(4,1fr);gap:6px;width:100%;max-width:340px}.g button{margin:0;padding:18px 0;font-size:22px}",
        """<input id="d" readonly value="0" style="text-align:right;font-size:32px;margin-bottom:8px;max-width:340px"><div class="g" id="g"></div>""",
        """var keys=['7','8','9','÷','4','5','6','×','1','2','3','-','0','.','=','+','C'];
var e='';var d=document.getElementById('d');
keys.forEach(function(k){var b=document.createElement('button');b.textContent=k;b.onclick=function(){press(k)};document.getElementById('g').appendChild(b)});
function press(k){
 if(k=='C'){e='';d.value='0';return}
 if(k=='='){try{var x=e.replace(/×/g,'*').replace(/÷/g,'/');if(x.replace(/[0-9+\-*\/(). ]/g,'')!=='')throw 1;var r=Function('return '+x)();d.value=String(Math.round(r*1e8)/1e8);e=d.value}catch(err){d.value='Erro';e=''}return}
 e+=k;d.value=e}""")

    private val VELHA = T("Jogo da velha",
        ".b{display:grid;grid-template-columns:repeat(3,90px);gap:6px;margin:12px}.b button{width:90px;height:90px;font-size:40px;margin:0;background:#12232f;color:#00e5ff}#st{font-size:20px}",
        """<div id="st">Sua vez (X)</div><div class="b" id="b"></div><button onclick="reset()">Novo jogo</button>""",
        """var t,over,L=[[0,1,2],[3,4,5],[6,7,8],[0,3,6],[1,4,7],[2,5,8],[0,4,8],[2,4,6]];
function reset(){t=Array(9).fill('');over=false;draw();document.getElementById('st').textContent='Sua vez (X)'}
function draw(){var b=document.getElementById('b');b.innerHTML='';t.forEach(function(v,i){var c=document.createElement('button');c.textContent=v;c.onclick=function(){play(i)};b.appendChild(c)})}
function win(p){return L.some(function(l){return l.every(function(i){return t[i]==p})})}
function say(m){over=true;document.getElementById('st').textContent=m}
function end(){if(win('X')){say('Você ganhou!');return true}if(win('O')){say('O computador ganhou');return true}if(t.every(Boolean)){say('Empate');return true}return false}
function play(i){if(over||t[i])return;t[i]='X';if(!end()){cpu();end()}draw()}
function find(p){for(var k=0;k<L.length;k++){var l=L[k],v=l.map(function(i){return t[i]});if(v.filter(function(x){return x==p}).length==2&&v.indexOf('')>=0)return l[v.indexOf('')]}return -1}
function cpu(){var m=find('O');if(m<0)m=find('X');if(m<0&&!t[4])m=4;if(m<0){var f=[];t.forEach(function(v,i){if(!v)f.push(i)});m=f[Math.floor(Math.random()*f.length)]}t[m]='O'}
reset();""")

    private val CRONO = T("Cronômetro", "",
        """<div id="t" style="font-size:54px;font-family:monospace;margin:20px">00:00.0</div><div><button onclick="go()">Iniciar / Pausar</button><button onclick="lap()">Volta</button><button onclick="rs()">Zerar</button></div><ol id="l"></ol>""",
        """var st=0,acc=0,run=false,iv;
function fmt(ms){var m=Math.floor(ms/60000),s=Math.floor(ms%60000/1000),d=Math.floor(ms%1000/100);return (m<10?'0':'')+m+':'+(s<10?'0':'')+s+'.'+d}
function now(){return acc+(run?Date.now()-st:0)}
function up(){document.getElementById('t').textContent=fmt(now())}
function go(){if(run){acc+=Date.now()-st;run=false;clearInterval(iv)}else{st=Date.now();run=true;iv=setInterval(up,100)}}
function lap(){var li=document.createElement('li');li.textContent=fmt(now());document.getElementById('l').insertBefore(li,document.getElementById('l').firstChild)}
function rs(){run=false;acc=0;clearInterval(iv);up();document.getElementById('l').innerHTML=''}""")

    private val TIMER = T("Timer", "",
        """<div>Minutos: <input id="m" type="number" value="5" min="1" style="max-width:120px"></div><div id="t" style="font-size:54px;font-family:monospace;margin:20px">05:00</div><button onclick="go()">Iniciar</button><button onclick="rs()">Parar</button>""",
        """var iv,left=0;
function show(){var m=Math.floor(left/60),s=left%60;document.getElementById('t').textContent=(m<10?'0':'')+m+':'+(s<10?'0':'')+s}
function beep(){try{var c=new (window.AudioContext||window.webkitAudioContext)(),o=c.createOscillator();o.connect(c.destination);o.start();setTimeout(function(){o.stop()},900)}catch(e){}}
function go(){clearInterval(iv);left=Math.round(parseFloat(document.getElementById('m').value||'1')*60);show();iv=setInterval(function(){left--;show();if(left<=0){clearInterval(iv);document.getElementById('t').textContent='Acabou!';beep()}},1000)}
function rs(){clearInterval(iv)}""")

    private fun todo(title: String) = T(title, "",
        """<div style="display:flex;gap:6px;width:100%;max-width:420px"><input id="i" placeholder="Novo item"><button onclick="add()">+</button></div><ul id="l" style="list-style:none;padding:0;width:100%;max-width:420px"></ul>""",
        """var key='nova-lista';var items=[];try{items=JSON.parse(localStorage.getItem(key)||'[]')}catch(e){}
function save(){try{localStorage.setItem(key,JSON.stringify(items))}catch(e){}}
function render(){var l=document.getElementById('l');l.innerHTML='';items.forEach(function(it,i){var li=document.createElement('li');li.style.cssText='display:flex;align-items:center;gap:8px;padding:8px;border-bottom:1px solid #2a4a5c;font-size:18px';var c=document.createElement('input');c.type='checkbox';c.style.width='24px';c.checked=it.d;c.onchange=function(){it.d=c.checked;save();render()};var s=document.createElement('span');s.textContent=it.t;s.style.flex='1';if(it.d)s.style.textDecoration='line-through';var x=document.createElement('button');x.textContent='✕';x.onclick=function(){items.splice(i,1);save();render()};li.appendChild(c);li.appendChild(s);li.appendChild(x);l.appendChild(li)})}
function add(){var v=document.getElementById('i');if(!v.value.trim())return;items.push({t:v.value.trim(),d:false});v.value='';save();render()}
render();""")

    private val CONTADOR = T("Contador", "",
        """<div id="n" style="font-size:96px;margin:24px">0</div><div><button onclick="ch(-1)" style="font-size:32px">−</button><button onclick="ch(1)" style="font-size:32px">+</button></div><button onclick="ch(0)">Zerar</button>""",
        """var n=0;try{n=parseInt(localStorage.getItem('nova-contador')||'0')||0}catch(e){}
function ch(v){n=v==0?0:n+v;document.getElementById('n').textContent=n;try{localStorage.setItem('nova-contador',n)}catch(e){}}
document.getElementById('n').textContent=n;""")

    private val SORTEIO = T("Sorteador",
        "textarea{height:140px}",
        """<textarea id="a" placeholder="Um nome por linha"></textarea><button onclick="sorteia()">Sortear nome</button><button onclick="dado()">Rolar dado</button><div id="r" style="font-size:32px;margin:20px;text-align:center"></div>""",
        """function sorteia(){var l=document.getElementById('a').value.split('\n').map(function(s){return s.trim()}).filter(Boolean);document.getElementById('r').textContent=l.length?l[Math.floor(Math.random()*l.length)]:'Escreva alguns nomes'}
function dado(){document.getElementById('r').textContent='🎲 '+(Math.floor(Math.random()*6)+1)}""")

    private val MEMORIA = T("Jogo da memória",
        ".b{display:grid;grid-template-columns:repeat(4,72px);gap:8px;margin:12px}.b button{width:72px;height:72px;font-size:32px;margin:0;background:#12232f;color:#e8f4f8}",
        """<div id="st">Encontre os pares</div><div class="b" id="b"></div><button onclick="start()">Novo jogo</button>""",
        """var em=['🐶','🐱','🦊','🐼','🐸','🦁','🐵','🐙'];var cards,first=null,lock=false,pairs=0;
function start(){cards=em.concat(em).sort(function(){return Math.random()-.5});pairs=0;first=null;lock=false;var b=document.getElementById('b');b.innerHTML='';cards.forEach(function(v,i){var c=document.createElement('button');c.textContent='?';c.onclick=function(){flip(c,i)};b.appendChild(c)});document.getElementById('st').textContent='Encontre os pares'}
function flip(c,i){if(lock||c.disabled||c.textContent!='?')return;c.textContent=cards[i];if(first===null){first=[c,i];return}
var a=first;first=null;if(cards[a[1]]==cards[i]){a[0].disabled=true;c.disabled=true;pairs++;if(pairs==8)document.getElementById('st').textContent='Você ganhou!'}else{lock=true;setTimeout(function(){a[0].textContent='?';c.textContent='?';lock=false},700)}}
start();""")

    private val PPT = T("Pedra, papel e tesoura", "",
        """<div style="font-size:20px;margin:8px" id="p">Você 0 x 0 Nova</div><div><button onclick="j(0)" style="font-size:40px">✊</button><button onclick="j(1)" style="font-size:40px">✋</button><button onclick="j(2)" style="font-size:40px">✌️</button></div><div id="r" style="font-size:22px;margin:16px;text-align:center"></div>""",
        """var a=0,b=0,E=['✊','✋','✌️'];
function j(m){var c=Math.floor(Math.random()*3),r;if(m==c)r='Empate';else if((m+1)%3==c){r='Você perdeu';b++}else{r='Você ganhou!';a++}
document.getElementById('r').textContent='Você: '+E[m]+'  Nova: '+E[c]+'  →  '+r;document.getElementById('p').textContent='Você '+a+' x '+b+' Nova'}""")

    private val ADIVINHE = T("Adivinhe o número", "",
        """<div>Pensei num número de 1 a 100.</div><input id="g" type="number" placeholder="Seu palpite"><button onclick="ok()">Chutar</button><div id="r" style="font-size:22px;margin:16px;text-align:center"></div><button onclick="nv()">Novo jogo</button>""",
        """var s,n;function nv(){s=Math.floor(Math.random()*100)+1;n=0;document.getElementById('r').textContent='';document.getElementById('g').value=''}
function ok(){var v=parseInt(document.getElementById('g').value);if(!v)return;n++;var r=document.getElementById('r');if(v==s)r.textContent='Acertou em '+n+' tentativas!';else r.textContent=v<s?'É maior ⬆️':'É menor ⬇️'}
nv();""")

    private val IMC = T("Calculadora de IMC", "",
        """<input id="p" type="number" placeholder="Peso (kg)"><input id="a" type="number" placeholder="Altura (m), ex.: 1.70" step="0.01"><button onclick="c()">Calcular</button><div id="r" style="font-size:22px;margin:16px;text-align:center"></div>""",
        """function c(){var p=parseFloat(document.getElementById('p').value),a=parseFloat(document.getElementById('a').value);if(!p||!a){document.getElementById('r').textContent='Preencha os dois campos';return}
var i=p/(a*a),k=i<18.5?'abaixo do peso':i<25?'peso normal':i<30?'sobrepeso':'obesidade';document.getElementById('r').textContent='IMC '+i.toFixed(1)+': '+k+'. É só uma referência, converse com um profissional de saúde.'}""")

    private val SENHA = T("Gerador de senha", "",
        """<div>Tamanho: <input id="n" type="number" value="14" min="6" max="64" style="max-width:100px"></div><button onclick="g()">Gerar senha</button><div id="r" style="font-size:22px;margin:16px;word-break:break-all;text-align:center"></div>""",
        """function g(){var c='abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#%&*?',n=Math.min(64,Math.max(6,parseInt(document.getElementById('n').value)||14)),a=new Uint32Array(n);crypto.getRandomValues(a);var s='';for(var i=0;i<n;i++)s+=c[a[i]%c.length];document.getElementById('r').textContent=s}""")

    private val COBRA = T("Jogo da cobrinha",
        "canvas{background:#12232f;border-radius:8px;touch-action:none}",
        """<div id="sc">Pontos: 0</div><canvas id="c" width="300" height="300"></canvas><div><button onclick="go(0,-1)">⬆️</button></div><div><button onclick="go(-1,0)">⬅️</button><button onclick="go(0,1)">⬇️</button><button onclick="go(1,0)">➡️</button></div><button onclick="init()">Reiniciar</button>""",
        """var c=document.getElementById('c'),x=c.getContext('2d'),N=15,S=20,sn,dir,food,sc,iv,dead;
function init(){sn=[{x:7,y:7}];dir={x:1,y:0};sc=0;dead=false;place();clearInterval(iv);iv=setInterval(step,150);document.getElementById('sc').textContent='Pontos: 0';draw()}
function place(){do{food={x:Math.floor(Math.random()*N),y:Math.floor(Math.random()*N)}}while(sn.some(function(p){return p.x==food.x&&p.y==food.y}))}
function step(){if(dead)return;var h={x:sn[0].x+dir.x,y:sn[0].y+dir.y};if(h.x<0||h.y<0||h.x>=N||h.y>=N||sn.some(function(p){return p.x==h.x&&p.y==h.y})){dead=true;document.getElementById('sc').textContent='Fim! Pontos: '+sc;return}sn.unshift(h);if(h.x==food.x&&h.y==food.y){sc++;document.getElementById('sc').textContent='Pontos: '+sc;place()}else sn.pop();draw()}
function draw(){x.fillStyle='#12232f';x.fillRect(0,0,300,300);x.fillStyle='#ff5252';x.fillRect(food.x*S,food.y*S,S-2,S-2);x.fillStyle='#00e5ff';sn.forEach(function(p){x.fillRect(p.x*S,p.y*S,S-2,S-2)})}
function go(dx,dy){if(sn.length>1&&dx==-dir.x&&dy==-dir.y)return;dir={x:dx,y:dy}}
var tx,ty;c.addEventListener('touchstart',function(e){tx=e.touches[0].clientX;ty=e.touches[0].clientY},{passive:true});
c.addEventListener('touchend',function(e){var dx=e.changedTouches[0].clientX-tx,dy=e.changedTouches[0].clientY-ty;if(Math.abs(dx)>Math.abs(dy))go(dx>0?1:-1,0);else go(0,dy>0?1:-1)});
init();""")

    private val NOTAS = T("Bloco de notas",
        "textarea{height:60vh;max-width:100%}",
        """<textarea id="t" placeholder="Escreva aqui. Salva sozinho."></textarea>""",
        """var t=document.getElementById('t');try{t.value=localStorage.getItem('nova-notas')||''}catch(e){}
t.addEventListener('input',function(){try{localStorage.setItem('nova-notas',t.value)}catch(e){}});""")

    private val DESENHO = T("Desenho",
        "canvas{background:#fff;border-radius:8px;touch-action:none;max-width:100%}",
        """<canvas id="c" width="340" height="420"></canvas><div><input id="k" type="color" value="#e53935" style="width:70px;height:44px;padding:2px"><button onclick="lim()">Limpar</button></div>""",
        """var c=document.getElementById('c'),x=c.getContext('2d'),on=false;x.lineWidth=4;x.lineCap='round';
function pos(e){var r=c.getBoundingClientRect(),p=e.touches?e.touches[0]:e;return[(p.clientX-r.left)*c.width/r.width,(p.clientY-r.top)*c.height/r.height]}
function st(e){on=true;var p=pos(e);x.strokeStyle=document.getElementById('k').value;x.beginPath();x.moveTo(p[0],p[1]);e.preventDefault()}
function mv(e){if(!on)return;var p=pos(e);x.lineTo(p[0],p[1]);x.stroke();e.preventDefault()}
function en(){on=false}
c.addEventListener('touchstart',st,{passive:false});c.addEventListener('touchmove',mv,{passive:false});c.addEventListener('touchend',en);
c.addEventListener('mousedown',st);c.addEventListener('mousemove',mv);window.addEventListener('mouseup',en);
function lim(){x.clearRect(0,0,c.width,c.height)}""")

    private val CONVERSOR = T("Conversor de unidades", "",
        """<input id="v" type="number" placeholder="Valor"><select id="t"><option value="cf">Celsius → Fahrenheit</option><option value="fc">Fahrenheit → Celsius</option><option value="km">Quilômetros → milhas</option><option value="mk">Milhas → quilômetros</option><option value="kl">Quilos → libras</option><option value="lk">Libras → quilos</option><option value="ml">Metros → pés</option><option value="lm">Pés → metros</option></select><button onclick="c()">Converter</button><div id="r" style="font-size:26px;margin:16px;text-align:center"></div>""",
        """function c(){var v=parseFloat(document.getElementById('v').value),t=document.getElementById('t').value;if(isNaN(v)){document.getElementById('r').textContent='Digite um valor';return}
var f={cf:function(a){return a*9/5+32},fc:function(a){return (a-32)*5/9},km:function(a){return a*0.621371},mk:function(a){return a*1.609344},kl:function(a){return a*2.204623},lk:function(a){return a/2.204623},ml:function(a){return a*3.28084},lm:function(a){return a/3.28084}};
document.getElementById('r').textContent=(Math.round(f[t](v)*1000)/1000).toString().replace('.',',')}""")

    private val RELOGIO = T("Relógio", "",
        """<div id="h" style="font-size:64px;font-family:monospace;margin:30px">--:--:--</div><div id="d" style="font-size:22px"></div>""",
        """function up(){var n=new Date(),p=function(v){return (v<10?'0':'')+v};document.getElementById('h').textContent=p(n.getHours())+':'+p(n.getMinutes())+':'+p(n.getSeconds());document.getElementById('d').textContent=n.toLocaleDateString('pt-BR',{weekday:'long',day:'numeric',month:'long',year:'numeric'})}
up();setInterval(up,1000);""")

    private val LANTERNA = T("Lanterna de tela", "",
        """<button onclick="t()" style="font-size:24px;padding:24px 40px">Ligar / desligar</button>""",
        """var on=false;function t(){on=!on;document.body.style.background=on?'#ffffff':'#0b1620'}""")

    private val TABUADA = T("Tabuada", "",
        """<input id="n" type="number" value="7" style="max-width:120px"><button onclick="g()">Mostrar</button><div id="r" style="font-size:22px;line-height:1.6;margin:16px"></div>""",
        """function g(){var n=parseInt(document.getElementById('n').value)||0,h='';for(var i=1;i<=10;i++)h+=n+' × '+i+' = '+(n*i)+'<br>';document.getElementById('r').innerHTML=h}
g();""")
}
