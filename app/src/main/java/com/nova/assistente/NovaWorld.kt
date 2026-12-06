package com.nova.assistente

/**
 * Conhecimento geral da Nova, 100% offline: países, estados, pessoas, animais, história, definições, sinônimos e datas.
 */
object NovaWorld {

    /** País | apelidos | continente | idioma | moeda | curiosidade */
    private val COUNTRIES = """
Brasil|brasil|América do Sul|português|real|É o maior país da América do Sul e o quinto do mundo em área.
Argentina|argentina|América do Sul|espanhol|peso argentino|É a terra do tango e de Buenos Aires.
Chile|chile|América do Sul|espanhol|peso chileno|É um país comprido e estreito, com o deserto do Atacama.
Uruguai|uruguai|América do Sul|espanhol|peso uruguaio|Foi sede da primeira Copa do Mundo, em 1930.
Paraguai|paraguai|América do Sul|espanhol e guarani|guarani|Tem o guarani como língua oficial junto com o espanhol.
Bolívia|bolivia|América do Sul|espanhol e línguas indígenas|boliviano|La Paz é uma das capitais mais altas do mundo.
Peru|peru|América do Sul|espanhol e quéchua|sol|É o lar de Machu Picchu, antiga cidade inca.
Colômbia|colombia|América do Sul|espanhol|peso colombiano|É famosa pelo café.
Venezuela|venezuela|América do Sul|espanhol|bolívar|Tem o Salto Angel, a maior cachoeira do mundo.
Equador|equador|América do Sul|espanhol|dólar americano|É cortado pela linha do Equador e tem as ilhas Galápagos.
Estados Unidos|estados unidos;eua|América do Norte|inglês|dólar americano|Tem 50 estados.
Canadá|canada|América do Norte|inglês e francês|dólar canadense|É o segundo maior país do mundo em área.
México|mexico|América do Norte|espanhol|peso mexicano|Foi a terra dos astecas e dos maias.
Cuba|cuba|América Central|espanhol|peso cubano|É a maior ilha do Caribe.
Costa Rica|costa rica|América Central|espanhol|colón|Acabou com o exército em 1948.
Portugal|portugal|Europa|português|euro|É o país de Camões e a origem do português do Brasil.
Espanha|espanha|Europa|espanhol|euro|É famosa pelo flamenco e pela paella.
França|franca|Europa|francês|euro|É a terra da Torre Eiffel e do Louvre.
Itália|italia|Europa|italiano|euro|Foi o berço do Império Romano e do Renascimento.
Alemanha|alemanha|Europa|alemão|euro|É conhecida pela engenharia e pela Oktoberfest.
Reino Unido|reino unido;inglaterra|Europa|inglês|libra esterlina|É formado por Inglaterra, Escócia, País de Gales e Irlanda do Norte.
Irlanda|irlanda|Europa|inglês e irlandês|euro|É chamada de Ilha Esmeralda.
Holanda|holanda;paises baixos|Europa|holandês|euro|É famosa por moinhos, tulipas e bicicletas.
Bélgica|belgica|Europa|holandês, francês e alemão|euro|É famosa por chocolates e waffles.
Suíça|suica|Europa|alemão, francês, italiano e romanche|franco suíço|É famosa por relógios e pelos Alpes.
Áustria|austria|Europa|alemão|euro|É a terra de Mozart e de Viena.
Grécia|grecia|Europa|grego|euro|É o berço da democracia e das Olimpíadas.
Rússia|russia|Europa e Ásia|russo|rublo|É o maior país do mundo em área.
Ucrânia|ucrania|Europa|ucraniano|grívnia|Fica no leste da Europa.
Polônia|polonia|Europa|polonês|zloty|Fica na Europa central.
Suécia|suecia|Europa|sueco|coroa sueca|É a sede dos prêmios Nobel, junto com a Noruega, na Paz.
Noruega|noruega|Europa|norueguês|coroa norueguesa|É famosa pelos fiordes.
Dinamarca|dinamarca|Europa|dinamarquês|coroa dinamarquesa|É a terra do Lego.
Finlândia|finlandia|Europa|finlandês e sueco|euro|É famosa pela sauna e pelos mil lagos.
Turquia|turquia|Europa e Ásia|turco|lira turca|Istambul fica entre dois continentes.
Egito|egito|África|árabe|libra egípcia|É a terra das pirâmides e do rio Nilo.
África do Sul|africa do sul|África|onze idiomas oficiais, como inglês, zulu e africâner|rand|É a terra de Nelson Mandela.
Nigéria|nigeria|África|inglês|naira|É o país mais populoso da África.
Marrocos|marrocos|África|árabe e berbere|dirham|Fica no noroeste da África.
Angola|angola|África|português|kwanza|Tem o português como língua oficial.
Moçambique|mocambique|África|português|metical|Tem o português como língua oficial.
Cabo Verde|cabo verde|África|português|escudo cabo-verdiano|Tem o português como língua oficial.
Quênia|quenia|África|suaíli e inglês|xelim queniano|É famoso por safáris e corredores.
Etiópia|etiopia|África|amárico|birr|É um dos países mais antigos da África.
China|china|Ásia|mandarim|yuan|Tem a Grande Muralha.
Japão|japao|Ásia|japonês|iene|É a terra do sol nascente, do sushi e dos animes.
Coreia do Sul|coreia do sul|Ásia|coreano|won sul-coreano|É a terra do K-pop.
Índia|india|Ásia|hindi e inglês, entre outras línguas|rupia indiana|Tem o Taj Mahal.
Indonésia|indonesia|Ásia|indonésio|rupia indonésia|Tem milhares de ilhas.
Tailândia|tailandia|Ásia|tailandês|baht|É famosa pelas praias e pelos templos.
Vietnã|vietna|Ásia|vietnamita|dongue|Fica no sudeste da Ásia.
Filipinas|filipinas|Ásia|filipino e inglês|peso filipino|Tem mais de sete mil ilhas.
Austrália|australia|Oceania|inglês|dólar australiano|É país e continente ao mesmo tempo, famoso por cangurus e coalas.
Nova Zelândia|nova zelandia|Oceania|inglês e maori|dólar neozelandês|É famosa pelas paisagens e pelos kiwis.
Arábia Saudita|arabia saudita|Ásia|árabe|rial saudita|Fica na península Arábica.
""".trim().lines()

    /** Estado | apelidos | sigla | região | capital | curiosidade */
    private val STATES = """
Acre|acre|AC|Norte|Rio Branco|Foi incorporado ao Brasil em 1903.
Alagoas|alagoas|AL|Nordeste|Maceió|É famoso pelas praias de águas claras, como Maragogi.
Amapá|amapa|AP|Norte|Macapá|É cortado pela linha do Equador.
Amazonas|amazonas estado;estado do amazonas|AM|Norte|Manaus|É o maior estado do Brasil em área.
Bahia|bahia|BA|Nordeste|Salvador|É o berço do axé e do acarajé.
Ceará|ceara|CE|Nordeste|Fortaleza|É famoso pelas praias, como Jericoacoara.
Distrito Federal|distrito federal|DF|Centro-Oeste|Brasília|Abriga a capital federal.
Espírito Santo|espirito santo|ES|Sudeste|Vitória|É famoso pela moqueca capixaba.
Goiás|goias|GO|Centro-Oeste|Goiânia|É famoso pelo pequi e pela música sertaneja.
Maranhão|maranhao|MA|Nordeste|São Luís|É a terra dos Lençóis Maranhenses.
Mato Grosso|mato grosso|MT|Centro-Oeste|Cuiabá|É um grande produtor agrícola e porta do Pantanal.
Mato Grosso do Sul|mato grosso do sul|MS|Centro-Oeste|Campo Grande|Abriga boa parte do Pantanal e a cidade de Bonito.
Minas Gerais|minas gerais;minas|MG|Sudeste|Belo Horizonte|É famosa pelo pão de queijo e pelas cidades históricas.
Pará|estado do para;belem do para|PA|Norte|Belém|É famoso pelo Círio de Nazaré e pelo açaí.
Paraíba|paraiba|PB|Nordeste|João Pessoa|Tem a Ponta do Seixas, o ponto mais oriental das Américas.
Paraná|parana|PR|Sul|Curitiba|Abriga as Cataratas do Iguaçu.
Pernambuco|pernambuco|PE|Nordeste|Recife|É a terra do frevo e do Carnaval de Olinda.
Piauí|piaui|PI|Nordeste|Teresina|Tem o Parque Nacional da Serra da Capivara.
Rio de Janeiro|rio de janeiro|RJ|Sudeste|Rio de Janeiro|Tem o Cristo Redentor e o Pão de Açúcar.
Rio Grande do Norte|rio grande do norte|RN|Nordeste|Natal|É famoso pelas dunas e pelas praias.
Rio Grande do Sul|rio grande do sul|RS|Sul|Porto Alegre|É a terra do chimarrão e do churrasco.
Rondônia|rondonia|RO|Norte|Porto Velho|Fica na Amazônia, na fronteira com a Bolívia.
Roraima|roraima|RR|Norte|Boa Vista|É o estado mais ao norte do Brasil.
Santa Catarina|santa catarina|SC|Sul|Florianópolis|É famosa por Florianópolis e pela Oktoberfest de Blumenau.
São Paulo|estado de sao paulo|SP|Sudeste|São Paulo|É o estado mais populoso do Brasil.
Sergipe|sergipe|SE|Nordeste|Aracaju|É o menor estado do Brasil em área.
Tocantins|tocantins|TO|Norte|Palmas|É o estado mais novo do Brasil, criado em 1988.
""".trim().lines()

    /** Nome | apelidos | texto */
    private val PEOPLE = """
Albert Einstein|einstein;albert einstein|Foi um físico alemão que criou a teoria da relatividade e ganhou o Nobel de Física em 1921.
Isaac Newton|newton|Foi um cientista inglês que formulou a lei da gravitação e as leis do movimento.
Charles Darwin|darwin;charles darwin|Foi um naturalista inglês que propôs a teoria da evolução por seleção natural, no livro A Origem das Espécies, de 1859.
Galileu Galilei|galileu;galileu galilei|Foi um astrônomo italiano que usou o telescópio para observar o céu e defendeu que a Terra gira em torno do Sol.
Marie Curie|marie curie;madame curie|Foi uma cientista polonesa pioneira em radioatividade, a primeira mulher a ganhar um Nobel.
Nikola Tesla|tesla;nikola tesla|Foi um inventor conhecido pelos estudos sobre corrente alternada.
Thomas Edison|edison;thomas edison|Foi um inventor americano que aperfeiçoou a lâmpada elétrica e criou o fonógrafo.
Stephen Hawking|hawking;stephen hawking|Foi um físico britânico famoso por seus estudos sobre buracos negros e pelo livro Uma Breve História do Tempo.
Pitágoras|pitagoras|Foi um filósofo e matemático grego, famoso pelo teorema do triângulo retângulo.
Aristóteles|aristoteles|Foi um filósofo grego, discípulo de Platão e mestre de Alexandre, o Grande.
Platão|platao|Foi um filósofo grego, discípulo de Sócrates e autor de A República.
Sócrates|socrates|Foi um filósofo grego que ensinava com perguntas, e é famoso pela frase atribuída a ele: só sei que nada sei.
Clarice Lispector|clarice lispector|Foi uma escritora brasileira, autora de A Hora da Estrela e Perto do Coração Selvagem.
Monteiro Lobato|monteiro lobato|Foi um escritor brasileiro, criador do Sítio do Picapau Amarelo.
Carlos Drummond de Andrade|drummond;carlos drummond de andrade|Foi um poeta mineiro, um dos maiores da literatura brasileira.
Cecília Meireles|cecilia meireles|Foi uma poeta brasileira, autora de Romanceiro da Inconfidência.
Jorge Amado|jorge amado|Foi um escritor baiano, autor de Gabriela, Cravo e Canela e Dona Flor e Seus Dois Maridos.
Paulo Coelho|paulo coelho|É um escritor brasileiro, autor de O Alquimista, um dos autores brasileiros mais traduzidos.
Ayrton Senna|ayrton senna;senna|Foi um piloto brasileiro, tricampeão mundial de Fórmula 1, em 1988, 1990 e 1991. Faleceu em 1994.
Marta|marta vieira da silva;jogadora marta|É uma jogadora de futebol brasileira, eleita seis vezes a melhor do mundo.
Cristiano Ronaldo|cristiano ronaldo|É um jogador português de futebol, cinco vezes vencedor da Bola de Ouro.
Lionel Messi|messi;lionel messi|É um jogador argentino, campeão do mundo em 2022 e vencedor de oito Bolas de Ouro.
Michael Jordan|michael jordan|Foi uma lenda do basquete, campeão seis vezes da NBA pelo Chicago Bulls.
Usain Bolt|usain bolt|É um velocista jamaicano, recordista mundial dos 100 e dos 200 metros.
Mozart|mozart|Foi um compositor austríaco do período clássico, que compunha desde criança.
Beethoven|beethoven|Foi um compositor alemão, autor da Nona Sinfonia, que seguiu compondo mesmo depois de ficar surdo.
Bach|bach;johann sebastian bach|Foi um compositor alemão do período barroco.
Tom Jobim|tom jobim;antonio carlos jobim|Foi um compositor da bossa nova, autor de Garota de Ipanema.
Villa-Lobos|villa lobos|Foi um maestro e compositor brasileiro, o mais conhecido da música erudita do país.
Michelangelo|michelangelo|Foi um artista italiano do Renascimento, que pintou o teto da Capela Sistina e esculpiu o Davi.
Pablo Picasso|picasso;pablo picasso|Foi um pintor espanhol, cocriador do cubismo e autor de Guernica.
Vincent van Gogh|van gogh;vincent van gogh|Foi um pintor holandês, autor de A Noite Estrelada e Girassóis.
Frida Kahlo|frida kahlo;frida|Foi uma pintora mexicana, famosa pelos autorretratos.
Tarsila do Amaral|tarsila do amaral;tarsila|Foi uma pintora modernista brasileira, autora do Abaporu.
Cândido Portinari|portinari;candido portinari|Foi um pintor brasileiro, autor de Retirantes e Guerra e Paz.
William Shakespeare|shakespeare;william shakespeare|Foi um dramaturgo inglês, autor de Romeu e Julieta, Hamlet e Macbeth.
Miguel de Cervantes|cervantes|Foi um escritor espanhol, autor de Dom Quixote.
Mahatma Gandhi|gandhi;mahatma gandhi|Foi um líder da independência da Índia, conhecido pela resistência pacífica.
Nelson Mandela|mandela;nelson mandela|Foi um líder sul-africano que combateu o apartheid, ficou 27 anos preso e depois foi presidente do país.
Martin Luther King|martin luther king|Foi um líder americano dos direitos civis, autor do discurso Eu Tenho um Sonho.
Abraham Lincoln|lincoln;abraham lincoln|Foi presidente dos Estados Unidos durante a Guerra Civil e liderou o fim da escravidão no país.
Napoleão Bonaparte|napoleao;napoleao bonaparte|Foi um imperador francês e grande líder militar.
Cleópatra|cleopatra|Foi a última rainha ativa do Egito antigo.
Júlio César|julio cesar|Foi um líder militar e político romano, assassinado em 44 antes de Cristo.
Alexandre, o Grande|alexandre o grande;alexandre magno|Foi o rei da Macedônia que criou um dos maiores impérios da antiguidade.
Cristóvão Colombo|colombo;cristovao colombo|Foi um navegador genovês que chegou à América em 1492.
Tiradentes|tiradentes|Foi o líder da Inconfidência Mineira, enforcado em 21 de abril de 1792.
Zumbi dos Palmares|zumbi;zumbi dos palmares|Foi o líder do Quilombo dos Palmares e símbolo da resistência negra. Morreu em 20 de novembro de 1695, data do Dia da Consciência Negra.
Getúlio Vargas|getulio vargas;getulio|Foi presidente do Brasil de 1930 a 1945 e de 1951 a 1954.
Juscelino Kubitschek|juscelino;juscelino kubitschek|Foi presidente do Brasil de 1956 a 1961 e construiu Brasília.
Princesa Isabel|princesa isabel|Foi a regente do Império que assinou a Lei Áurea, em 1888.
Oswaldo Cruz|oswaldo cruz|Foi um médico sanitarista brasileiro que combateu a febre amarela e a varíola.
Carlos Chagas|carlos chagas|Foi um médico brasileiro que descobriu a doença de Chagas, em 1909.
Chico Mendes|chico mendes|Foi um seringueiro e ambientalista, defensor da Amazônia, assassinado em 1988.
Cora Coralina|cora coralina|Foi uma poetisa goiana que publicou seu primeiro livro aos 75 anos.
Pablo Neruda|neruda;pablo neruda|Foi um poeta chileno, ganhador do Nobel de Literatura em 1971.
Gabriel García Márquez|garcia marquez;gabriel garcia marquez|Foi um escritor colombiano, autor de Cem Anos de Solidão.
Michael Jackson|michael jackson|Foi um cantor americano conhecido como Rei do Pop, autor do álbum Thriller.
Os Beatles|beatles;os beatles|É a banda britânica de Liverpool formada por John Lennon, Paul McCartney, George Harrison e Ringo Starr.
Elis Regina|elis regina|Foi uma das maiores cantoras brasileiras, de voz marcante. Faleceu em 1982.
Carmen Miranda|carmen miranda|Foi uma cantora e atriz luso-brasileira que fez sucesso em Hollywood.
Cartola|cartola|Foi um sambista carioca e fundador da Mangueira.
Noel Rosa|noel rosa|Foi um sambista carioca, conhecido como Poeta da Vila.
Charlie Chaplin|charlie chaplin;chaplin|Foi um ator e diretor britânico do cinema mudo, criador do personagem Carlitos.
Walt Disney|walt disney|Foi um empresário americano, criador do Mickey Mouse e da Disney.
Steve Jobs|steve jobs|Foi um dos fundadores da Apple.
Bill Gates|bill gates|É um dos fundadores da Microsoft.
Alan Turing|alan turing|Foi um matemático britânico considerado o pai da computação, que ajudou a decifrar o código Enigma na Segunda Guerra.
Ada Lovelace|ada lovelace|Foi uma matemática inglesa considerada a primeira programadora da história.
Tim Berners-Lee|tim berners lee|É o criador da World Wide Web.
Joana d'Arc|joana d arc;joana darc|Foi uma heroína francesa na Guerra dos Cem Anos, morta na fogueira em 1431.
Madre Teresa|madre teresa|Foi uma religiosa que dedicou a vida aos pobres em Calcutá e ganhou o Nobel da Paz em 1979.
Malala Yousafzai|malala|É uma ativista paquistanesa pela educação de meninas e a mais jovem ganhadora do Nobel da Paz.
""".trim().lines()

    /** Nome | apelidos | texto */
    private val ANIMALS = """
Leão|leao|O leão é um grande felino africano, conhecido como o rei da selva, e vive em grupos familiares.
Tigre|tigre|O tigre é o maior felino do mundo e tem listras únicas. Vive na Ásia.
Elefante|elefante|O elefante é o maior animal terrestre, tem uma tromba com milhares de músculos e vive de 60 a 70 anos.
Girafa|girafa|A girafa é o animal mais alto do mundo, com cerca de cinco metros e meio, e tem sete ossos no pescoço.
Zebra|zebra|A zebra tem listras que são únicas em cada animal, como uma impressão digital.
Hipopótamo|hipopotamo|O hipopótamo é um animal enorme que passa o dia na água e sai à noite para comer.
Panda|panda;panda gigante|O panda é um urso da China que come bambu quase o dia inteiro.
Canguru|canguru|O canguru é um marsupial da Austrália e carrega os filhotes numa bolsa.
Coala|coala|O coala é um marsupial australiano que come folhas de eucalipto e dorme muitas horas por dia.
Golfinho|golfinho|O golfinho é um mamífero marinho muito inteligente, que usa sons para se localizar, a ecolocalização.
Baleia-azul|baleia azul;baleia|A baleia-azul é o maior animal que já viveu, e pesa mais de cem toneladas.
Tubarão|tubarao|O tubarão é um peixe de esqueleto de cartilagem, que existe há mais de 400 milhões de anos.
Polvo|polvo|O polvo tem oito braços, três corações e sangue azul.
Tartaruga marinha|tartaruga marinha;tartaruga|A tartaruga marinha vive décadas e volta à praia onde nasceu para botar seus ovos.
Pinguim|pinguim|O pinguim é uma ave que não voa, mas nada muito bem, e vive principalmente no hemisfério sul.
Águia|aguia|A águia é uma ave de rapina com uma visão muito aguçada.
Coruja|coruja|A coruja é uma ave noturna que consegue girar a cabeça cerca de 270 graus.
Beija-flor|beija flor|O beija-flor bate as asas dezenas de vezes por segundo e consegue voar parado e até para trás.
Arara|arara|A arara é uma ave colorida e inteligente, que vive em bandos e pode viver muitas décadas.
Tucano|tucano|O tucano é uma ave de bico grande e colorido, típica das florestas da América.
Onça-pintada|onca pintada;onca|A onça-pintada é o maior felino das Américas e vive em florestas e no Pantanal.
Lobo-guará|lobo guara|O lobo-guará é o maior canídeo da América do Sul e vive no Cerrado.
Tamanduá-bandeira|tamandua bandeira;tamandua|O tamanduá-bandeira tem uma língua enorme e come formigas e cupins.
Capivara|capivara|A capivara é o maior roedor do mundo e adora água.
Boto-cor-de-rosa|boto cor de rosa;boto|O boto-cor-de-rosa é um golfinho de rio da Amazônia.
Jacaré|jacare|O jacaré é um réptil que vive em rios e pântanos.
Sucuri|sucuri|A sucuri é uma das maiores cobras do mundo e mata por constrição.
Formiga|formiga|A formiga é um inseto social, que vive em colônias e consegue carregar muitas vezes o próprio peso.
Abelha|abelha|A abelha faz mel e poliniza flores, o que é essencial para as plantas e para a nossa comida.
Borboleta|borboleta|A borboleta passa por uma metamorfose: ovo, lagarta, casulo e adulta.
Cavalo|cavalo|O cavalo é um animal veloz e dócil, domesticado pelo homem há milhares de anos.
Cachorro|cachorro;cao|O cachorro foi domesticado há milhares de anos e tem um olfato incrível, muito melhor que o nosso.
Gato|gato|O gato é um caçador ágil, dorme muitas horas por dia e consegue cair de pé.
Camelo|camelo|O camelo guarda gordura na corcova, e não água, e atravessa desertos.
Avestruz|avestruz|O avestruz é a maior ave do mundo, não voa, mas corre a cerca de 70 quilômetros por hora.
Crocodilo|crocodilo|O crocodilo é um réptil que existe há milhões de anos e tem uma mordida muito forte.
Morcego|morcego|O morcego é o único mamífero que voa de verdade e usa ecolocalização para se guiar.
""".trim().lines()

    /** Nome | apelidos | texto (história, lugares e conceitos) */
    private val TOPICS = """
Revolução Francesa|revolucao francesa|Foi o movimento iniciado em 1789 que derrubou a monarquia na França e defendeu liberdade, igualdade e fraternidade.
Primeira Guerra Mundial|primeira guerra mundial;primeira guerra|Foi o conflito global de 1914 a 1918.
Segunda Guerra Mundial|segunda guerra mundial;segunda guerra|Foi o maior conflito da história, de 1939 a 1945, e terminou com a rendição da Alemanha e do Japão.
Guerra Fria|guerra fria|Foi a disputa política e militar entre Estados Unidos e União Soviética, do fim dos anos 40 até 1991, sem guerra direta entre os dois.
Queda do Muro de Berlim|muro de berlim|Aconteceu em 9 de novembro de 1989 e simbolizou o fim da divisão da Alemanha.
Revolução Industrial|revolucao industrial|Foi a mudança iniciada na Inglaterra no século 18, com máquinas e fábricas.
Renascimento|renascimento|Foi o movimento cultural dos séculos 14 a 16, na Europa, que valorizou a arte e a ciência, com nomes como Leonardo da Vinci e Michelangelo.
Idade Média|idade media|É o período europeu que vai, mais ou menos, do século 5 ao século 15.
Egito Antigo|egito antigo|Foi a civilização do Nilo, famosa por faraós, pirâmides e hieróglifos.
Império Romano|imperio romano|Foi um dos maiores impérios da antiguidade, com capital em Roma. O Império do Ocidente caiu em 476.
Chegada à Lua|chegada a lua;apollo 11|Em 20 de julho de 1969, a Apollo 11 levou Neil Armstrong e Buzz Aldrin à Lua.
Titanic|titanic|Foi um navio britânico que afundou em 1912, na viagem inaugural, depois de bater num iceberg.
Revolução Russa|revolucao russa|Em 1917, derrubou o czar e levou os bolcheviques ao poder.
Inconfidência Mineira|inconfidencia mineira|Foi uma conspiração de 1789, em Minas Gerais, contra o domínio português, com Tiradentes.
Guerra do Paraguai|guerra do paraguai|Foi o conflito de 1864 a 1870 entre o Paraguai e a Tríplice Aliança: Brasil, Argentina e Uruguai.
Ditadura militar|ditadura militar|Foi o regime no Brasil de 1964 a 1985.
Diretas Já|diretas ja|Foi o movimento de 1983 e 1984 que pedia eleições diretas para presidente.
Constituição de 1988|constituicao de 1988;constituicao cidada|Chamada de Constituição Cidadã, foi promulgada em 5 de outubro de 1988.
Holocausto|holocausto|Foi a perseguição e o assassinato de seis milhões de judeus pelo regime nazista.
Pirâmides de Gizé|piramides;piramides de gize|São tumbas de faraós no Egito, e a Grande Pirâmide, de Quéops, tem cerca de 4.500 anos.
Grande Muralha da China|grande muralha;muralha da china|É um sistema de muralhas com milhares de quilômetros, construído em diferentes épocas.
Machu Picchu|machu picchu|É uma cidade inca nos Andes do Peru, do século 15.
Coliseu|coliseu|É o anfiteatro de Roma onde aconteciam lutas de gladiadores.
Torre Eiffel|torre eiffel|É a torre de ferro de Paris, inaugurada em 1889.
Estátua da Liberdade|estatua da liberdade|Foi um presente da França aos Estados Unidos, inaugurada em 1886, em Nova York.
Taj Mahal|taj mahal|É um mausoléu de mármore branco, na Índia, construído no século 17 por um imperador em memória da esposa.
Olimpíadas|olimpiadas;jogos olimpicos|São o maior evento esportivo do mundo. Existiam na Grécia antiga, e as modernas começaram em 1896. O Rio de Janeiro sediou em 2016.
Copa do Mundo|copa do mundo|É o torneio de seleções de futebol que acontece a cada quatro anos, desde 1930.
Fórmula 1|formula 1|É a principal categoria do automobilismo mundial.
ONU|onu|É a Organização das Nações Unidas, criada em 1945 para promover a paz entre os países.
União Europeia|uniao europeia|É um bloco de países europeus, e muitos deles usam a mesma moeda, o euro.
Democracia|democracia|É o regime em que o poder vem do povo, que escolhe seus representantes pelo voto.
Inflação|inflacao|É o aumento geral dos preços, que faz o dinheiro comprar menos.
PIB|pib|O Produto Interno Bruto é a soma de tudo o que um país produz num período.
Juros|juros|São o preço de usar dinheiro emprestado, ou o rendimento de dinheiro guardado.
Aquecimento global|aquecimento global|É o aumento da temperatura média da Terra, causado principalmente pela emissão de gases do efeito estufa.
Efeito estufa|efeito estufa|É o processo em que certos gases seguram o calor na atmosfera. Em excesso, ele aquece demais o planeta.
Biodiversidade|biodiversidade|É a variedade de seres vivos de um lugar.
Ecossistema|ecossistema|É o conjunto dos seres vivos e do ambiente em que vivem.
Reciclagem|reciclagem|É o reaproveitamento de materiais, como papel, vidro, metal e plástico.
Sustentabilidade|sustentabilidade|É usar os recursos de hoje sem prejudicar as próximas gerações.
Empatia|empatia|É a capacidade de se colocar no lugar do outro e entender o que ele sente.
Resiliência|resiliencia|É a capacidade de se recuperar de dificuldades e seguir em frente.
Gratidão|gratidao|É o sentimento de reconhecer e agradecer o que se recebe.
Procrastinação|procrastinacao|É o hábito de adiar tarefas importantes.
Ansiedade|ansiedade|É a sensação de apreensão e preocupação com o futuro. Quando é intensa e frequente, vale procurar um profissional.
Autoestima|autoestima|É a opinião que a pessoa tem de si mesma e o quanto ela se valoriza.
Ética|etica|É o conjunto de princípios sobre o que é certo e errado nas ações.
Metáfora|metafora|É uma figura de linguagem que compara duas coisas sem usar como, por exemplo: o tempo é um ladrão.
Sinônimo|sinonimo|É uma palavra com sentido parecido com o de outra.
Antônimo|antonimo|É uma palavra com sentido oposto ao de outra.
Verbo|verbo|É a palavra que indica ação, estado ou fenômeno, como correr, ser e chover.
Substantivo|substantivo|É a palavra que dá nome aos seres, lugares e coisas.
Adjetivo|adjetivo|É a palavra que descreve ou qualifica um substantivo, como bonito ou rápido.
Célula|celula|É a menor unidade viva. Todos os seres vivos são formados por células.
Ecologia|ecologia|É o estudo da relação entre os seres vivos e o ambiente.
Ciclo da água|ciclo da agua|É o caminho da água: evapora, forma nuvens, cai como chuva e volta aos rios e mares.
Cadeia alimentar|cadeia alimentar|É a sequência de quem come quem, como a planta, o coelho e a raposa.
Sistema solar|sistema solar|É formado pelo Sol e tudo o que gira em torno dele: planetas, luas, asteroides e cometas.
Via Láctea|via lactea|É a galáxia onde fica o Sistema Solar.
Fotografia|fotografia|É a técnica de registrar imagens pela luz.
Cinema|cinema|É a arte de contar histórias em imagens em movimento. Os irmãos Lumière fizeram a primeira exibição pública, em 1895.
Samba|samba|É um ritmo brasileiro com raízes africanas, símbolo do Carnaval.
Bossa nova|bossa nova|É um estilo musical brasileiro dos anos 1950, que une samba e jazz.
Forró|forro|É um ritmo nordestino, que tem a sanfona, a zabumba e o triângulo.
Sertanejo|sertanejo|É um estilo da música popular brasileira, nascido no campo.
Frevo|frevo|É um ritmo e uma dança de Pernambuco, com sombrinhas coloridas.
Feijoada|feijoada|É um prato brasileiro de feijão-preto com carnes de porco.
Pão de queijo|pao de queijo|É um pãozinho mineiro de polvilho e queijo.
Acarajé|acaraje|É um bolinho baiano de feijão-fradinho frito no azeite de dendê.
Churrasco|churrasco|É a carne assada na brasa, tradição forte no Sul do Brasil.
Tapioca|tapioca|É um prato feito com goma de mandioca, de origem indígena.
Açaí|acai|É uma fruta da Amazônia, roxa e muito energética.
Café|cafe|É uma das bebidas mais consumidas do mundo, e o Brasil é o maior produtor.
Chocolate|chocolate|É feito de cacau, planta nativa da América.
Xadrez|xadrez|É um jogo de tabuleiro de estratégia, com 16 peças para cada jogador.
Futebol|futebol|É o esporte mais popular do mundo, jogado com os pés, em dois times de 11.
Vôlei|volei|É um esporte em que duas equipes de seis jogadores passam a bola por cima de uma rede.
Basquete|basquete|É um esporte em que dois times tentam acertar a bola numa cesta.
Natação|natacao|É um esporte aquático com quatro estilos: crawl, costas, peito e borboleta.
""".trim().lines()

    /** palavra | sinônimos | antônimos */
    private val SYN = """
feliz|alegre, contente e satisfeito|triste e infeliz
triste|abatido, desanimado e melancólico|feliz e alegre
bonito|belo, lindo e formoso|feio
feio|horroroso e desagradável|bonito e belo
grande|enorme, gigante e imenso|pequeno e minúsculo
pequeno|mínimo, miúdo e reduzido|grande e enorme
rápido|veloz, ligeiro e ágil|lento e devagar
lento|vagaroso e demorado|rápido e veloz
inteligente|esperto, sábio e brilhante|burro e ignorante
forte|robusto, potente e resistente|fraco e frágil
fraco|frágil e debilitado|forte
fácil|simples e descomplicado|difícil
difícil|complicado e árduo|fácil
começar|iniciar e principiar|terminar e acabar
terminar|acabar, concluir e finalizar|começar e iniciar
falar|dizer, conversar e comunicar|calar
casa|lar, moradia e residência|rua
amigo|colega, companheiro e parceiro|inimigo
medo|receio, pavor e temor|coragem e bravura
coragem|bravura e valentia|medo e covardia
bravo|zangado, irritado e furioso|calmo e manso
calmo|tranquilo e sereno|agitado e nervoso
rico|abastado e endinheirado|pobre
pobre|necessitado e carente|rico
claro|nítido e evidente|escuro
escuro|sombrio e negro|claro
alto|elevado e comprido|baixo
baixo|pequeno e rasteiro|alto
quente|caloroso e ardente|frio
frio|gelado e glacial|quente
novo|recente e moderno|velho e antigo
velho|antigo e idoso|novo e jovem
bom|ótimo e excelente|mau e ruim
ruim|péssimo e mau|bom e ótimo
amor|carinho, afeto e paixão|ódio
ódio|raiva e rancor|amor
paz|calma e harmonia|guerra
guerra|conflito e batalha|paz
verdade|realidade e fato|mentira
mentira|falsidade e invenção|verdade
cheio|repleto e lotado|vazio
vazio|oco e desocupado|cheio
subir|ascender e elevar|descer
descer|baixar e cair|subir
chegar|vir e alcançar|partir e sair
sair|partir e retirar-se|entrar e chegar
""".trim().lines()

    val QUIZ = listOf(
        "Qual é o maior país do mundo em área?#A Rússia.#russia",
        "Qual é o menor país do mundo?#O Vaticano.#vaticano",
        "Qual é o maior planeta do sistema solar?#Júpiter.#jupiter",
        "Quantos continentes costumamos contar?#Seis ou sete, dependendo do critério.#seis|sete|6|7",
        "Qual é o animal mais alto do mundo?#A girafa.#girafa",
        "Qual é a capital da França?#Paris.#paris",
        "Qual é a capital da Argentina?#Buenos Aires.#buenos aires",
        "Quem pintou A Noite Estrelada?#Vincent van Gogh.#van gogh|gogh",
        "Quem escreveu Romeu e Julieta?#William Shakespeare.#shakespeare",
        "Em que continente fica o Egito?#Na África.#africa",
        "Qual é o idioma oficial do Brasil?#O português.#portugues",
        "Qual é o maior mamífero do mundo?#A baleia-azul.#baleia",
        "Quantas cores tem o arco-íris?#Sete.#sete|7",
        "Quem foi o primeiro homem a pisar na Lua?#Neil Armstrong.#armstrong",
        "Qual é a moeda do Japão?#O iene.#iene",
        "Qual é o ponto mais alto da Terra?#O Monte Everest.#everest",
        "Qual país é conhecido pela Torre Eiffel?#A França.#franca",
        "Qual é a menor unidade viva dos seres vivos?#A célula.#celula",
        "Quantos jogadores tem um time de futebol em campo?#Onze.#onze|11",
        "Qual é o maior oceano?#O Pacífico.#pacifico",
        "Quem foi Tiradentes?#O líder da Inconfidência Mineira.#inconfidencia|mineira",
        "Qual é o estado mais populoso do Brasil?#São Paulo.#sao paulo"
    )

    // ------------------------------------------------------------------

    private class Item(val display: String, val aliases: List<Regex>, val len: Int, val text: String)

    private fun regexes(text: String): Pair<List<Regex>, Int> {
        val list = text.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        return Pair(list.map { Regex("\\b" + Regex.escape(it) + "\\b") }, list.maxOfOrNull { it.length } ?: 0)
    }

    private fun items(lines: List<String>): List<Item> = lines.mapNotNull { line ->
        val p = line.split("|")
        if (p.size < 3) null
        else {
            val (re, mx) = regexes(p[1])
            Item(p[0], re, mx, p[2])
        }
    }

    private val entities: List<Item> by lazy { items(PEOPLE) + items(ANIMALS) + items(TOPICS) }

    private class Country(val display: String, val aliases: List<Regex>, val len: Int, val cont: String, val lang: String, val coin: String, val fun_: String)
    private class State(val display: String, val aliases: List<Regex>, val len: Int, val abbr: String, val region: String, val cap: String, val fun_: String)

    private val countries: List<Country> by lazy {
        COUNTRIES.mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 6) null else { val (re, mx) = regexes(p[1]); Country(p[0], re, mx, p[2], p[3], p[4], p[5]) }
        }
    }
    private val states: List<State> by lazy {
        STATES.mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 6) null else { val (re, mx) = regexes(p[1]); State(p[0], re, mx, p[2], p[3], p[4], p[5]) }
        }
    }

    private val ASK = Regex(
        "\\b(quem (e|foi|era|sao)|o que (e|foi|era|sao|significa|quer dizer)|me fale|fale sobre|fale de|conte sobre|me conte|curiosidade|" +
            "curiosidades|explique|defina|definicao|significado|sobre|me explique)\\b"
    )
    private val LANG = Regex("\\b(lingua|idioma|falam|fala se|falado|linguagem)\\b")
    private val COIN = Regex("\\b(moeda|dinheiro|cambio)\\b")
    private val CONT = Regex("\\b(continente|onde fica|fica em que|em que parte)\\b")
    private val ABBR = Regex("\\b(sigla|abreviacao|abreviatura)\\b")
    private val REGION = Regex("\\b(regiao)\\b")
    private val MONTHS = mapOf(
        "janeiro" to 31, "fevereiro" to 28, "marco" to 31, "abril" to 30, "maio" to 31, "junho" to 30,
        "julho" to 31, "agosto" to 31, "setembro" to 30, "outubro" to 31, "novembro" to 30, "dezembro" to 31
    )

    private fun <T> best(list: List<T>, n: String, aliases: (T) -> List<Regex>): Pair<T, Int>? {
        var found: T? = null
        var len = 0
        for (x in list) {
            for (a in aliases(x)) {
                if (a.containsMatchIn(n)) {
                    val l = a.pattern.length
                    if (l > len) { len = l; found = x }
                }
            }
        }
        return found?.let { Pair(it, len) }
    }

    fun answer(n: String): String? {
        // dias do mês
        Regex("\\bquantos dias (?:tem|possui|tem o mes de|tem em) (?:o |no |em )?(?:mes (?:de )?)?([a-z]+)").find(n)?.let { m ->
            val d = MONTHS[m.groupValues[1]]
            if (d != null) {
                return if (d == 28) "Fevereiro tem 28 dias, e 29 nos anos bissextos." else "${m.groupValues[1].replaceFirstChar { it.uppercase() }} tem $d dias."
            }
        }

        // sinônimos e antônimos
        Regex("\\b(sinonimos?|antonimos?|contrario|oposto) (?:de|da|do|para) ([a-z]+)").find(n)?.let { m ->
            val word = m.groupValues[2]
            for (line in SYN) {
                val p = line.split("|")
                if (p.size == 3 && NovaBrain.norm(p[0]) == word) {
                    return if (m.groupValues[1].startsWith("sin")) "Sinônimos de ${p[0]}: ${p[1]}." else "O contrário de ${p[0]} é ${p[2]}."
                }
            }
            return "Essa palavra ainda não está no meu dicionário."
        }

        // países
        best(countries, n) { it.aliases }?.let { (c, _) ->
            val r = when {
                LANG.containsMatchIn(n) -> "Em ${c.display} se fala ${c.lang}."
                COIN.containsMatchIn(n) -> "A moeda de ${c.display} é ${c.coin}."
                CONT.containsMatchIn(n) -> "${c.display} fica em ${c.cont}."
                ASK.containsMatchIn(n) -> "${c.display} fica em ${c.cont}. Fala-se ${c.lang}, e a moeda é ${c.coin}. ${c.fun_}"
                else -> null
            }
            if (r != null) return r
        }

        // estados do Brasil
        best(states, n) { it.aliases }?.let { (s, _) ->
            val r = when {
                ABBR.containsMatchIn(n) -> "A sigla de ${s.display} é ${s.abbr}."
                REGION.containsMatchIn(n) -> "${s.display} fica na região ${s.region}."
                ASK.containsMatchIn(n) -> "${s.display}, ${s.abbr}, fica na região ${s.region}. A capital é ${s.cap}. ${s.fun_}"
                else -> null
            }
            if (r != null) return r
        }

        // pessoas, animais e assuntos
        val e = best(entities, n) { it.aliases } ?: return null
        val short = n.split(" ").size <= 3
        return if (ASK.containsMatchIn(n) || short) e.first.text else null
    }

    private fun r(pattern: String, vararg answers: String) = Intent(Regex(pattern), answers.toList())

    /** Datas, calendário e curiosidades do mundo. */
    val INTENTS: List<Intent> = listOf(
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia das maes\\b", "O Dia das Mães é no segundo domingo de maio."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia dos pais\\b", "O Dia dos Pais é no segundo domingo de agosto."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia dos namorados\\b", "No Brasil, o Dia dos Namorados é em 12 de junho."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia das criancas\\b", "O Dia das Crianças é em 12 de outubro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia do professor\\b", "O Dia do Professor é em 15 de outubro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia da mulher\\b|\\bdia internacional da mulher\\b", "O Dia Internacional da Mulher é em 8 de março."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia do (trabalho|trabalhador)\\b", "O Dia do Trabalhador é em 1º de maio."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia do amigo\\b", "O Dia do Amigo é em 20 de julho."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia do meio ambiente\\b", "O Dia do Meio Ambiente é em 5 de junho."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia da arvore\\b", "O Dia da Árvore é em 21 de setembro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia do folclore\\b", "O Dia do Folclore é em 22 de agosto."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data do) (o )?dia do estudante\\b", "O Dia do Estudante é em 11 de agosto."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)|data de) (o )?(sao joao|festa junina)\\b", "O São João é comemorado em 24 de junho."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (a )?pascoa\\b", "A Páscoa muda a cada ano. Cai no primeiro domingo depois da primeira lua cheia após 20 de março."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?carnaval\\b", "O Carnaval muda a cada ano. Ele acontece 47 dias antes da Páscoa, na terça-feira de Carnaval."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?natal\\b", "O Natal é em 25 de dezembro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?(dia de )?finados\\b", "Finados é em 2 de novembro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?(dia da )?consciencia negra\\b", "O Dia da Consciência Negra é em 20 de novembro, e é feriado nacional."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?(dia de )?tiradentes\\b", "O feriado de Tiradentes é em 21 de abril."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?(dia da )?independencia\\b", "O Dia da Independência do Brasil é em 7 de setembro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?(dia da )?proclamacao da republica\\b", "A Proclamação da República é comemorada em 15 de novembro."),
        r("\\b(quando (e|eh|cai)|que dia (e|eh|cai)) (o )?(dia de )?nossa senhora aparecida\\b", "O dia de Nossa Senhora Aparecida é em 12 de outubro."),
        r("\\bferiados? (nacionais?|do brasil)\\b|\\bquais (sao )?os feriados\\b",
            "Feriados nacionais fixos: 1º de janeiro, 21 de abril, 1º de maio, 7 de setembro, 12 de outubro, 2 de novembro, 15 de novembro, 20 de novembro e 25 de dezembro. A Sexta-feira Santa muda a cada ano."),
        r("\\b(quando (comeca|e) (o )?(verao|outono|inverno|primavera))\\b|\\b(inicio|comeco) (do|da) (verao|outono|inverno|primavera)\\b",
            "No Brasil, o verão começa por volta de 21 de dezembro, o outono em 20 de março, o inverno em 21 de junho e a primavera em 22 ou 23 de setembro."),
        r("\\bquantos meses (tem )?(um )?ano\\b", "O ano tem 12 meses."),
        r("\\bprimeiro dia da semana\\b", "Pelo calendário, o primeiro dia da semana é o domingo."),
        r("\\bdias da semana\\b", "Os dias da semana são domingo, segunda, terça, quarta, quinta, sexta e sábado."),
        r("\\bmeses do ano\\b", "Os meses são janeiro, fevereiro, março, abril, maio, junho, julho, agosto, setembro, outubro, novembro e dezembro."),

        // recordes e superlativos
        r("\\bmaior deserto\\b", "O maior deserto do mundo é a Antártida, de gelo. O maior deserto quente é o Saara."),
        r("\\bmaior ilha\\b", "A maior ilha do mundo é a Groenlândia."),
        r("\\bmaior lago\\b", "O maior lago do mundo é o Mar Cáspio. O maior de água doce em superfície é o Lago Superior."),
        r("\\bmaior cidade do brasil\\b|\\bcidade mais populosa do brasil\\b", "A cidade mais populosa do Brasil é São Paulo."),
        r("\\bmenor pais\\b", "O menor país do mundo é o Vaticano."),
        r("\\bpais mais populoso\\b", "A Índia passou a China e é considerada o país mais populoso do mundo desde 2023."),
        r("\\brio mais longo\\b", "O rio mais longo costuma ser apontado como o Nilo ou o Amazonas, e há disputa sobre as medidas."),
        r("\\bponto mais fundo|\\bfossa das marianas\\b|\\bmais profundo do oceano\\b", "O ponto mais profundo dos oceanos é a Fossa das Marianas, com cerca de 11 quilômetros."),
        r("\\bponto mais baixo (da terra)?\\b|\\bmar morto\\b", "O Mar Morto está num dos pontos mais baixos da Terra, a mais de 400 metros abaixo do nível do mar."),
        r("\\bidioma mais falado\\b|\\blingua mais falada\\b", "O mandarim tem mais falantes nativos, e o inglês é o mais falado no total, contando quem o aprende como segunda língua."),
        r("\\banimal mais perigoso\\b", "O animal que mais causa mortes de pessoas é o mosquito, por transmitir doenças como a malária e a dengue."),
        r("\\belemento mais abundante\\b", "No universo, o hidrogênio é o elemento mais abundante. Na crosta da Terra, é o oxigênio."),
        r("\\bquantos paises (tem|existem) no mundo\\b", "Existem cerca de 195 países reconhecidos no mundo, contando os 193 membros da ONU e mais dois observadores."),
        r("\\bquantos idiomas (existem|tem) no mundo\\b", "Existem cerca de 7 mil idiomas no mundo."),
        r("\\bquantas pessoas (tem|existem|vivem) no (mundo|planeta)\\b", "A Terra tem mais de 8 bilhões de pessoas."),
        r("\\bidade da terra\\b|\\bquantos anos tem a terra\\b", "A Terra tem cerca de 4,5 bilhões de anos."),
        r("\\bidade do universo\\b", "O universo tem cerca de 13,8 bilhões de anos."),
        r("\\bdistancia (da terra )?(ate )?(a )?lua\\b", "A Lua fica a cerca de 384 mil quilômetros da Terra."),
        r("\\bdistancia (da terra )?(ate )?(o )?sol\\b", "O Sol fica a cerca de 150 milhões de quilômetros da Terra."),

        // curiosidades de dia a dia
        r("\\bpor que (o )?(bocejo|a gente boceja|bocejamos)\\b", "Ninguém tem certeza, mas bocejar pode ajudar a regular a temperatura do cérebro e é contagioso."),
        r("\\bpor que (a gente )?(espirra|espirramos)\\b", "Espirramos para expulsar poeira, germes e irritantes das vias do nariz."),
        r("\\bpor que (a gente )?(sonha|sonhamos)\\b", "Sonhamos principalmente na fase do sono REM. Os cientistas acreditam que isso ajuda o cérebro a organizar memórias e emoções."),
        r("\\bpor que (a gente )?(chora|choramos)\\b", "Choramos para proteger os olhos e também por emoção, o que ajuda o corpo a aliviar o estresse."),
        r("\\bpor que (a )?agua do mar (e )?(azul)\\b", "A água parece azul porque absorve as cores quentes da luz e reflete mais o azul."),
        r("\\bpor que o sol (e )?quente\\b", "O Sol é quente porque, no seu núcleo, a fusão nuclear transforma hidrogênio em hélio e libera enorme energia."),
        r("\\bpor que a lua (muda|tem fases)\\b", "A Lua tem fases porque, conforme ela gira em torno da Terra, vemos partes diferentes do lado iluminado pelo Sol."),
        r("\\bpor que (o )?gelo (flutua|boia)\\b", "O gelo flutua porque é menos denso que a água líquida."),
        r("\\bpor que (os )?passaros voam\\b|\\bcomo (os )?passaros voam\\b", "Os pássaros voam por causa do formato das asas, que cria sustentação, e dos músculos fortes e ossos leves."),
        r("\\bcomo (os )?avioes voam\\b|\\bcomo um aviao voa\\b", "O avião voa porque o formato das asas e a velocidade criam uma força para cima, chamada sustentação, que supera o peso."),
        r("\\bcomo funciona (o )?(microondas|micro ondas)\\b", "O micro-ondas esquenta a comida com ondas que fazem as moléculas de água vibrarem, o que gera calor."),
        r("\\bcomo funciona (a )?(geladeira)\\b", "A geladeira retira o calor de dentro e o joga para fora, usando um gás que circula e esfria o ambiente."),
        r("\\bcomo funciona (o )?(celular|smartphone)\\b", "O celular é um pequeno computador com rádio, que se conecta a antenas para ligações e internet."),
        r("\\bcomo funciona (o )?helicoptero\\b", "O helicóptero voa com as pás que giram e criam sustentação, como uma asa em movimento."),
        r("\\bcomo (se )?faz (papel|vidro)\\b", "O papel vem da celulose das árvores, e o vidro é feito de areia derretida em altas temperaturas."),
        r("\\bde onde vem (o )?(mel|leite|ovo|cafe|chocolate|acucar)\\b",
            "O mel vem das abelhas, o leite das vacas, o ovo das galinhas, o café de uma planta, o chocolate do cacau e o açúcar, em geral, da cana."),
        r("\\bquantos litros de sangue\\b", "Um adulto tem cerca de cinco litros de sangue."),
        r("\\bquantas batidas (do )?coracao\\b|\\bbatimentos do coracao\\b", "O coração de um adulto em repouso bate de 60 a 100 vezes por minuto."),
        r("\\bqual a temperatura (do )?corpo\\b", "A temperatura normal do corpo humano é de cerca de 36 a 37 graus Celsius."),
        r("\\bquantos sentidos\\b", "Costumamos falar em cinco sentidos: visão, audição, olfato, paladar e tato."),
        r("\\bgrupos? sanguineos?|\\btipos? sanguineos?\\b", "Os principais tipos de sangue são A, B, AB e O, e cada um pode ser positivo ou negativo."),
        r("\\bquantos musculos\\b", "O corpo humano tem mais de 600 músculos."),
        r("\\bquanto tempo (leva|demora) (para )?(a )?terra (girar|dar a volta)\\b", "A Terra gira em torno de si em 24 horas e em torno do Sol em cerca de 365 dias.")
    )
}
