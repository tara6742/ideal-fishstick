package com.nova.assistente

import com.nova.assistente.OfflineCoder.T

/**
 * Mais programação sem chave: +17 mini apps/jogos prontos, trechos de código em Python/JavaScript/Kotlin
 * e um montador genérico que cria um app ou jogo "de qualquer coisa" na hora (a partir do tema que você disser).
 */
object OfflineMore {

    val NAMES = "2048, forca, campo minado, pegue as estrelas, bingo, pomodoro, controle de gastos, flashcards, diário, juros compostos, " +
        "sorteio de times, calculadora de idade, letreiro LED, desconto, gerador de ideias, cartão de aniversário, " +
        "e qualquer \"app de ...\" ou \"jogo de ...\" (eu monto na hora). Também escrevo funções em Python, JavaScript e Kotlin"

    // ------------------------------------------------------------------
    // Trechos de código
    // ------------------------------------------------------------------

    private class S(val re: String, val title: String, val py: String, val js: String, val kt: String)

    private val SNIPS = listOf(
        S("fatorial", "fatorial",
            "def fatorial(n):\n    r = 1\n    for i in range(2, n + 1):\n        r *= i\n    return r\n\nprint(fatorial(5))  # 120",
            "function fatorial(n) {\n  let r = 1;\n  for (let i = 2; i <= n; i++) r *= i;\n  return r;\n}\nconsole.log(fatorial(5)); // 120",
            "fun fatorial(n: Int): Long {\n    var r = 1L\n    for (i in 2..n) r *= i\n    return r\n}\n\nfun main() {\n    println(fatorial(5)) // 120\n}"),
        S("fibonacci", "Fibonacci",
            "def fib(n):\n    a, b = 0, 1\n    for _ in range(n):\n        a, b = b, a + b\n    return a\n\nprint([fib(i) for i in range(10)])",
            "function fib(n) {\n  let a = 0, b = 1;\n  for (let i = 0; i < n; i++) [a, b] = [b, a + b];\n  return a;\n}\nconsole.log(Array.from({length: 10}, (_, i) => fib(i)));",
            "fun fib(n: Int): Long {\n    var a = 0L\n    var b = 1L\n    repeat(n) { val t = a + b; a = b; b = t }\n    return a\n}\n\nfun main() {\n    println((0 until 10).map { fib(it) })\n}"),
        S("(numero )?primo|primos", "número primo",
            "def eh_primo(n):\n    if n < 2:\n        return False\n    i = 2\n    while i * i <= n:\n        if n % i == 0:\n            return False\n        i += 1\n    return True\n\nprint(eh_primo(17))  # True",
            "function ehPrimo(n) {\n  if (n < 2) return false;\n  for (let i = 2; i * i <= n; i++) if (n % i === 0) return false;\n  return true;\n}\nconsole.log(ehPrimo(17)); // true",
            "fun ehPrimo(n: Int): Boolean {\n    if (n < 2) return false\n    var i = 2\n    while (i * i <= n) {\n        if (n % i == 0) return false\n        i++\n    }\n    return true\n}\n\nfun main() {\n    println(ehPrimo(17))\n}"),
        S("palindromo", "palíndromo",
            "def palindromo(t):\n    s = ''.join(c.lower() for c in t if c.isalnum())\n    return s == s[::-1]\n\nprint(palindromo('Socorram-me, subi no onibus em Marrocos'))",
            "function palindromo(t) {\n  const s = t.toLowerCase().replace(/[^a-z0-9]/g, '');\n  return s === s.split('').reverse().join('');\n}\nconsole.log(palindromo('arara')); // true",
            "fun palindromo(t: String): Boolean {\n    val s = t.lowercase().filter { it.isLetterOrDigit() }\n    return s == s.reversed()\n}\n\nfun main() {\n    println(palindromo(\"arara\"))\n}"),
        S("inverter (um |o )?(texto|string|palavra)|reverter", "inverter texto",
            "def inverter(t):\n    return t[::-1]\n\nprint(inverter('Nova'))  # avoN",
            "const inverter = t => t.split('').reverse().join('');\nconsole.log(inverter('Nova')); // avoN",
            "fun inverter(t: String) = t.reversed()\n\nfun main() {\n    println(inverter(\"Nova\"))\n}"),
        S("fizz ?buzz", "FizzBuzz",
            "for i in range(1, 101):\n    if i % 15 == 0:\n        print('FizzBuzz')\n    elif i % 3 == 0:\n        print('Fizz')\n    elif i % 5 == 0:\n        print('Buzz')\n    else:\n        print(i)",
            "for (let i = 1; i <= 100; i++) {\n  console.log(i % 15 === 0 ? 'FizzBuzz' : i % 3 === 0 ? 'Fizz' : i % 5 === 0 ? 'Buzz' : i);\n}",
            "fun main() {\n    for (i in 1..100) {\n        println(when {\n            i % 15 == 0 -> \"FizzBuzz\"\n            i % 3 == 0 -> \"Fizz\"\n            i % 5 == 0 -> \"Buzz\"\n            else -> i.toString()\n        })\n    }\n}"),
        S("bubble ?sort|ordenar|ordenacao|ordena", "ordenar lista (bubble sort)",
            "def bubble(v):\n    v = list(v)\n    for i in range(len(v)):\n        for j in range(len(v) - 1 - i):\n            if v[j] > v[j + 1]:\n                v[j], v[j + 1] = v[j + 1], v[j]\n    return v\n\nprint(bubble([5, 2, 9, 1]))  # [1, 2, 5, 9]",
            "function bubble(v) {\n  v = [...v];\n  for (let i = 0; i < v.length; i++)\n    for (let j = 0; j < v.length - 1 - i; j++)\n      if (v[j] > v[j + 1]) [v[j], v[j + 1]] = [v[j + 1], v[j]];\n  return v;\n}\nconsole.log(bubble([5, 2, 9, 1]));",
            "fun bubble(l: List<Int>): List<Int> {\n    val v = l.toMutableList()\n    for (i in v.indices) for (j in 0 until v.size - 1 - i)\n        if (v[j] > v[j + 1]) { val t = v[j]; v[j] = v[j + 1]; v[j + 1] = t }\n    return v\n}\n\nfun main() {\n    println(bubble(listOf(5, 2, 9, 1)))\n}"),
        S("busca binaria", "busca binária",
            "def busca(v, x):\n    a, b = 0, len(v) - 1\n    while a <= b:\n        m = (a + b) // 2\n        if v[m] == x:\n            return m\n        if v[m] < x:\n            a = m + 1\n        else:\n            b = m - 1\n    return -1\n\nprint(busca([1, 3, 5, 7, 9], 7))  # 3",
            "function busca(v, x) {\n  let a = 0, b = v.length - 1;\n  while (a <= b) {\n    const m = Math.floor((a + b) / 2);\n    if (v[m] === x) return m;\n    if (v[m] < x) a = m + 1; else b = m - 1;\n  }\n  return -1;\n}\nconsole.log(busca([1, 3, 5, 7, 9], 7)); // 3",
            "fun busca(v: List<Int>, x: Int): Int {\n    var a = 0\n    var b = v.size - 1\n    while (a <= b) {\n        val m = (a + b) / 2\n        if (v[m] == x) return m\n        if (v[m] < x) a = m + 1 else b = m - 1\n    }\n    return -1\n}\n\nfun main() {\n    println(busca(listOf(1, 3, 5, 7, 9), 7))\n}"),
        S("vogais", "contar vogais",
            "def vogais(t):\n    return sum(1 for c in t.lower() if c in 'aeiou')\n\nprint(vogais('Marvel'))  # 2",
            "const vogais = t => (t.toLowerCase().match(/[aeiou]/g) || []).length;\nconsole.log(vogais('Marvel')); // 2",
            "fun vogais(t: String) = t.lowercase().count { it in \"aeiou\" }\n\nfun main() {\n    println(vogais(\"Marvel\"))\n}"),
        S("par ou impar|pares?|impares?", "par ou ímpar",
            "def tipo(n):\n    return 'par' if n % 2 == 0 else 'ímpar'\n\nprint(tipo(7))  # ímpar",
            "const tipo = n => (n % 2 === 0 ? 'par' : 'ímpar');\nconsole.log(tipo(7)); // ímpar",
            "fun tipo(n: Int) = if (n % 2 == 0) \"par\" else \"ímpar\"\n\nfun main() {\n    println(tipo(7))\n}"),
        S("media", "média de uma lista",
            "def media(v):\n    return sum(v) / len(v)\n\nprint(media([7, 8, 9]))  # 8.0",
            "const media = v => v.reduce((a, b) => a + b, 0) / v.length;\nconsole.log(media([7, 8, 9])); // 8",
            "fun media(v: List<Double>) = v.sum() / v.size\n\nfun main() {\n    println(media(listOf(7.0, 8.0, 9.0)))\n}"),
        S("maior (numero|valor|elemento)|maximo", "maior número da lista",
            "def maior(v):\n    m = v[0]\n    for x in v:\n        if x > m:\n            m = x\n    return m\n\nprint(maior([3, 9, 2]))  # 9",
            "const maior = v => Math.max(...v);\nconsole.log(maior([3, 9, 2])); // 9",
            "fun maior(v: List<Int>) = v.max()\n\nfun main() {\n    println(maior(listOf(3, 9, 2)))\n}"),
        S("celsius|fahrenheit|temperatura", "Celsius para Fahrenheit",
            "def c_para_f(c):\n    return c * 9 / 5 + 32\n\nprint(c_para_f(100))  # 212.0",
            "const cParaF = c => c * 9 / 5 + 32;\nconsole.log(cParaF(100)); // 212",
            "fun cParaF(c: Double) = c * 9 / 5 + 32\n\nfun main() {\n    println(cParaF(100.0))\n}"),
        S("ola mundo|hello world", "Olá, mundo",
            "print('Olá, mundo!')", "console.log('Olá, mundo!');", "fun main() {\n    println(\"Olá, mundo!\")\n}"),
        S("contar palavras|quantas palavras", "contar palavras",
            "def palavras(t):\n    return len(t.split())\n\nprint(palavras('a Nova sabe programar'))  # 4",
            "const palavras = t => t.trim().split(/\\s+/).length;\nconsole.log(palavras('a Nova sabe programar')); // 4",
            "fun palavras(t: String) = t.trim().split(Regex(\"\\\\s+\")).size\n\nfun main() {\n    println(palavras(\"a Nova sabe programar\"))\n}"),
        S("jogo de adivinhar|adivinhar numero", "adivinhar o número (terminal)",
            "import random\n\nsegredo = random.randint(1, 100)\nwhile True:\n    t = int(input('Chute: '))\n    if t < segredo:\n        print('Maior')\n    elif t > segredo:\n        print('Menor')\n    else:\n        print('Acertou!')\n        break",
            "const segredo = Math.floor(Math.random() * 100) + 1;\nfunction chute(t) {\n  if (t < segredo) return 'Maior';\n  if (t > segredo) return 'Menor';\n  return 'Acertou!';\n}\nconsole.log(chute(50));",
            "fun main() {\n    val segredo = (1..100).random()\n    while (true) {\n        val t = readLine()!!.toInt()\n        if (t < segredo) println(\"Maior\") else if (t > segredo) println(\"Menor\") else { println(\"Acertou!\"); break }\n    }\n}")
    )

    /** Pedido de função/código em linguagem de programação. Devolve a resposta com bloco de código, ou null. */
    fun snippet(n: String): String? {
        if (OfflineCoder.has(n, "\\b(app|aplicativo|jogo|site|imagem)\\b")) return null
        val lang = when {
            OfflineCoder.has(n, "\\b(kotlin|android)\\b") -> "kotlin"
            OfflineCoder.has(n, "\\b(javascript|js|node)\\b") -> "javascript"
            OfflineCoder.has(n, "\\b(python|py)\\b") -> "python"
            OfflineCoder.has(n, "\\b(funcao|algoritmo|codigo|script|trecho)\\b") -> "python"
            else -> return null
        }
        val s = SNIPS.firstOrNull { Regex("\\b(${it.re})\\b").containsMatchIn(n) } ?: return null
        val code = when (lang) { "kotlin" -> s.kt; "javascript" -> s.js; else -> s.py }
        val nome = when (lang) { "kotlin" -> "Kotlin"; "javascript" -> "JavaScript"; else -> "Python" }
        return "Aqui está ${s.title} em $nome. Se quiser em outra linguagem, diga: em Kotlin, em JavaScript ou em Python.\n```$lang\n$code\n```"
    }

    // ------------------------------------------------------------------
    // Novos mini apps
    // ------------------------------------------------------------------

    internal fun pick(n: String): T? = when {
        OfflineCoder.has(n, "\\b(2048)\\b") -> G2048
        OfflineCoder.has(n, "\\b(forca)\\b") -> FORCA
        OfflineCoder.has(n, "\\b(campo minado|minesweeper)\\b") -> MINAS
        OfflineCoder.has(n, "\\b(estrelas?|pegar estrelas|catch)\\b") -> ESTRELAS
        OfflineCoder.has(n, "\\b(bingo)\\b") -> BINGO
        OfflineCoder.has(n, "\\b(pomodoro|foco e pausa)\\b") -> POMODORO
        OfflineCoder.has(n, "\\b(gastos?|despesas?|financas|orcamento)\\b") -> GASTOS
        OfflineCoder.has(n, "\\b(flashcards?|cartoes de estudo|cartoes de memorizacao)\\b") -> FLASH
        OfflineCoder.has(n, "\\b(diario)\\b") -> DIARIO
        OfflineCoder.has(n, "\\b(juros|investimento|rendimento)\\b") -> JUROS
        OfflineCoder.has(n, "\\b(times|equipes|dividir (em )?(times|grupos))\\b") -> TIMES
        OfflineCoder.has(n, "\\b(idade|aniversario de|dias vividos)\\b") && !OfflineCoder.has(n, "\\b(cartao|parabens)\\b") -> IDADE
        OfflineCoder.has(n, "\\b(letreiro|led|painel de led|banner)\\b") -> LED
        OfflineCoder.has(n, "\\b(desconto|promocao|porcentagem)\\b") -> DESCONTO
        OfflineCoder.has(n, "\\b(ideias?|inspiracao)\\b") -> IDEIAS
        OfflineCoder.has(n, "\\b(cartao de aniversario|parabens|feliz aniversario)\\b") -> PARABENS
        else -> null
    }

    private val G2048 = T("2048",
        "#b{display:grid;grid-template-columns:repeat(4,70px);gap:6px;background:#0a1118;padding:6px;border-radius:10px;touch-action:none}.t{height:70px;border-radius:8px;display:flex;align-items:center;justify-content:center;font-weight:bold;font-size:22px;color:#001}",
        """<div id="sc">Pontos: 0</div><div id="b"></div><p>Deslize o dedo para mover</p><button onclick="init()">Novo jogo</button>""",
        """var g,sc=0,B=document.getElementById('b');
function init(){g=[];for(var i=0;i<16;i++)g.push(0);sc=0;add();add();draw()}
function add(){var e=[];g.forEach(function(v,i){if(!v)e.push(i)});if(e.length)g[e[Math.floor(Math.random()*e.length)]]=Math.random()<.9?2:4}
function line(a){var r=a.filter(function(v){return v}),o=[];for(var i=0;i<r.length;i++){if(r[i]==r[i+1]){o.push(r[i]*2);sc+=r[i]*2;i++}else o.push(r[i])}while(o.length<4)o.push(0);return o}
function move(d){var old=sc,n=g.slice(),ch=false;for(var k=0;k<4;k++){var idx=[];for(var j=0;j<4;j++){idx.push(d=='l'?k*4+j:d=='r'?k*4+3-j:d=='u'?j*4+k:(3-j)*4+k)}var o=line(idx.map(function(i){return g[i]}));idx.forEach(function(i,j){n[i]=o[j]})}
for(var i=0;i<16;i++)if(n[i]!=g[i])ch=true;if(ch){g=n;add();draw()}else sc=old}
function draw(){B.innerHTML='';g.forEach(function(v){var c=document.createElement('div');c.className='t';c.textContent=v||'';c.style.background=v?'hsl('+(200-Math.log(v)/Math.LN2*15)+',70%,60%)':'#12232f';B.appendChild(c)});document.getElementById('sc').textContent='Pontos: '+sc}
var sx=0,sy=0;document.addEventListener('touchstart',function(e){sx=e.touches[0].clientX;sy=e.touches[0].clientY});
document.addEventListener('touchend',function(e){var dx=e.changedTouches[0].clientX-sx,dy=e.changedTouches[0].clientY-sy;if(Math.max(Math.abs(dx),Math.abs(dy))<24)return;if(Math.abs(dx)>Math.abs(dy))move(dx>0?'r':'l');else move(dy>0?'d':'u')});
document.addEventListener('keydown',function(e){var m={37:'l',39:'r',38:'u',40:'d'}[e.keyCode];if(m)move(m)});init();""")

    private val FORCA = T("Jogo da forca",
        "#w{font-size:34px;letter-spacing:6px;margin:12px}#k{display:flex;flex-wrap:wrap;justify-content:center;max-width:420px}#k button{width:44px;padding:8px 0;font-size:16px}",
        """<div id="w"></div><div id="e"></div><div id="m" style="font-size:20px;margin:8px"></div><div id="k"></div><button onclick="start()">Nova palavra</button>""",
        """var W=['android','celular','teclado','programa','internet','marvel','aventura','robo','foguete','planeta','computador','herois','floresta','musica','dragao'],w,got,err;
function start(){w=W[Math.floor(Math.random()*W.length)];got=[];err=0;draw()}
function draw(){var s=w.split('').map(function(c){return got.indexOf(c)>=0?c:'_'}).join(' ');document.getElementById('w').textContent=s;document.getElementById('e').textContent='Erros: '+err+' / 6';
var k=document.getElementById('k');k.innerHTML='';var fim=s.indexOf('_')<0||err>=6;'abcdefghijklmnopqrstuvwxyz'.split('').forEach(function(c){var b=document.createElement('button');b.textContent=c;b.disabled=got.indexOf(c)>=0||fim;b.onclick=function(){got.push(c);if(w.indexOf(c)<0)err++;draw()};k.appendChild(b)});
document.getElementById('m').textContent=s.indexOf('_')<0?'Você ganhou!':err>=6?'Perdeu. A palavra era '+w:''}start();""")

    private val MINAS = T("Campo minado",
        "#b{display:grid;grid-template-columns:repeat(8,40px);gap:3px}.c{width:40px;height:40px;background:#2a4a5c;border-radius:6px;display:flex;align-items:center;justify-content:center;font-size:18px;font-weight:bold}.c.o{background:#12232f}",
        """<div id="m" style="margin:8px"></div><div id="b"></div><button onclick="tg()">Trocar abrir/bandeira</button><button onclick="init()">Novo jogo</button>""",
        """var N=8,M=10,G,R,F,mode=0,dead=0,B=document.getElementById('b');
function nb(i){var r=Math.floor(i/N),c=i%N,o=[];for(var a=-1;a<=1;a++)for(var b=-1;b<=1;b++){if(!a&&!b)continue;var y=r+a,x=c+b;if(y>=0&&y<N&&x>=0&&x<N)o.push(y*N+x)}return o}
function init(){G=[];R=[];F=[];dead=0;for(var i=0;i<N*N;i++){G.push(0);R.push(0);F.push(0)}var m=0;while(m<M){var k=Math.floor(Math.random()*N*N);if(G[k]!=9){G[k]=9;m++}}
for(var i=0;i<N*N;i++){if(G[i]==9)continue;var c=0;nb(i).forEach(function(j){if(G[j]==9)c++});G[i]=c}draw()}
function opn(i){if(R[i]||F[i])return;R[i]=1;if(G[i]==0)nb(i).forEach(function(j){opn(j)})}
function tap(i){if(dead)return;if(mode){if(!R[i])F[i]=!F[i]}else{if(F[i])return;if(G[i]==9){dead=1;for(var k=0;k<N*N;k++)R[k]=1}else opn(i)}draw()}
function draw(){B.innerHTML='';var win=1;for(var i=0;i<N*N;i++){if(!R[i]&&G[i]!=9)win=0;var d=document.createElement('div');d.className='c'+(R[i]?' o':'');d.textContent=R[i]?(G[i]==9?'💣':(G[i]||'')):(F[i]?'🚩':'');(function(i){d.onclick=function(){tap(i)}})(i);B.appendChild(d)}
document.getElementById('m').textContent=dead?'Boom! Você perdeu.':win?'Você ganhou!':(mode?'Modo bandeira':'Modo abrir')}
function tg(){mode=!mode;draw()}init();""")

    private val ESTRELAS = T("Pegue as estrelas", "canvas{background:#0b1620;border-radius:12px;max-width:100%;touch-action:none}",
        """<div id="i">Pontos: 0  Vidas: 3</div><canvas id="c" width="320" height="420"></canvas><button onclick="rs()">Reiniciar</button><p>Arraste o dedo para mover. Pegue ⭐ e fuja de 💣</p>""",
        """var c=document.getElementById('c'),x=c.getContext('2d'),px=130,S=[],sc=0,lv=3,f=0,over=0;
function mv(e){var r=c.getBoundingClientRect(),t=e.touches?e.touches[0]:e;px=(t.clientX-r.left)*320/r.width-30;e.preventDefault()}
c.addEventListener('touchmove',mv,{passive:false});c.addEventListener('touchstart',mv,{passive:false});c.addEventListener('mousemove',mv);
function loop(){if(over)return;f++;if(f%35==0)S.push({x:Math.random()*300+10,y:0,b:Math.random()<.25,v:2+Math.random()*2+sc/40});
x.fillStyle='#0b1620';x.fillRect(0,0,320,420);x.fillStyle='#00e5ff';x.fillRect(px,400,60,12);x.font='22px sans-serif';
S.forEach(function(s){s.y+=s.v;x.fillText(s.b?'💣':'⭐',s.x-11,s.y)});
S=S.filter(function(s){if(s.y>=396&&s.y<=416&&s.x>px-6&&s.x<px+66){if(s.b)lv--;else sc++;return false}if(s.y>430){if(!s.b)lv--;return false}return true});
document.getElementById('i').textContent='Pontos: '+sc+'  Vidas: '+lv;if(lv<=0){over=1;document.getElementById('i').textContent='Fim! Pontos: '+sc;return}requestAnimationFrame(loop)}
function rs(){over=1;setTimeout(function(){S=[];sc=0;lv=3;f=0;over=0;loop()},60)}loop();""")

    private val BINGO = T("Bingo", "", """<div id="n" style="font-size:90px;color:#00e5ff">-</div><button onclick="go()">Sortear número</button><button onclick="rs()">Reiniciar</button><p id="h" style="max-width:420px"></p>""",
        """var P=[],H=[];for(var i=1;i<=75;i++)P.push(i);
function go(){if(!P.length){document.getElementById('n').textContent='Fim';return}var k=Math.floor(Math.random()*P.length),v=P.splice(k,1)[0];H.push(v);document.getElementById('n').textContent=v;document.getElementById('h').textContent='Já saíram: '+H.join(', ');try{speechSynthesis.speak(new SpeechSynthesisUtterance(String(v)))}catch(e){}}
function rs(){P=[];H=[];for(var i=1;i<=75;i++)P.push(i);document.getElementById('n').textContent='-';document.getElementById('h').textContent=''}""")

    private val POMODORO = T("Pomodoro", "", """<div id="m">Foco</div><div id="t" style="font-size:72px;color:#00e5ff">25:00</div><button id="g" onclick="go()">Iniciar</button><button onclick="rs()">Zerar</button><p>25 minutos de foco, 5 de pausa.</p>""",
        """var t=1500,run=0,mode='Foco',iv;
function f(){var m=Math.floor(t/60),s=t%60;document.getElementById('t').textContent=(m<10?'0':'')+m+':'+(s<10?'0':'')+s;document.getElementById('m').textContent=mode}
function tick(){if(t>0){t--}else{mode=mode=='Foco'?'Pausa':'Foco';t=mode=='Foco'?1500:300;try{navigator.vibrate(400)}catch(e){}}f()}
function go(){if(run){clearInterval(iv);run=0}else{iv=setInterval(tick,1000);run=1}document.getElementById('g').textContent=run?'Pausar':'Iniciar'}
function rs(){clearInterval(iv);run=0;t=1500;mode='Foco';f();document.getElementById('g').textContent='Iniciar'}f();""")

    private val GASTOS = T("Controle de gastos", "li{margin:6px 0;list-style:none}li button{padding:2px 10px;font-size:14px}",
        """<input id="d" placeholder="O que você comprou?"><input id="v" placeholder="Valor" inputmode="decimal"><button onclick="add()">Adicionar</button><div id="t" style="font-size:22px;margin:8px;color:#00e5ff"></div><ul id="l" style="padding:0"></ul>""",
        """var L=[];try{L=JSON.parse(localStorage.getItem('nova-gastos')||'[]')}catch(e){}
function save(){try{localStorage.setItem('nova-gastos',JSON.stringify(L))}catch(e){}}
function draw(){var u=document.getElementById('l');u.innerHTML='';var tot=0;L.forEach(function(x,i){tot+=x.v;var li=document.createElement('li');li.textContent=x.d+' - R$ '+x.v.toFixed(2)+' ';var b=document.createElement('button');b.textContent='x';b.onclick=function(){L.splice(i,1);save();draw()};li.appendChild(b);u.appendChild(li)});document.getElementById('t').textContent='Total: R$ '+tot.toFixed(2)}
function add(){var d=document.getElementById('d').value.trim(),v=parseFloat(document.getElementById('v').value.replace(',','.'));if(!d||isNaN(v))return;L.push({d:d,v:v});document.getElementById('d').value='';document.getElementById('v').value='';save();draw()}draw();""")

    private val FLASH = T("Flashcards", "#c{background:#12232f;border-radius:16px;padding:40px 16px;min-height:140px;width:100%;max-width:420px;text-align:center;font-size:24px;display:flex;align-items:center;justify-content:center}",
        """<div id="c" onclick="flip()"></div><div id="n"></div><button onclick="nx()">Próximo</button><button onclick="del()">Apagar cartão</button><input id="a" placeholder="Frente (pergunta)"><input id="b" placeholder="Verso (resposta)"><button onclick="add()">Adicionar cartão</button><p>Toque no cartão para virar.</p>""",
        """var C=[];try{C=JSON.parse(localStorage.getItem('nova-fc')||'[]')}catch(e){}var i=0,sh=0;
function save(){try{localStorage.setItem('nova-fc',JSON.stringify(C))}catch(e){}}
function show(){var c=document.getElementById('c');if(!C.length){c.textContent='Adicione cartões abaixo';document.getElementById('n').textContent='';return}var x=C[i%C.length];c.textContent=sh?x.b:x.a;document.getElementById('n').textContent=(i%C.length+1)+' / '+C.length}
function flip(){sh=!sh;show()}function nx(){i=(i+1)%Math.max(1,C.length);sh=0;show()}
function add(){var a=document.getElementById('a').value.trim(),b=document.getElementById('b').value.trim();if(!a||!b)return;C.push({a:a,b:b});document.getElementById('a').value='';document.getElementById('b').value='';save();show()}
function del(){if(C.length){C.splice(i%C.length,1);save();show()}}show();""")

    private val DIARIO = T("Diário", "textarea{min-height:240px}", """<input id="d" type="date"><textarea id="t" placeholder="Como foi o seu dia?"></textarea><p style="font-size:12px;opacity:.6">Fica salvo neste aparelho, um texto por dia.</p>""",
        """var d=document.getElementById('d'),t=document.getElementById('t');d.value=new Date().toISOString().slice(0,10);
function load(){try{t.value=localStorage.getItem('nova-d-'+d.value)||''}catch(e){}}
d.onchange=load;t.oninput=function(){try{localStorage.setItem('nova-d-'+d.value,t.value)}catch(e){}};load();""")

    private val JUROS = T("Juros compostos", "", """<input id="p" placeholder="Capital inicial (R$)" inputmode="decimal"><input id="i" placeholder="Taxa ao mês (%)" inputmode="decimal"><input id="n" placeholder="Meses" inputmode="numeric"><button onclick="c()">Calcular</button><div id="r" style="font-size:20px;margin:10px;max-width:420px"></div>""",
        """function g(i){return document.getElementById(i).value.replace(',','.')}
function c(){var p=parseFloat(g('p')),i=parseFloat(g('i'))/100,n=parseInt(g('n'),10);if(isNaN(p)||isNaN(i)||isNaN(n)){document.getElementById('r').textContent='Preencha os três campos.';return}var m=p*Math.pow(1+i,n);document.getElementById('r').textContent='Montante: R$ '+m.toFixed(2)+' (juros: R$ '+(m-p).toFixed(2)+')'}""")

    private val TIMES = T("Sorteio de times", ".tm{background:#12232f;border-radius:10px;padding:10px;margin:6px 0}", """<textarea id="a" rows="6" placeholder="Um nome por linha"></textarea><input id="k" type="number" value="2" placeholder="Quantos times?"><button onclick="go()">Sortear</button><div id="o" style="max-width:420px;width:100%"></div>""",
        """function go(){var n=document.getElementById('a').value.split('\n').map(function(s){return s.trim()}).filter(function(s){return s}),k=Math.max(2,parseInt(document.getElementById('k').value,10)||2);for(var i=n.length-1;i>0;i--){var j=Math.floor(Math.random()*(i+1)),t=n[i];n[i]=n[j];n[j]=t}
var o=document.getElementById('o');o.innerHTML='';for(var x=0;x<k;x++){var d=document.createElement('div');d.className='tm';var m=n.filter(function(_,q){return q%k==x});d.textContent='Time '+(x+1)+': '+m.join(', ');o.appendChild(d)}}""")

    private val IDADE = T("Calculadora de idade", "", """<p>Data de nascimento:</p><input id="d" type="date"><button onclick="go()">Calcular</button><div id="r" style="font-size:18px"></div>""",
        """function go(){var v=document.getElementById('d').value;if(!v)return;var b=new Date(v+'T00:00:00'),h=new Date(),a=h.getFullYear()-b.getFullYear();var te=new Date(h.getFullYear(),b.getMonth(),b.getDate());if(h<te)a--;var nx=te;if(te<new Date(h.getFullYear(),h.getMonth(),h.getDate()))nx=new Date(h.getFullYear()+1,b.getMonth(),b.getDate());
var days=Math.floor((h-b)/864e5),nd=Math.ceil((nx-h)/864e5),r=document.getElementById('r');r.innerHTML='';['Idade: '+a+' anos','Dias vividos: '+days,'Faltam '+nd+' dias para o próximo aniversário'].forEach(function(s){var p=document.createElement('p');p.textContent=s;r.appendChild(p)})}""")

    private val LED = T("Letreiro LED", ".led{overflow:hidden;white-space:nowrap;background:#000;width:100%;padding:30px 0;border-radius:12px}.led span{display:inline-block;padding-left:100%;font-size:52px;font-weight:bold;color:#00e5ff;animation:mv 8s linear infinite}@keyframes mv{to{transform:translateX(-100%)}}",
        """<div class="led"><span id="s">NOVA</span></div><input id="t" placeholder="Digite o texto"><div><button onclick="sp(-2)">Mais rápido</button><button onclick="sp(2)">Mais lento</button></div>""",
        """var s=document.getElementById('s'),d=8;document.getElementById('t').oninput=function(){s.textContent=this.value||' '};
function sp(k){d=Math.max(2,Math.min(30,d+k));s.style.animationDuration=d+'s'}""")

    private val DESCONTO = T("Calculadora de desconto", "", """<input id="p" placeholder="Preço (R$)" inputmode="decimal"><input id="d" placeholder="Desconto (%)" inputmode="decimal"><button onclick="c()">Calcular</button><div id="r" style="font-size:20px;margin:10px"></div>""",
        """function g(i){return parseFloat(document.getElementById(i).value.replace(',','.'))}
function c(){var p=g('p'),d=g('d');if(isNaN(p)||isNaN(d)){document.getElementById('r').textContent='Preencha os dois campos.';return}var v=p*d/100;document.getElementById('r').textContent='Você paga R$ '+(p-v).toFixed(2)+' (economiza R$ '+v.toFixed(2)+')'}""")

    private val IDEIAS = T("Gerador de ideias", "", """<div id="o" style="font-size:24px;text-align:center;max-width:420px;margin:20px"></div><button onclick="go()">Outra ideia</button>""",
        """var A=['Um app de','Um jogo de','Um site de','Um bot de','Um canal sobre'],B=['gatos','foguetes','receitas','super-heróis','música','estudos','viagens','plantas','robôs','memes'],C=['para crianças','para ganhar dinheiro','que usa IA','com visual retrô','que funciona sem internet','feito em um fim de semana','para quem gosta de desafios'];
function r(a){return a[Math.floor(Math.random()*a.length)]}function go(){document.getElementById('o').textContent=r(A)+' '+r(B)+' '+r(C)}go();""")

    private val PARABENS = T("Parabéns!", ".b{font-size:44px;text-align:center;color:#00e5ff;animation:p 1s ease-in-out infinite alternate}@keyframes p{to{transform:scale(1.12)}}", """<input id="n" placeholder="Nome de quem faz aniversário"><div class="b" id="b">🎉 Parabéns! 🎂</div><div id="f" style="font-size:36px"></div>""",
        """var n=document.getElementById('n'),b=document.getElementById('b'),f=document.getElementById('f');
n.oninput=function(){b.textContent='🎉 Parabéns, '+(n.value||'')+'! 🎂'};
setInterval(function(){var e=['🎈','🎁','🎊','✨','🥳'];f.textContent=Array.from({length:6},function(){return e[Math.floor(Math.random()*e.length)]}).join(' ')},700);""")

    // ------------------------------------------------------------------
    // Montador genérico: "app de X" e "jogo de X" na hora
    // ------------------------------------------------------------------

    private val SUBJECT = Regex("\\b(?:app|aplicativo|programa|jogo|jogos|game)\\s+(?:de|do|da|dos|das|sobre|para|pra)\\s+([\\p{L}0-9][\\p{L}0-9 ]{1,40})", RegexOption.IGNORE_CASE)

    private val EMOJI = listOf(
        "gato" to "🐱", "cachorro|cao" to "🐶", "dragao" to "🐉", "foguete|espaco|planeta" to "🚀", "carro|corrida" to "🚗",
        "pizza" to "🍕", "fruta|maca" to "🍎", "fantasma" to "👻", "zumbi" to "🧟", "robo" to "🤖", "peixe|pescar|mar" to "🐟",
        "bola|futebol" to "⚽", "heroi|marvel|vingador" to "🦸", "monstro|alien" to "👾", "flor|jardim" to "🌸", "dinheiro|moeda" to "💰",
        "pato" to "🦆", "balao|bexiga" to "🎈", "bolo|doce" to "🍰", "coracao|amor" to "❤️", "musica" to "🎵", "tesouro|pirata" to "💎"
    )

    private fun emojiFor(n: String): String = EMOJI.firstOrNull { OfflineCoder.has(n, "\\b(${it.first})\\b") }?.second ?: "⭐"

    /** Monta um app ou jogo a partir do tema, para qualquer pedido do tipo "app de X" / "jogo de X". */
    fun generic(request: String): String? {
        val n = NovaBrain.norm(request)
        val m = SUBJECT.find(request) ?: return null
        val subject = m.groupValues[1].trim().split(" ").take(4).joinToString(" ").replace("<", "").replace("&", "")
            .replace(Regex("\\s+(com|que|usando|e|bem|simples|bonito|colorido)\\b.*$", RegexOption.IGNORE_CASE), "").trim()
        if (subject.length < 2) return null
        val isGame = OfflineCoder.has(n, "\\b(jogo|jogos|game)\\b")
        val label = subject.replaceFirstChar { it.uppercase() }
        val sj = OfflineCoder.jsEsc(subject)
        val t = if (isGame) {
            val em = emojiFor(NovaBrain.norm(subject))
            T("Jogo: $label", "#f{position:relative;width:100%;max-width:420px;height:360px;background:#12232f;border-radius:14px;overflow:hidden}#a{position:absolute;font-size:46px;user-select:none}",
                """<div id="t">Tempo: 30</div><div id="s">Pontos: 0</div><div id="f"><span id="a"></span></div><button onclick="start()">Começar</button><p>Toque em $em o mais rápido que puder!</p>""",
                "var E=\"$em\",sc=0,t=30,iv,on=0,a=document.getElementById('a');a.textContent=E;" + """
function mv(){a.style.left=Math.random()*80+'%';a.style.top=Math.random()*75+'%'}
a.onclick=function(){if(!on)return;sc++;document.getElementById('s').textContent='Pontos: '+sc;mv()};
function start(){sc=0;t=30;on=1;document.getElementById('s').textContent='Pontos: 0';clearInterval(iv);mv();iv=setInterval(function(){t--;document.getElementById('t').textContent='Tempo: '+t;if(t<=0){clearInterval(iv);on=0;document.getElementById('t').textContent='Fim! Você fez '+sc+' pontos.'}},1000)}mv();""")
        } else {
            T("App: $label", "li{margin:8px 0;list-style:none;background:#12232f;border-radius:10px;padding:10px;display:flex;gap:8px;align-items:center}li span{flex:1}.ok{text-decoration:line-through;opacity:.55}",
                """<input id="a" placeholder="Novo item de $label"><input id="b" placeholder="Anotação (opcional)"><button onclick="add()">Adicionar</button><div id="c" style="margin:6px"></div><ul id="l" style="padding:0;width:100%;max-width:420px"></ul>""",
                "var K='nova-g-'+\"$sj\";" + """
var L=[];try{L=JSON.parse(localStorage.getItem(K)||'[]')}catch(e){}
function save(){try{localStorage.setItem(K,JSON.stringify(L))}catch(e){}}
function draw(){var u=document.getElementById('l');u.innerHTML='';var f=0;L.forEach(function(x,i){if(x.k)f++;var li=document.createElement('li');var s=document.createElement('span');s.textContent=x.a+(x.b?' - '+x.b:'');if(x.k)s.className='ok';li.appendChild(s);
var k=document.createElement('button');k.textContent=x.k?'↩':'✓';k.onclick=function(){x.k=!x.k;save();draw()};var d=document.createElement('button');d.textContent='x';d.onclick=function(){L.splice(i,1);save();draw()};li.appendChild(k);li.appendChild(d);u.appendChild(li)});
document.getElementById('c').textContent=L.length?f+' de '+L.length+' concluídos':'Nada por aqui ainda.'}
function add(){var a=document.getElementById('a').value.trim();if(!a)return;L.push({a:a,b:document.getElementById('b').value.trim(),k:0});document.getElementById('a').value='';document.getElementById('b').value='';save();draw()}draw();""")
        }
        val html = OfflineCoder.page(t, t.title)
        val kind = if (isGame) "um jogo de toques" else "um app de lista com anotações e marcação de concluído"
        return "Montei na hora $kind sobre \"$subject\". Ele roda no celular, sem internet, e salva no aparelho. Se quiser outro modelo, peça um dos prontos: $NAMES.\n```html\n$html\n```"
    }
}
