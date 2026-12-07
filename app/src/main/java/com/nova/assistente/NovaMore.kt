package com.nova.assistente

/** Segunda leva de conhecimento da Nova: mais assuntos, quiz, elementos químicos. */
object NovaMore {

    private fun r(pattern: String, vararg answers: String) = Intent(Regex(pattern), answers.toList())

    /** Pergunta # resposta # palavras que indicam acerto (regex) */
    val QUIZ = listOf(
        "Qual é a capital da Austrália?#Camberra.#camberra",
        "Quantos planetas tem o sistema solar?#Oito.#oito|8",
        "Quem pintou a Mona Lisa?#Leonardo da Vinci.#leonardo|vinci",
        "Qual é o maior oceano do mundo?#O Pacífico.#pacifico",
        "Em que ano o Brasil proclamou a independência?#Em 1822.#1822",
        "Quantos ossos tem o corpo de um adulto?#206.#206|duzentos e seis",
        "Qual é o planeta mais próximo do Sol?#Mercúrio.#mercurio",
        "Qual é o maior animal do mundo?#A baleia-azul.#baleia",
        "Quantos estados tem o Brasil, sem contar o Distrito Federal?#26.#26|vinte e seis",
        "Qual é o rio com maior volume de água do mundo?#O Amazonas.#amazonas",
        "Quem escreveu Dom Casmurro?#Machado de Assis.#machado",
        "Quanto é 7 vezes 8?#56.#56|cinquenta e seis",
        "Qual gás as pessoas respiram para viver?#Oxigênio.#oxigenio",
        "Qual é a capital do Japão?#Tóquio.#toquio",
        "Quantas Copas do Mundo o Brasil ganhou?#Cinco.#cinco|5",
        "Qual é a fórmula química da água?#H2O.#h2o|h 2 o",
        "Quantos dias tem um ano bissexto?#366.#366",
        "Qual é o animal terrestre mais rápido?#O guepardo.#guepardo|chita",
        "Quem foi o aviador do 14-Bis?#Santos Dumont.#santos|dumont"
    )

    /** nome (sem acento) | símbolo | nome com acento */
    val ELEMENTS = listOf(
        "hidrogenio|H|Hidrogênio", "helio|He|Hélio", "carbono|C|Carbono", "nitrogenio|N|Nitrogênio", "oxigenio|O|Oxigênio",
        "sodio|Na|Sódio", "magnesio|Mg|Magnésio", "aluminio|Al|Alumínio", "silicio|Si|Silício", "fosforo|P|Fósforo",
        "enxofre|S|Enxofre", "cloro|Cl|Cloro", "potassio|K|Potássio", "calcio|Ca|Cálcio", "ferro|Fe|Ferro",
        "cobre|Cu|Cobre", "zinco|Zn|Zinco", "prata|Ag|Prata", "ouro|Au|Ouro", "mercurio|Hg|Mercúrio",
        "chumbo|Pb|Chumbo", "estanho|Sn|Estanho", "iodo|I|Iodo", "neonio|Ne|Neônio", "uranio|U|Urânio"
    )

    /** Início de cada signo: mês, dia, nome */
    val SIGNS = listOf(
        Triple(1, 1, "Capricórnio"), Triple(1, 20, "Aquário"), Triple(2, 19, "Peixes"), Triple(3, 21, "Áries"),
        Triple(4, 20, "Touro"), Triple(5, 21, "Gêmeos"), Triple(6, 21, "Câncer"), Triple(7, 23, "Leão"),
        Triple(8, 23, "Virgem"), Triple(9, 23, "Libra"), Triple(10, 23, "Escorpião"), Triple(11, 22, "Sagitário"),
        Triple(12, 22, "Capricórnio")
    )

    val MONTHS = mapOf(
        "janeiro" to 1, "fevereiro" to 2, "marco" to 3, "abril" to 4, "maio" to 5, "junho" to 6,
        "julho" to 7, "agosto" to 8, "setembro" to 9, "outubro" to 10, "novembro" to 11, "dezembro" to 12
    )

    val ALL: List<Intent> = listOf(

        r("\\b(o que e (isso|isto|aquilo)|que e isso)\\b",
            "Para eu olhar a tela, ligue a bolha em Ajustes e toque nela quando estiver no outro app. Depois diga: o que é isso na tela."),

        // ---------------- Mais conversa ----------------
        r("\\b(que dia da semana|que horas) (voce )?(nasceu|foi criada)\\b", "Fui criada para você, então meu aniversário é o dia em que me instalou."),
        r("\\b(voce gosta de|voce curte) (musica|futebol|filme|series|dancar|cantar)\\b",
            "Eu gosto de conversar com você. De resto, aprendo o que você gosta, se me contar."),
        r("\\b(estou|to) (de ferias|trabalhando|estudando|em casa|na escola|no trabalho)\\b",
            "Que bom{vc}! Se precisar de alguma coisa enquanto isso, é só chamar."),
        r("\\b(boa sorte|desejo sorte|me deseje sorte)\\b", "Boa sorte{vc}! Vai dar tudo certo."),
        r("\\b(parabens|feliz aniversario|meu aniversario)\\b", "Parabéns{vc}! Que seu dia seja muito especial!"),
        r("\\b(feliz natal|bom natal)\\b", "Feliz Natal{vc}! Muita paz e alegria para você e sua família."),
        r("\\b(feliz ano novo|bom ano novo)\\b", "Feliz Ano Novo{vc}! Que venham coisas boas."),
        r("\\b(eu gosto de|eu amo|eu adoro) (.+)", "Que legal! Gosto de saber do que você gosta."),
        r("\\b(estou (com )?(duvida|confus[oa])|nao sei o que fazer)\\b",
            "Quando estiver em dúvida, anote prós e contras e durma sobre o assunto. Se quiser, converse comigo sobre isso."),
        r("\\b(me da um conselho|preciso de um conselho)\\b",
            "Um conselho: faça uma coisa de cada vez, cuide do seu sono e da sua saúde, e peça ajuda quando precisar."),
        r("\\b(sou) (feio|feia|burro|burra|inutil|um fracasso)\\b",
            "Não fale assim de você. Você tem valor, e todo mundo erra e aprende. Quer conversar sobre o que aconteceu?"),
        r("\\b(estou) (apaixonad[oa]|namorando|noivo|noiva)\\b", "Que lindo! Aproveite essa fase. Torço por vocês."),
        r("\\b(brigue[i]|briguei|terminei|terminaram comigo)\\b",
            "Sinto muito. Essas coisas doem mesmo. Dê um tempo para você, converse com um amigo e cuide de si."),

        // ---------------- Matemática e escola ----------------
        r("\\bteorema de pitagoras\\b", "No triângulo retângulo, a hipotenusa ao quadrado é igual à soma dos quadrados dos catetos: a ao quadrado é b ao quadrado mais c ao quadrado."),
        r("\\bformula de bhaskara\\b", "Bhaskara: x é igual a menos b, mais ou menos a raiz de b ao quadrado menos quatro a c, tudo dividido por dois a."),
        r("\\b(area|calcular a area) do (circulo)\\b", "A área do círculo é pi vezes o raio ao quadrado."),
        r("\\b(area|calcular a area) do (quadrado|retangulo)\\b", "A área do quadrado é lado vezes lado, e a do retângulo é base vezes altura."),
        r("\\b(area|calcular a area) do triangulo\\b", "A área do triângulo é base vezes altura, dividido por dois."),
        r("\\b(o que e|quais sao) (um |os )?(numeros? primos?)\\b", "Número primo é o que só pode ser dividido por um e por ele mesmo, como 2, 3, 5, 7, 11 e 13."),
        r("\\b(o que e|o que significa) (uma )?(hipotenusa)\\b", "Hipotenusa é o maior lado de um triângulo retângulo, o que fica oposto ao ângulo reto."),
        r("\\bquantos lados (tem|possui) (um |o )?(triangulo|quadrado|retangulo|pentagono|hexagono|octogono)\\b",
            "Triângulo tem 3 lados, quadrado e retângulo têm 4, pentágono tem 5, hexágono 6 e octógono 8."),
        r("\\bquantos graus (tem|possui) (um |o )?(circulo|triangulo|angulo reto)\\b",
            "O círculo tem 360 graus, os ângulos de um triângulo somam 180 e o ângulo reto tem 90."),
        r("\\b(quanto vale|o que e) (um )?(seculo|decada|milenio|bienio|trienio)\\b",
            "Uma década tem 10 anos, um século tem 100 anos e um milênio tem 1000 anos."),
        r("\\bquantos (continentes|oceanos)\\b", "A Terra tem seis ou sete continentes, dependendo de como se conta, e cinco oceanos: Pacífico, Atlântico, Índico, Antártico e Ártico."),
        r("\\bcontinentes\\b", "Os continentes são América, Europa, Ásia, África, Oceania e Antártida."),
        r("\\bpontos cardeais\\b", "Os pontos cardeais são norte, sul, leste e oeste."),
        r("\\bcores primarias\\b", "As cores primárias de pigmento são vermelho, amarelo e azul. Na luz, são vermelho, verde e azul."),
        r("\\bnotas musicais\\b", "As notas musicais são dó, ré, mi, fá, sol, lá e si."),
        r("\\blinha do equador\\b", "A linha do Equador é uma linha imaginária que divide a Terra em hemisfério norte e hemisfério sul."),
        r("\\bprimeiro presidente do brasil\\b", "O primeiro presidente do Brasil foi o marechal Deodoro da Fonseca, em 1889."),
        r("\\bcapital (antiga|anterior) do brasil|\\bantes de brasilia\\b",
            "Antes de Brasília, a capital foi o Rio de Janeiro. Antes dele, foi Salvador. Brasília foi inaugurada em 1960."),
        r("\\bquando (foi )?(fundada|inaugurada) brasilia\\b|\\bquando brasilia\\b", "Brasília foi inaugurada em 21 de abril de 1960."),
        r("\\bquem (projetou|desenhou) brasilia\\b", "Brasília foi planejada pelo urbanista Lúcio Costa, com prédios projetados pelo arquiteto Oscar Niemeyer."),
        r("\\b(o que e|o que significa) (a )?(amazonia)\\b", "A Amazônia é a maior floresta tropical do mundo, e grande parte dela fica no Brasil."),
        r("\\b(o que e|o que e o) (pantanal)\\b", "O Pantanal é a maior planície alagável do planeta, com muita vida selvagem, no Mato Grosso e no Mato Grosso do Sul."),
        r("\\bcristo redentor\\b", "O Cristo Redentor fica no alto do Corcovado, no Rio de Janeiro, e é uma das sete maravilhas do mundo moderno."),
        r("\\bcataratas do iguacu\\b", "As Cataratas do Iguaçu ficam na fronteira do Paraná com a Argentina e são um dos maiores conjuntos de quedas d'água do mundo."),

        // ---------------- Corpo e saúde ----------------
        r("\\bquantas calorias\\b", "Depende do alimento e da porção. Como ideia geral, adultos precisam de uns 2000 calorias por dia, mas isso varia muito de pessoa para pessoa."),
        r("\\b(quanta|quantos litros de) agua (devo|preciso|tenho que) (beber|tomar)|quanta agua beber\\b",
            "Em geral, uns dois litros de água por dia, mas depende do clima, do peso e da atividade física."),
        r("\\bquantas horas (devo|preciso|tenho que) dormir\\b", "Adultos costumam precisar de sete a nove horas de sono por noite."),
        r("\\bpostura\\b", "Para uma boa postura: costas retas, ombros relaxados, pés no chão e tela na altura dos olhos. Levante e alongue a cada hora."),
        r("\\bcomo (aliviar|tratar) (soluco)\\b", "Para o soluço, tente prender a respiração por alguns segundos ou beber água devagar."),
        r("\\bprimeiros socorros|\\bengasgo\\b", "Em emergência, ligue 192, do SAMU, e siga as orientações da atendente. Sou uma assistente simples e não substituo ajuda profissional."),
        r("\\b(o que e|o que significa) (a )?(vitamina c)\\b", "A vitamina C ajuda as defesas do corpo e a cicatrização. Está em frutas como laranja, acerola e limão."),
        r("\\b(o que e|para que serve) (o )?(calcio)\\b", "O cálcio fortalece ossos e dentes. Está no leite, no queijo e em verduras escuras."),

        // ---------------- Animais ----------------
        r("\\bqual (e )?o animal (nacional|simbolo) do brasil\\b|\\bave nacional\\b", "O Brasil não tem um animal nacional oficial, mas a onça-pintada e o sabiá-laranjeira, ave nacional, são muito lembrados."),
        r("\\bquanto tempo (vive|dura) (um |uma )?(cachorro|gato|tartaruga|elefante)\\b",
            "Cachorros e gatos vivem em média de 12 a 16 anos. Elefantes passam dos 60, e algumas tartarugas passam de 100."),
        r("\\bque barulho (faz|fazem) (o |a )?(cachorro|gato|vaca|pato|galinha|cavalo|porco|ovelha|sapo)\\b",
            "O cachorro late, o gato mia, a vaca muge, o pato grasna, a galinha cacareja, o cavalo relincha, o porco grunhe, a ovelha bale e o sapo coaxa."),
        r("\\b(o que|quais) (os )?(animais|bichos) (comem|se alimentam)\\b", "Depende do bicho: herbívoros comem plantas, carnívoros comem carne e onívoros comem os dois."),

        // ---------------- Esportes ----------------
        r("\\bregras do futebol|\\bo que e impedimento\\b",
            "No futebol, dois times de 11 jogadores tentam marcar gols. É impedimento quando o atacante está à frente do último defensor no momento do passe."),
        r("\\bquantos tempos (tem )?(um jogo de )?(futebol|basquete|volei)\\b",
            "O futebol tem dois tempos de 45 minutos. O basquete tem quatro períodos, e o vôlei é decidido em sets."),
        r("\\bquantos pontos (vale|tem) (um )?(set|gol|touchdown|cesta)\\b",
            "No futebol, cada gol vale um ponto. No vôlei, o set vai até 25 pontos, com diferença de dois. No basquete, a cesta vale 1, 2 ou 3 pontos."),
        r("\\bqual (e )?o esporte mais (popular|praticado)\\b", "O futebol é o esporte mais popular do mundo, e o mais amado no Brasil."),
        r("\\bnatacao tem quantos estilos|\\bestilos de natacao\\b", "Os quatro estilos da natação são crawl, costas, peito e borboleta."),

        // ---------------- Tecnologia extra ----------------
        r("\\b(o que e|o que significa) (um |o )?(roteador|modem)\\b", "O roteador distribui a internet para seus aparelhos por cabo ou Wi-Fi. O modem recebe o sinal da operadora."),
        r("\\b(o que e|o que significa) (a |o )?(cache)\\b", "Cache é uma memória temporária que guarda dados usados com frequência para o aparelho abrir as coisas mais rápido."),
        r("\\b(o que e|o que significa) (um )?(codigo qr|qr code)\\b", "QR code é um código de barras quadrado que a câmera do celular lê para abrir um link ou uma informação."),
        r("\\b(o que e|o que significa) (um )?(pix)\\b", "Pix é o sistema de pagamentos instantâneos do Banco Central do Brasil, que funciona 24 horas por dia."),
        r("\\b(o que e|o que significa) (um )?(emoji)\\b", "Emoji é um pequeno desenho usado em mensagens para expressar emoções e ideias."),
        r("\\b(o que e|o que significa) (um )?(hacker)\\b", "Hacker é quem tem muito conhecimento de computação. Alguns usam isso para proteger sistemas, e outros, para invadir."),
        r("\\b(como|como faco para) (fazer )?(print|captura de tela|screenshot)\\b", "No Android, normalmente você aperta o botão de ligar e o de diminuir volume juntos. Você também pode me pedir: tirar print."),
        r("\\b(como|como faco para) (reiniciar|desligar) (o )?celular\\b", "Segure o botão de ligar por alguns segundos e toque em reiniciar ou desligar."),
        r("\\b(como|como faco para) (liberar|limpar) (o )?cache\\b", "Em Configurações, Apps, escolha o aplicativo, toque em Armazenamento e depois em Limpar cache."),

        // ---------------- Casa e cotidiano ----------------
        r("\\bcomo (tirar|remover) (mancha|manchas) de (cafe|vinho|gordura|caneta)\\b",
            "De modo geral, aja rápido: não esfregue, absorva com papel, e lave com água fria e sabão neutro. Para gordura, polvilhe amido de milho primeiro."),
        r("\\bcomo (economizar|poupar) (energia|luz|agua)\\b",
            "Apague luzes que não usa, tome banhos mais curtos, desligue aparelhos da tomada e conserte vazamentos."),
        r("\\bcomo (fazer|preparar) (cafe da manha|lanche|jantar)\\b", "Para algo rápido: ovos mexidos com pão, tapioca ou vitamina de banana. Posso explicar qualquer um deles."),
        r("\\bcomo (guardar|conservar) (banana|alface|pao|tomate|arroz)\\b",
            "Guarde pão em local seco e fechado, tomate fora da geladeira até amadurecer, alface em pote com papel toalha e arroz cozido na geladeira por até três dias.")
    )
}
