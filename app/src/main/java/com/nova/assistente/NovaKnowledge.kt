package com.nova.assistente

/** Um assunto: se a frase (sem acentos, minúscula) bater com o padrão, responde com uma das respostas. */
class Intent(val pattern: Regex, val answers: List<String>)

/** Conhecimento embutido da Nova. Tudo roda no celular, sem internet. */
object NovaKnowledge {

    val JOKES = listOf(
        "Por que o livro de matemática ficou triste? Porque tinha muitos problemas.",
        "O que o zero disse para o oito? Que cinto bonito!",
        "Por que o computador foi ao médico? Porque estava com vírus.",
        "O que a impressora disse para a outra? Esse papel é seu ou é impressão minha?",
        "Por que o jacaré tirou o jacarezinho da escola? Porque ele réptil de ano.",
        "Por que o Wi-Fi foi ao psicólogo? Porque estava com problemas de conexão.",
        "Por que o fantasma não conta mentiras? Porque dá para ver através dele.",
        "Por que a vaca foi para o espaço? Para ver a Via Láctea.",
        "O que o tapete disse para o chão? Fica tranquilo, eu te cubro.",
        "Qual é o cúmulo da rapidez? Apagar a luz e chegar na cama antes de escurecer.",
        "Por que o esqueleto nunca briga? Porque não tem estômago para isso.",
        "O que o pato disse para a pata? Vem quá!",
        "O que o pneu disse para o outro? Hoje eu estou murcho.",
        "Qual é o doce preferido do átomo? Pé de moléque, porque tem muito próton."
    )

    val CURIOSITIES = listOf(
        "O mel nunca estraga. Já acharam mel comestível em tumbas de milhares de anos.",
        "O polvo tem três corações e sangue azul.",
        "Um raio chega a ser mais quente que a superfície do Sol.",
        "A luz do Sol leva cerca de 8 minutos para chegar até a Terra.",
        "Em Vênus, um dia dura mais que um ano inteiro de lá.",
        "A girafa tem sete ossos no pescoço, os mesmos que nós.",
        "Os golfinhos dormem com metade do cérebro de cada vez.",
        "O som viaja mais rápido na água do que no ar.",
        "Os tubarões existem há mais tempo do que as árvores.",
        "A Torre Eiffel fica uns 15 centímetros mais alta no verão, porque o ferro dilata com o calor.",
        "O cérebro humano usa cerca de 20 por cento de toda a energia do corpo.",
        "A Antártida é o maior deserto do mundo, um deserto de gelo.",
        "As impressões digitais do coala são muito parecidas com as dos humanos.",
        "O coração do camarão fica na cabeça.",
        "A língua do camaleão pode ser maior que o corpo dele.",
        "A abelha bate as asas cerca de 200 vezes por segundo.",
        "O primeiro celular, de 1983, pesava mais de um quilo.",
        "A Amazônia é a maior floresta tropical do planeta.",
        "O corpo humano adulto tem 206 ossos.",
        "Existem provavelmente mais estrelas no universo do que grãos de areia em todas as praias da Terra.",
        "A palavra saudade é famosa por ser difícil de traduzir para outras línguas.",
        "A pele é o maior órgão do corpo humano.",
        "O Sol tem quase toda a massa do sistema solar, algo como 99 por cento."
    )

    val MOTIVATION = listOf(
        "Um passo pequeno todo dia leva mais longe do que um pulo grande de vez em quando.",
        "Você não precisa ser perfeito para começar. Precisa começar para melhorar.",
        "Dias difíceis passam, e você já passou por todos os seus piores dias até aqui.",
        "Errar faz parte de aprender. Quem nunca errou nunca tentou nada novo.",
        "Faça hoje o que o você de amanhã vai agradecer.",
        "Respire fundo. Uma coisa de cada vez já é o bastante.",
        "Você é mais capaz do que imagina. Confie no seu processo.",
        "Descansar não é desistir. É recarregar para seguir em frente.",
        "Comece pelo mais fácil. O embalo vem depois que você começa.",
        "Seu esforço de hoje está construindo o seu amanhã."
    )

    val TONGUE = listOf(
        "O rato roeu a roupa do rei de Roma.",
        "Três pratos de trigo para três tigres tristes.",
        "O sabiá não sabia que o sábio sabia que o sabiá sabia assobiar.",
        "A aranha arranha a rã. A rã arranha a aranha. Nem a aranha arranha a rã, nem a rã arranha a aranha.",
        "Pedro Paulo Pereira Pinto, pobre pintor português, pintou a porta da pia da pensão.",
        "Não confunda ornitorrinco com otorrinolaringologista, nem ornitorrinca com otorrinolaringologisto.",
        "O peito do pé de Pedro é preto. Quem disser que o peito do pé de Pedro é preto tem o peito do pé mais preto que o peito do pé de Pedro."
    )

    val STORIES = listOf(
        "Era uma vez uma pequena estrela que tinha medo do escuro. Uma noite, a Lua sussurrou: " +
            "você brilha justamente porque existe a noite. A estrelinha entendeu, e passou a iluminar o céu sem medo. Fim.",
        "Havia uma tartaruga chamada Tita que sonhava ver o mar. Todos diziam que ela era lenta demais. " +
            "Tita andou um pouquinho a cada dia, sem pressa e sem parar. Meses depois, sentiu a areia molhada nas patas. " +
            "Quem não para, chega. Fim.",
        "Um pequeno robô achou uma flor no meio da cidade cinza. Ele regou a flor todo dia, e logo havia flores por toda a rua. " +
            "Às vezes um gesto pequeno muda um lugar inteiro. Fim."
    )

    /** Pergunta | resposta | palavra que indica acerto */
    val RIDDLES = listOf(
        "O que é, o que é? Quanto mais se tira, maior fica.|Um buraco.|buraco",
        "O que é, o que é? Anda com os pés na cabeça.|O piolho.|piolho",
        "O que é, o que é? Cai em pé e corre deitada.|A chuva.|chuva",
        "O que é, o que é? Quanto mais seca, mais molhada fica.|A toalha.|toalha",
        "O que é, o que é? Tem coroa, mas não é rei. Tem espinhos, mas não é peixe.|O abacaxi.|abacaxi",
        "O que é, o que é? Tem dentes e barba, mas não morde nem é gente.|O alho.|alho",
        "O que é, o que é? Tem pescoço, mas não tem cabeça.|A garrafa.|garrafa",
        "O que é, o que é? Está no meio do ovo?|A letra V.|v"
    )

    val TIPS = listOf(
        "Beba água ao longo do dia. Uns dois litros costumam ser uma boa meta para adultos.",
        "Dormir de sete a nove horas por noite ajuda a memória, o humor e a saúde.",
        "Para estudar melhor, faça blocos de 25 minutos de foco e 5 de pausa.",
        "Para economizar, anote seus gastos por um mês. Só de enxergar para onde vai o dinheiro você já melhora.",
        "Levante e alongue a cada hora se trabalha sentado. Seu corpo agradece.",
        "Use senhas longas e diferentes para cada conta, e ative a verificação em duas etapas.",
        "Nunca passe códigos recebidos por mensagem, nem senhas, para ninguém. Golpistas fingem ser conhecidos ou bancos.",
        "Guardar o celular longe da cama ajuda a dormir melhor.",
        "Para lembrar do que lê, escreva um resumo com suas palavras.",
        "Comece o dia arrumando a cama. É uma pequena vitória que dá embalo.",
        "Caminhar 30 minutos por dia já faz bem ao coração e ao humor."
    )

    /** País ou estado | capital */
    val CAPITALS: List<String> = """
Acre|Rio Branco
Alagoas|Maceió
Amapá|Macapá
Amazonas|Manaus
Bahia|Salvador
Ceará|Fortaleza
Distrito Federal|Brasília
Espírito Santo|Vitória
Goiás|Goiânia
Maranhão|São Luís
Mato Grosso|Cuiabá
Mato Grosso do Sul|Campo Grande
Minas Gerais|Belo Horizonte
Pará|Belém
Paraíba|João Pessoa
Paraná|Curitiba
Pernambuco|Recife
Piauí|Teresina
Rio de Janeiro|Rio de Janeiro
Rio Grande do Norte|Natal
Rio Grande do Sul|Porto Alegre
Rondônia|Porto Velho
Roraima|Boa Vista
Santa Catarina|Florianópolis
São Paulo|São Paulo
Sergipe|Aracaju
Tocantins|Palmas
Brasil|Brasília
Argentina|Buenos Aires
Chile|Santiago
Uruguai|Montevidéu
Paraguai|Assunção
Bolívia|Sucre, e a sede do governo fica em La Paz
Peru|Lima
Colômbia|Bogotá
Venezuela|Caracas
Equador|Quito
Estados Unidos|Washington
Canadá|Ottawa
México|Cidade do México
Cuba|Havana
Costa Rica|San José
Panamá|Cidade do Panamá
Portugal|Lisboa
Espanha|Madri
França|Paris
Itália|Roma
Alemanha|Berlim
Reino Unido|Londres
Inglaterra|Londres
Irlanda|Dublin
Holanda|Amsterdã
Bélgica|Bruxelas
Suíça|Berna
Áustria|Viena
Grécia|Atenas
Rússia|Moscou
Ucrânia|Kiev
Polônia|Varsóvia
Suécia|Estocolmo
Noruega|Oslo
Dinamarca|Copenhague
Finlândia|Helsinque
Turquia|Ancara
Egito|Cairo
África do Sul|Pretória, que é uma das três capitais do país
Nigéria|Abuja
Marrocos|Rabat
Angola|Luanda
Moçambique|Maputo
Cabo Verde|Praia
Quênia|Nairóbi
Etiópia|Adis Abeba
China|Pequim
Japão|Tóquio
Coreia do Sul|Seul
Índia|Nova Délhi
Indonésia|Jacarta
Tailândia|Bangcoc
Vietnã|Hanói
Filipinas|Manila
Austrália|Camberra
Nova Zelândia|Wellington
Arábia Saudita|Riade
Irã|Teerã
Iraque|Bagdá
Paquistão|Islamabade
""".trim().lines()

    /** português | inglês | espanhol */
    val WORDS: List<String> = """
olá|hello|hola
obrigado|thank you|gracias
por favor|please|por favor
bom dia|good morning|buenos días
boa tarde|good afternoon|buenas tardes
boa noite|good night|buenas noches
tchau|goodbye|adiós
sim|yes|sí
não|no|no
água|water|agua
comida|food|comida
casa|house|casa
carro|car|coche
cachorro|dog|perro
gato|cat|gato
amor|love|amor
amigo|friend|amigo
família|family|familia
escola|school|escuela
trabalho|work|trabajo
livro|book|libro
telefone|phone|teléfono
computador|computer|computadora
dinheiro|money|dinero
tempo|time|tiempo
dia|day|día
noite|night|noche
feliz|happy|feliz
triste|sad|triste
bonito|beautiful|bonito
grande|big|grande
pequeno|small|pequeño
maçã|apple|manzana
pão|bread|pan
leite|milk|leche
café|coffee|café
desculpa|sorry|perdón
eu te amo|I love you|te quiero
como vai você|how are you|cómo estás
qual é o seu nome|what is your name|cómo te llamas
meu nome é|my name is|me llamo
onde fica o banheiro|where is the bathroom|dónde está el baño
quanto custa|how much is it|cuánto cuesta
eu não entendo|I do not understand|no entiendo
socorro|help|ayuda
cidade|city|ciudad
rua|street|calle
sol|sun|sol
lua|moon|luna
estrela|star|estrella
mar|sea|mar
vermelho|red|rojo
azul|blue|azul
verde|green|verde
amarelo|yellow|amarillo
preto|black|negro
branco|white|blanco
""".trim().lines()
}
