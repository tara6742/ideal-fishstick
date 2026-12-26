package com.nova.assistente

/**
 * Programa sem chave: monta mini apps prontos (uma página HTML) a partir do que você pede.
 * Funciona 100% no celular. Só faz os modelos abaixo; para qualquer outra ideia, use a chave da Claude.
 */
object OfflineCoder {

    internal class T(val title: String, val css: String, val body: String, val js: String)

    val NAMES = "calculadora, jogo da velha, cronômetro, timer, lista de tarefas, lista de compras, contador, sorteador, " +
        "dado, jogo da memória, pedra papel e tesoura, adivinhe o número, IMC, gerador de senha, jogo da cobrinha, " +
        "bloco de notas, desenho, conversor de unidades, relógio, lanterna, tabuada, pong, flappy, clicker, cara ou coroa, gorjeta, piano, " +
        "teste de reflexo, digitação, paleta de cores, hábitos, contagem de dias, quiz Marvel, quiz de matemática, currículo e site pessoal, " +
        "além de: " + OfflineMore.NAMES + ". Também faço imagens: diga, por exemplo, gere uma imagem de um dragão"

    /** Devolve a resposta com um bloco de código HTML, ou null se não tiver modelo para o pedido. */
    fun generate(request: String): String? {
        val n = NovaBrain.norm(request)
        if (isImage(n)) return image(request)
        NovaRoblox.generate(n)?.let { return it }
        OfflineMore.snippet(n)?.let { return it }
        val t = pick(n) ?: OfflineMore.pick(n) ?: return OfflineMore.generic(request)
        val title = nameOf(request) ?: t.title
        val html = themed(page(t, title), n)
        return "Fiz o app $title. Ele roda dentro do celular, sem internet. Dá para pedir cores (azul, vermelho, verde, roxo, rosa, laranja, claro) e nome (chamado X).\n```html\n$html\n```"
    }

    /** Nome pedido pelo usuário: "chamado Super Lista", "com o nome Meu Site". */
    private fun nameOf(request: String): String? {
        val m = Regex("(?:chamad[oa]|com o nome|de nome|nome)\\s+[\"“]?([\\p{L}0-9][\\p{L}0-9 ]{1,28})", RegexOption.IGNORE_CASE).find(request) ?: return null
        return m.groupValues[1].trim().split(" ").take(4).joinToString(" ").replace("<", "").replace("&", "")
    }

    private val THEMES = listOf(
        Triple("\\b(vermelh\\w*)\\b", "#ff5252", "#e53935"),
        Triple("\\b(verde)\\b", "#69f0ae", "#43a047"),
        Triple("\\b(roxo|roxa|violeta)\\b", "#b388ff", "#7e57c2"),
        Triple("\\b(rosa)\\b", "#ff80ab", "#ec407a"),
        Triple("\\b(laranja)\\b", "#ffab40", "#fb8c00"),
        Triple("\\b(amarel\\w*)\\b", "#ffe082", "#fbc02d")
    )

    private fun themed(html: String, n: String): String {
        var h = html
        for ((re, a, a2) in THEMES) if (has(n, re)) { h = h.replace("#00e5ff", a).replace("#00bcd4", a2); break }
        if (has(n, "\\b(claro|clara|branco|branca)\\b")) {
            h = h.replace("#0b1620", "#f4f8fb").replace("#e8f4f8", "#12232f").replace("#12232f;color:#12232f", "#ffffff;color:#12232f")
        }
        return h
    }

    fun unavailable(): String =
        "Não entendi qual app ou código fazer. Diga, por exemplo: criar um app de cronômetro, criar um jogo de dragão, ou escreva em Python uma função de fatorial. Modelos prontos: $NAMES."

    internal fun has(n: String, re: String) = Regex(re).containsMatchIn(n)

    private fun pick(n: String): T? = when {
        has(n, "\\b(dias para|dias ate|quantos dias falta\\w*|contagem de dias|countdown)\\b") -> CONTAGEM
        has(n, "\\b(curriculo|cv)\\b") -> CURRICULO
        has(n, "\\b(quiz|perguntas e respostas)\\b") -> if (has(n, "\\b(matematica|contas?|soma|tabuada)\\b")) QMAT else QMARVEL
        has(n, "\\b(site|landing|portfolio|portifolio|cartao de visita|pagina pessoal)\\b") -> SITE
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
        has(n, "\\b(pong)\\b") -> PONG
        has(n, "\\b(flappy|flap|passarinho)\\b") -> FLAPPY
        has(n, "\\b(clicker|clique|incremental)\\b") -> CLICKER
        has(n, "\\b(cara ou coroa|moeda)\\b") -> MOEDA
        has(n, "\\b(gorjeta|dividir (a )?conta|racha\\w*)\\b") -> GORJETA
        has(n, "\\b(piano|teclado musical|instrumento)\\b") -> PIANO
        has(n, "\\b(reflexo|reacao)\\b") -> REFLEXO
        has(n, "\\b(digitar|digitacao|datilografia)\\b") -> DIGITAR
        has(n, "\\b(paleta|cores)\\b") -> PALETA
        has(n, "\\b(habitos?|rotina)\\b") -> HABITOS
        else -> null
    }

    internal fun page(t: T, title: String = t.title): String = """<!doctype html>
<html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>$title</title><style>
*{box-sizing:border-box}body{margin:0;font-family:sans-serif;background:#0b1620;color:#e8f4f8;display:flex;flex-direction:column;align-items:center;padding:16px;min-height:100vh}
h1{font-size:20px;margin:8px 0 16px;color:#00e5ff}
button{background:#00bcd4;color:#001;border:0;border-radius:12px;padding:12px 16px;font-size:18px;margin:4px}
button:active{filter:brightness(.8)}
input,textarea,select{background:#12232f;color:#e8f4f8;border:1px solid #2a4a5c;border-radius:10px;padding:10px;font-size:18px;width:100%;max-width:420px;margin:4px 0}
${t.css}
</style></head><body><h1>$title</h1>${t.body}<script>${t.js}</script></body></html>"""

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

    // ------------------------------------------------------------------
    // Novos modelos (v2.5)
    // ------------------------------------------------------------------

    private val PONG = T("Pong",
        "canvas{background:#12232f;border-radius:8px;touch-action:none;max-width:100%}",
        """<canvas id="c" width="300" height="400"></canvas><div>Arraste o dedo para mexer a raquete</div>""",
        """var c=document.getElementById('c'),x=c.getContext('2d'),W=300,H=400,p=110,bx=150,by=200,vx=3,vy=3,s=0;
function mv(e){var r=c.getBoundingClientRect(),q=e.touches?e.touches[0]:e;p=(q.clientX-r.left)*W/r.width-40;p=Math.max(0,Math.min(W-80,p));e.preventDefault()}
c.addEventListener('touchmove',mv,{passive:false});c.addEventListener('touchstart',mv,{passive:false});c.addEventListener('mousemove',mv);
function loop(){x.fillStyle='#12232f';x.fillRect(0,0,W,H);bx+=vx;by+=vy;
if(bx<6||bx>W-6)vx=-vx;if(by<6)vy=-vy;
if(by>H-24&&by<H-10&&bx>p&&bx<p+80&&vy>0){vy=-vy*1.04;vx*=1.04;s++}
if(by>H){s=0;bx=150;by=200;vx=3;vy=3}
x.fillStyle='#00e5ff';x.fillRect(p,H-20,80,10);x.beginPath();x.arc(bx,by,6,0,7);x.fill();
x.fillStyle='#fff';x.font='20px sans-serif';x.fillText('Pontos: '+s,10,24);requestAnimationFrame(loop)}
loop();""")

    private val FLAPPY = T("Flappy",
        "canvas{background:#12232f;border-radius:8px;touch-action:none;max-width:100%}",
        """<canvas id="c" width="320" height="480"></canvas><div>Toque para pular</div>""",
        """var c=document.getElementById('c'),x=c.getContext('2d'),W=320,H=480,y=200,v=0,pipes=[],f=0,s=0,dead=false;
function flap(e){if(dead){y=200;v=0;pipes=[];s=0;f=0;dead=false}else v=-6;if(e&&e.preventDefault)e.preventDefault()}
c.addEventListener('touchstart',flap,{passive:false});c.addEventListener('mousedown',flap);
function loop(){x.fillStyle='#12232f';x.fillRect(0,0,W,H);
if(!dead){v+=0.35;y+=v;f++;if(f%90==1)pipes.push({x:W,g:60+Math.random()*(H-260),d:0});
 pipes.forEach(function(p){p.x-=2.2;if(!p.d&&p.x+40<60){p.d=1;s++}
 if(72>p.x&&48<p.x+40&&(y-12<p.g||y+12>p.g+130))dead=true});
 pipes=pipes.filter(function(p){return p.x>-50});
 if(y>H||y<0)dead=true}
x.fillStyle='#69f0ae';pipes.forEach(function(p){x.fillRect(p.x,0,40,p.g);x.fillRect(p.x,p.g+130,40,H)});
x.fillStyle='#00e5ff';x.beginPath();x.arc(60,y,12,0,7);x.fill();
x.fillStyle='#fff';x.font='16px sans-serif';x.fillText(dead?'Fim! Toque para jogar de novo. Pontos: '+s:'Pontos: '+s,10,26);requestAnimationFrame(loop)}
loop();""")

    private val CLICKER = T("Clicker", "",
        """<div id="n" style="font-size:56px;margin:10px">0</div><button id="b" style="font-size:40px;padding:30px 50px">👆</button><div id="u" style="margin-top:14px"></div>""",
        """var n=0,pc=1,auto=0,c1=10,c2=50;
try{var s=JSON.parse(localStorage.getItem('nova-clk')||'{}');n=s.n||0;pc=s.pc||1;auto=s.auto||0;c1=s.c1||10;c2=s.c2||50}catch(e){}
function save(){try{localStorage.setItem('nova-clk',JSON.stringify({n:n,pc:pc,auto:auto,c1:c1,c2:c2}))}catch(e){}}
function draw(){document.getElementById('n').textContent=n;var u=document.getElementById('u');u.innerHTML='';
 [['+1 por toque ('+c1+')',function(){if(n>=c1){n-=c1;pc++;c1=Math.ceil(c1*1.6)}}],['+1 por segundo ('+c2+')',function(){if(n>=c2){n-=c2;auto++;c2=Math.ceil(c2*1.7)}}]].forEach(function(a){var q=document.createElement('button');q.textContent=a[0];q.onclick=function(){a[1]();draw();save()};u.appendChild(q)})}
document.getElementById('b').onclick=function(){n+=pc;draw();save()};
setInterval(function(){if(auto){n+=auto;draw();save()}},1000);draw();""")

    private val MOEDA = T("Cara ou coroa", "",
        """<div id="m" style="font-size:90px;margin:20px">🪙</div><button onclick="t()">Jogar a moeda</button><div id="r" style="font-size:26px;margin:14px"></div>""",
        """function t(){var m=document.getElementById('m'),k=0;var iv=setInterval(function(){m.textContent=k%2?'🪙':'⚪';k++;if(k>8){clearInterval(iv);var c=Math.random()<0.5;m.textContent=c?'👑':'🦁';document.getElementById('r').textContent=c?'Coroa':'Cara'}},90)}""")

    private val GORJETA = T("Gorjeta e conta dividida", "",
        """<input id="a" type="number" placeholder="Valor da conta (R$)"><input id="p" type="number" value="10" placeholder="Gorjeta (%)"><input id="q" type="number" value="1" placeholder="Pessoas"><button onclick="c()">Calcular</button><div id="r" style="font-size:22px;line-height:1.6;margin:14px;text-align:center"></div>""",
        """function c(){var a=parseFloat(document.getElementById('a').value),p=parseFloat(document.getElementById('p').value)||0,q=parseInt(document.getElementById('q').value)||1;
if(isNaN(a)){document.getElementById('r').textContent='Digite o valor da conta';return}
var g=a*p/100,t=a+g,f=function(v){return 'R$ '+v.toFixed(2).replace('.',',')};
document.getElementById('r').innerHTML='Gorjeta: '+f(g)+'<br>Total: '+f(t)+'<br>Cada pessoa paga: <b>'+f(t/q)+'</b>'}""")

    private val PIANO = T("Piano", "#k{display:flex;flex-wrap:wrap;justify-content:center}",
        """<div id="k"></div><div>Toque nas teclas</div>""",
        """var N=[['Dó',261.63],['Ré',293.66],['Mi',329.63],['Fá',349.23],['Sol',392],['Lá',440],['Si',493.88],['Dó',523.25]];var A=null;
N.forEach(function(k){var b=document.createElement('button');b.textContent=k[0];b.style.cssText='width:70px;height:160px;background:#fff;color:#000';b.onclick=function(){play(k[1])};document.getElementById('k').appendChild(b)});
function play(f){try{A=A||new (window.AudioContext||window.webkitAudioContext)();var o=A.createOscillator(),g=A.createGain();o.frequency.value=f;o.type='triangle';g.gain.setValueAtTime(0.4,A.currentTime);g.gain.exponentialRampToValueAtTime(0.001,A.currentTime+0.8);o.connect(g);g.connect(A.destination);o.start();o.stop(A.currentTime+0.8)}catch(e){}}""")

    private val REFLEXO = T("Teste de reflexo", "",
        """<button id="b" style="width:260px;height:260px;border-radius:50%;font-size:22px">Toque para começar</button><div id="m" style="font-size:20px;margin:16px;text-align:center"></div>""",
        """var st=0,t0=0,to=0,b=document.getElementById('b'),m=document.getElementById('m');
b.onclick=function(){if(st==0){st=1;b.style.background='#e53935';m.textContent='Espere ficar verde…';to=setTimeout(function(){st=2;t0=Date.now();b.style.background='#43a047';m.textContent='JÁ!'},1000+Math.random()*3000)}
else if(st==1){clearTimeout(to);st=0;b.style.background='#00bcd4';m.textContent='Cedo demais! Toque para tentar de novo.'}
else{var r=Date.now()-t0;st=0;b.style.background='#00bcd4';m.textContent=r+' ms.';try{var bs=+localStorage.getItem('nova-rfx')||9999;if(r<bs){localStorage.setItem('nova-rfx',r);bs=r}m.textContent+=' Recorde: '+bs+' ms. Toque para jogar de novo.'}catch(e){}}}""")

    private val DIGITAR = T("Teste de digitação", "",
        """<div id="p" style="font-size:24px;margin:12px;text-align:center"></div><input id="i" autocomplete="off" autocapitalize="off" placeholder="Digite aqui"><div id="r" style="font-size:20px;margin:12px"></div>""",
        """var S=['o rato roeu a roupa do rei de roma','nova e uma assistente feita no celular','quem canta seus males espanta','a pressa e inimiga da perfeicao','vingadores unidos venceremos'];
var cur='',t0=0,i=document.getElementById('i'),p=document.getElementById('p'),r=document.getElementById('r');
function nv(){cur=S[Math.floor(Math.random()*S.length)];p.textContent=cur;i.value='';t0=0}
i.addEventListener('input',function(){if(!t0)t0=Date.now();if(i.value.toLowerCase()==cur){var s=(Date.now()-t0)/1000,w=cur.split(' ').length/(s/60);r.textContent='Tempo: '+s.toFixed(1)+'s · '+Math.round(w)+' palavras por minuto';nv()}});nv();""")

    private val PALETA = T("Paleta de cores", "",
        """<div id="p" style="width:100%;display:flex;flex-direction:column;align-items:center"></div><button onclick="g()">Nova paleta</button>""",
        """function g(){var h=document.getElementById('p');h.innerHTML='';for(var i=0;i<5;i++){var c='#'+('000000'+Math.floor(Math.random()*16777215).toString(16)).slice(-6);var d=document.createElement('div');d.style.cssText='background:'+c+';width:100%;max-width:340px;height:70px;margin:4px;border-radius:12px;display:flex;align-items:center;justify-content:center;color:#fff;text-shadow:0 0 4px #000;font-size:20px';d.textContent=c.toUpperCase();h.appendChild(d)}}g();""")

    private val HABITOS = T("Hábitos", "",
        """<input id="n" placeholder="Novo hábito (ex.: beber água)"><button onclick="add()">Adicionar</button><div id="l" style="width:100%;max-width:420px"></div>""",
        """var K='nova-hab',L=[];try{L=JSON.parse(localStorage.getItem(K)||'[]')}catch(e){}
var today=new Date().toISOString().slice(0,10);
function sv(){try{localStorage.setItem(K,JSON.stringify(L))}catch(e){}}
function dr(){var o=document.getElementById('l');o.innerHTML='';L.forEach(function(h,ix){var d=document.createElement('div');d.style.cssText='display:flex;align-items:center;gap:8px;margin:6px 0;font-size:20px';var done=h.d.indexOf(today)>=0;
var b=document.createElement('button');b.textContent=done?'✅':'⬜';b.onclick=function(){if(done)h.d=h.d.filter(function(z){return z!=today});else h.d.push(today);sv();dr()};
var t=document.createElement('span');t.textContent=h.n+' ('+h.d.length+' dias)';t.style.flex='1';
var x=document.createElement('button');x.textContent='🗑';x.onclick=function(){L.splice(ix,1);sv();dr()};d.appendChild(b);d.appendChild(t);d.appendChild(x);o.appendChild(d)})}
function add(){var v=document.getElementById('n').value.trim();if(v){L.push({n:v,d:[]});document.getElementById('n').value='';sv();dr()}}dr();""")

    private val CONTAGEM = T("Contagem de dias", "",
        """<input id="n" placeholder="Nome do evento"><input id="d" type="date"><button onclick="s()">Salvar</button><div id="r" style="font-size:26px;margin:20px;text-align:center"></div>""",
        """function s(){try{localStorage.setItem('nova-cd',JSON.stringify({n:document.getElementById('n').value,d:document.getElementById('d').value}))}catch(e){}sh()}
function sh(){var o=null;try{o=JSON.parse(localStorage.getItem('nova-cd'))}catch(e){}if(!o||!o.d)return;var t=new Date(o.d+'T00:00:00'),n=new Date();n.setHours(0,0,0,0);var k=Math.round((t-n)/864e5);
document.getElementById('r').textContent=k>0?'Faltam '+k+' dias para '+(o.n||'o evento'):k==0?'É hoje! '+(o.n||''):'Já passou há '+(-k)+' dias';document.getElementById('n').value=o.n||'';document.getElementById('d').value=o.d}sh();""")

    private const val QUIZ_BODY = """<div id="q" style="font-size:22px;margin:12px;text-align:center"></div><div id="o" style="width:100%;max-width:380px"></div><div id="r" style="margin:12px;font-size:18px"></div>"""
    private const val QUIZ_JS = """var i=0,s=0,q=document.getElementById('q'),o=document.getElementById('o'),r=document.getElementById('r');
function show(){if(i>=Q.length){q.textContent='Fim! Você acertou '+s+' de '+Q.length;o.innerHTML='<button onclick="location.reload()">Jogar de novo</button>';return}
q.textContent=(i+1)+'/'+Q.length+' · '+Q[i][0];o.innerHTML='';Q[i][1].forEach(function(t,k){var b=document.createElement('button');b.textContent=t;b.style.display='block';b.style.width='100%';
b.onclick=function(){if(k==Q[i][2]){s++;r.textContent='Acertou! ✅'}else r.textContent='Errou. Era: '+Q[i][1][Q[i][2]];i++;setTimeout(show,900)};o.appendChild(b)})}show();"""

    private val QMARVEL = T("Quiz Marvel", "", QUIZ_BODY,
        """var Q=[['Quem é o Homem de Ferro?',['Tony Stark','Steve Rogers','Bruce Banner'],0],['Qual o nome do martelo do Thor?',['Stormbreaker','Mjölnir','Gungnir'],1],
['De que planeta o Thanos vem?',['Titã','Asgard','Xandar'],0],['Quem é o Capitão América?',['Bucky Barnes','Steve Rogers','Sam Wilson'],1],
['Quem é a Viúva Negra?',['Wanda Maximoff','Natasha Romanoff','Carol Danvers'],1],['Quem é o mercenário tagarela?',['Deadpool','Venom','Gavião Arqueiro'],0],
['Quem é o Pantera Negra?',['M’Baku','T’Challa','Killmonger'],1],['Quem é o Doutor Estranho?',['Stephen Strange','Peter Parker','Scott Lang'],0],
['Quantas Joias do Infinito existem?',['Quatro','Seis','Oito'],1],['Quem é o Homem-Aranha?',['Miles Morales apenas','Peter Parker','Matt Murdock'],1]];
"""+QUIZ_JS)

    private val QMAT = T("Quiz de matemática", "", QUIZ_BODY,
        """var Q=[];for(var z=0;z<10;z++){var a=Math.floor(Math.random()*12)+2,b=Math.floor(Math.random()*12)+2,op=['+','-','×'][z%3],ans=op=='+'?a+b:op=='-'?a-b:a*b;
var ch=[ans,ans+1+Math.floor(Math.random()*5),ans-1-Math.floor(Math.random()*5)];ch.sort(function(){return Math.random()-0.5});Q.push([a+' '+op+' '+b+' = ?',ch,ch.indexOf(ans)])}
"""+QUIZ_JS)

    private val CURRICULO = T("Currículo", "",
        """<input id="a" placeholder="Seu nome"><input id="b" placeholder="Profissão"><input id="d" placeholder="Contato (telefone, e-mail)"><textarea id="e" rows="3" placeholder="Sobre você"></textarea><input id="h" placeholder="Habilidades, separadas por vírgula"><div id="c" style="background:#fff;color:#111;padding:18px;border-radius:12px;width:100%;max-width:420px;margin-top:12px"></div><button onclick="window.print()">Imprimir / salvar em PDF</button>""",
        """function g(i){return document.getElementById(i).value}
function up(){var c=document.getElementById('c');c.innerHTML='';var h=function(tag,t,st){var e=document.createElement(tag);e.textContent=t;if(st)e.style.cssText=st;c.appendChild(e)};
h('h2',g('a')||'Seu nome','margin:0;color:#00796b');h('div',g('b'),'font-size:18px');h('div',g('d'),'color:#555;margin-bottom:8px');h('p',g('e'));
g('h').split(',').forEach(function(s){if(s.trim())h('span',s.trim(),'display:inline-block;background:#e0f2f1;border-radius:10px;padding:4px 10px;margin:3px')})}
['a','b','d','e','h'].forEach(function(i){document.getElementById(i).addEventListener('input',up)});up();""")

    private val SITE = T("Meu site",
        ".hero{text-align:center;padding:30px 10px}.hero h2{font-size:30px;color:#00e5ff;margin:0 0 8px}.cards{display:grid;gap:10px;width:100%;max-width:420px}.cards div{background:#12232f;border-radius:14px;padding:14px}.cards h3{margin:0 0 6px}.cta{display:inline-block;background:#00bcd4;color:#001;padding:12px 22px;border-radius:24px;text-decoration:none;margin-top:10px}[contenteditable]{outline:none}",
        """<div class="hero"><h2 contenteditable>Bem-vindo</h2><p contenteditable>Escreva aqui uma frase sobre você ou sobre o seu negócio.</p><a class="cta" href="#c">Fale comigo</a></div><div class="cards"><div><h3 contenteditable>Serviço 1</h3><p contenteditable>Descreva o que você faz.</p></div><div><h3 contenteditable>Serviço 2</h3><p contenteditable>Descreva o que você faz.</p></div><div><h3 contenteditable>Serviço 3</h3><p contenteditable>Descreva o que você faz.</p></div></div><p id="c" style="margin-top:24px">Contato: <span contenteditable>seu@email.com</span></p><p style="font-size:12px;opacity:.6">Toque em qualquer texto para editar. Fica salvo.</p>""",
        """var E=document.querySelectorAll('[contenteditable]');
try{var s=JSON.parse(localStorage.getItem('nova-site')||'[]');E.forEach(function(e,i){if(s[i])e.textContent=s[i]})}catch(x){}
E.forEach(function(e){e.addEventListener('input',function(){try{localStorage.setItem('nova-site',JSON.stringify(Array.prototype.map.call(E,function(z){return z.textContent})))}catch(x){}})});""")

    // ------------------------------------------------------------------
    // Imagens: serviço gratuito de IA (precisa de internet) + arte gerada no próprio celular como reserva
    // ------------------------------------------------------------------

    private val IMG_WORDS = "imagem|imagens|foto|fotos|figura|ilustracao|arte|wallpaper|logo|logotipo|desenhe|desenha|pintura"

    fun isImage(n: String): Boolean =
        has(n, "\\b($IMG_WORDS)\\b") && !has(n, "\\b(app|aplicativo|jogo|site|programa|codigo|script|pagina|calculadora)\\b")

    private fun imagePrompt(request: String): String {
        var t = request.trim()
        t = t.replace(Regex("^(?:por favor,?\\s*)?(?:me\\s+)?(?:crie|cria|criar|gere|gera|gerar|faca|faça|faz|fazer|desenhe|desenha|desenhar|mostre|mostra)\\s+(?:para mim\\s+)?", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("^(?:uma?|as|os)?\\s*(?:imagens?|fotos?|figura|ilustra[cç][aã]o|arte|wallpaper|logo\\w*|pintura)\\s*(?:de ia|feita por ia|com ia)?\\s*", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("^(?:de|do|da|com|sobre)\\s+", RegexOption.IGNORE_CASE), "").trim()
        return if (t.length < 2) "uma paisagem bonita ao pôr do sol" else t.take(200)
    }

    internal fun jsEsc(s: String) = s.replace("\\", " ").replace("\"", "'").replace("<", " ").replace("\n", " ").replace("\r", " ")

    fun image(request: String): String {
        val pr = imagePrompt(request)
        val t = T("Imagem de IA",
            "img,canvas{max-width:100%;border-radius:12px;background:#12232f}",
            """<img id="i" width="340" height="340" alt="imagem"><canvas id="c" width="340" height="340" style="display:none"></canvas><div id="s" style="margin:10px;text-align:center">Gerando…</div><div><button onclick="gen()">Outra versão</button><button onclick="art()">Arte offline</button><a id="dl" download="nova-arte.png"><button>Baixar arte</button></a></div>""",
            "var P=\"" + jsEsc(pr) + "\";" + IMG_JS)
        val html = page(t)
        return "Vou criar uma imagem de: $pr. Uso um serviço gratuito de IA, que precisa de internet. Sem internet, faço uma arte no próprio celular.\n```html\n$html\n```"
    }

    private const val IMG_JS = """var im=document.getElementById('i'),cv=document.getElementById('c'),st=document.getElementById('s'),tm=0;
function seedR(s){return function(){s=(s*1664525+1013904223)%4294967296;return s/4294967296}}
function art(){clearTimeout(tm);im.style.display='none';cv.style.display='block';var h=0,t=P.toLowerCase();for(var k=0;k<t.length;k++)h=(h*31+t.charCodeAt(k))%1000003;
var R=seedR(h+Math.floor(Math.random()*9999)),x=cv.getContext('2d'),W=340,hue=Math.floor(R()*360),night=true;
if(/mar|oceano|agua|praia|peix/.test(t))hue=200;else if(/fogo|dragao|vulcao|lava|diabo/.test(t))hue=10;else if(/floresta|arvore|natureza|mato|selva/.test(t))hue=120;else if(/flor|rosa|amor|coracao/.test(t))hue=330;else if(/sol|dia|deserto|praia/.test(t))night=false;
var g=x.createLinearGradient(0,0,0,W);if(night){g.addColorStop(0,'hsl('+hue+',60%,8%)');g.addColorStop(1,'hsl('+(hue+40)+',60%,30%)')}else{g.addColorStop(0,'hsl('+(hue+20)+',80%,60%)');g.addColorStop(1,'hsl('+(hue+50)+',90%,85%)')}
x.fillStyle=g;x.fillRect(0,0,W,W);
if(night){x.fillStyle='#fff';for(var i=0;i<70;i++){x.globalAlpha=R();x.fillRect(R()*W,R()*W*0.6,2,2)}x.globalAlpha=1}
x.fillStyle='hsl('+((hue+60)%360)+',90%,'+(night?'85%':'65%')+')';x.beginPath();x.arc(60+R()*220,50+R()*60,26+R()*14,0,7);x.fill();
for(var L=0;L<4;L++){x.fillStyle='hsl('+(hue+L*8)+',45%,'+(14+L*9)+'%)';x.beginPath();x.moveTo(0,W);var y0=190+L*34;for(var px=0;px<=W;px+=20){x.lineTo(px,y0-R()*(70-L*12))}x.lineTo(W,W);x.fill()}
st.textContent='Arte feita no celular, inspirada em: '+P;document.getElementById('dl').href=cv.toDataURL('image/png')}
function gen(){clearTimeout(tm);cv.style.display='none';im.style.display='block';st.textContent='Gerando a imagem… pode levar alguns segundos.';
im.onload=function(){clearTimeout(tm);st.textContent='Pronta! Segure o dedo na imagem para salvar.'};im.onerror=function(){art()};
im.src='https://image.pollinations.ai/prompt/'+encodeURIComponent(P)+'?width=768&height=768&nologo=true&seed='+Math.floor(Math.random()*1000000);
tm=setTimeout(function(){if(!im.complete||im.naturalWidth==0)art()},60000)}
gen();"""
}
