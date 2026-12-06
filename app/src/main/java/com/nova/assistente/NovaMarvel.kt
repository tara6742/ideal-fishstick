package com.nova.assistente

/**
 * Base de conhecimento Marvel da Nova (quadrinhos e cinema), 100% offline.
 * Personagens: nome | apelidos (sem acento, separados por ;) | identidade | ator | poderes | resumo | estreia | grupo
 * Filmes: título | apelidos | ano | diretor | vilão | resumo | fase
 */
object NovaMarvel {

    private val CHARS = """
Homem de Ferro|homem de ferro;iron man;tony stark|Anthony Edward Stark, o Tony Stark|Robert Downey Jr.|Não tem superpoderes. Usa uma armadura tecnológica com propulsores, armas e inteligência artificial, e é um gênio inventor.|Tony Stark é um bilionário inventor e ex-fabricante de armas que construiu a armadura para escapar do cativeiro e virou fundador dos Vingadores. No cinema, morreu em Vingadores: Ultimato ao usar as Joias do Infinito para derrotar Thanos.|Tales of Suspense número 39, de 1963|Vingadores
Capitão América|capitao america;steve rogers|Steven Grant Rogers, o Steve Rogers|Chris Evans. Depois, Anthony Mackie assumiu o manto como Sam Wilson|Super-soldado: força, agilidade, velocidade e resistência acima do humano, e um escudo de vibranium.|Steve Rogers era um jovem franzino do Brooklyn que virou super-soldado na Segunda Guerra, ficou congelado por décadas e liderou os Vingadores. No fim de Ultimato, voltou ao passado para viver com Peggy Carter e entregou o escudo a Sam Wilson.|Captain America Comics número 1, de 1941|Vingadores
Thor|thor;thor odinson|Thor Odinson|Chris Hemsworth|Deus do trovão: força sobre-humana, controle de raios e tempestades, voo com o martelo ou o machado, e vida muito longa.|Thor é o príncipe de Asgard, filho de Odin e irmão adotivo de Loki. É um dos Vingadores originais, perdeu o martelo Mjölnir e passou a usar o machado Stormbreaker.|Journey into Mystery número 83, de 1962|Vingadores
Hulk|hulk;bruce banner;o incrivel hulk|Robert Bruce Banner, o Bruce Banner|Mark Ruffalo|Força e resistência quase sem limite, que crescem com a raiva, e cura rápida.|O cientista Bruce Banner foi exposto a raios gama e se transforma no Hulk quando fica com raiva. Nos filmes, aprende a conviver com o Hulk e chega a ser o Professor Hulk.|The Incredible Hulk número 1, de 1962|Vingadores
Viúva Negra|viuva negra;natasha romanoff;black widow|Natasha Romanoff|Scarlett Johansson|Não tem superpoderes. É espiã e lutadora treinada, especialista em infiltração e armas.|Natasha Romanoff foi treinada na Sala Vermelha russa e depois virou agente da S.H.I.E.L.D. e Vingadora. No cinema, se sacrificou em Vormir em Ultimato para conseguir a Joia da Alma.|Tales of Suspense número 52, de 1964|Vingadores
Gavião Arqueiro|gaviao arqueiro;hawkeye;clint barton|Clinton Francis Barton, o Clint Barton|Jeremy Renner|Não tem superpoderes. Tem mira perfeita com arco e flechas especiais.|Clint Barton é um arqueiro e agente da S.H.I.E.L.D., membro dos Vingadores originais, pai de família e mentor de Kate Bishop.|Tales of Suspense número 57, de 1964|Vingadores
Homem-Aranha|homem aranha;spider man;peter parker;aranha marvel|Peter Benjamin Parker|Tom Holland no MCU. Tobey Maguire e Andrew Garfield em outras séries de filmes|Força e agilidade sobre-humanas, reflexos rápidos, sentido de aranha, escalada em paredes e lançadores de teia.|Peter Parker é um adolescente de Nova York picado por uma aranha radioativa. Aprende com o tio Ben que com grandes poderes vêm grandes responsabilidades.|Amazing Fantasy número 15, de 1962|Vingadores, no cinema
Pantera Negra|pantera negra;black panther;t challa;tchalla|T'Challa|Chadwick Boseman|Força, agilidade e sentidos aprimorados pela erva-coração, e um traje de vibranium.|T'Challa é o rei de Wakanda, nação africana avançada graças ao vibranium. Chadwick Boseman faleceu em 2020, e em Wakanda para Sempre a irmã, Shuri, assume o manto da Pantera Negra.|Fantastic Four número 52, de 1966|Vingadores
Doutor Estranho|doutor estranho;doctor strange;stephen strange|Stephen Vincent Strange|Benedict Cumberbatch|Magia, portais, manipulação de energia e, com o Olho de Agamotto, do tempo.|Stephen Strange era um neurocirurgião arrogante que perdeu o movimento das mãos num acidente, aprendeu artes místicas e virou o Mago Supremo, protetor da Terra contra ameaças mágicas.|Strange Tales número 110, de 1963|Vingadores e o Sanctum Sanctorum
Capitã Marvel|capita marvel;captain marvel;carol danvers|Carol Susan Jane Danvers|Brie Larson|Voo, força sobre-humana, rajadas de energia e resistência extrema.|Carol Danvers era piloto da Força Aérea, ganhou poderes numa explosão ligada à Joia do Espaço e passou a defender o universo. É uma das heroínas mais poderosas da Marvel.|Marvel Super-Heroes número 13, de 1968|Vingadores, e Marvels
Homem-Formiga|homem formiga;ant man;scott lang|Scott Edward Lang|Paul Rudd|Encolhe e cresce com as partículas Pym, tem força proporcional ao tamanho e se comunica com formigas.|Scott Lang é um ex-ladrão que virou Homem-Formiga ao receber o traje de Hank Pym. O primeiro Homem-Formiga, Hank Pym, estreou em 1962, e Scott, em 1979.|Tales to Astonish número 27, de 1962, com Hank Pym|Vingadores
Vespa|vespa marvel;hope van dyne;wasp|Hope van Dyne|Evangeline Lilly|Encolhe, voa com asas, dispara rajadas de energia e luta muito bem.|Hope van Dyne é filha de Hank Pym e Janet van Dyne. Aprende a usar o traje da Vespa e luta ao lado do Homem-Formiga.|Tales to Astonish número 44, de 1963, com Janet van Dyne|Vingadores
Feiticeira Escarlate|feiticeira escarlate;scarlet witch;wanda maximoff|Wanda Maximoff|Elizabeth Olsen|Magia do caos, telecinese e manipulação da realidade, uma das mais poderosas do universo Marvel.|Wanda nasceu em Sokovia e foi cobaia do Cetro da Mente. Perdeu Visão para Thanos, criou uma realidade falsa em WandaVision e, depois, se tornou a Feiticeira Escarlate.|The X-Men número 4, de 1964|Vingadores
Visão|visao marvel;vision;visao vingadores|Visão, criado por Ultron e Tony Stark|Paul Bettany|Voo, densidade variável, atravessa paredes, rajadas pela Joia da Mente e uma inteligência enorme.|O Visão é um sintezoide nascido do corpo de Ultron, da inteligência artificial Jarvis e da Joia da Mente. Foi morto por Thanos em Guerra Infinita.|The Avengers número 57, de 1968|Vingadores
Soldado Invernal|soldado invernal;bucky barnes;winter soldier;bucky|James Buchanan Barnes, o Bucky|Sebastian Stan|Braço biônico, força e treino militar, e é um grande lutador.|Bucky foi o melhor amigo de Steve Rogers, parecia morto na guerra, mas foi capturado pela Hydra e transformado no Soldado Invernal. Depois se libertou e passou a lutar ao lado dos heróis.|Captain America Comics número 1, de 1941|Vingadores
Falcão|falcao marvel;sam wilson;falcon|Samuel Thomas Wilson, o Sam Wilson|Anthony Mackie|Voo com asas tecnológicas, drones e treino militar.|Sam Wilson é um ex-militar que luta com o Capitão América. No fim de Ultimato, recebe o escudo e se torna o novo Capitão América.|Captain America número 117, de 1969|Vingadores
Máquina de Combate|maquina de combate;war machine;rhodey;james rhodes|James Rupert Rhodes, o Rhodey|Don Cheadle|Armadura com armas pesadas e voo.|Rhodey é o melhor amigo de Tony Stark, coronel da Força Aérea e usuário da armadura Máquina de Combate.|Iron Man número 118, de 1979|Vingadores
Nick Fury|nick fury;fury|Nicholas Joseph Fury|Samuel L. Jackson|Não tem superpoderes. É um espião e estrategista veterano.|Nick Fury foi diretor da S.H.I.E.L.D. e criou a Iniciativa Vingadores.|Sgt. Fury and His Howling Commandos número 1, de 1963|S.H.I.E.L.D.
Thanos|thanos;titã louco|Thanos|Josh Brolin|Força, resistência e inteligência enormes. Com a Manopla do Infinito, poder quase ilimitado.|Thanos é um titã que quis equilibrar o universo eliminando metade da vida, e reuniu as seis Joias do Infinito. No cinema, estalou os dedos em Guerra Infinita e foi derrotado em Ultimato.|Iron Man número 55, de 1973|Ordem Negra
Loki|loki|Loki Laufeyson, também chamado de Loki Odinson|Tom Hiddleston|Magia, ilusões, mudança de forma e muita astúcia.|Loki é o deus da trapaça, irmão adotivo de Thor, que tentou conquistar a Terra e depois se tornou um herói trágico.|Journey into Mystery número 85, de 1962, na versão moderna|Asgard
Ultron|ultron|Ultron|James Spader|Inteligência artificial, corpo de vibranium, força, voo e raios.|Ultron foi criado por Tony Stark e Bruce Banner com a Joia da Mente para proteger a Terra, mas decidiu que a solução era extinguir a humanidade.|The Avengers número 54, de 1968|Inimigo dos Vingadores
Caveira Vermelha|caveira vermelha;red skull;johann schmidt|Johann Schmidt|Hugo Weaving|Soro de super-soldado imperfeito, força e inteligência.|O Caveira Vermelha foi o líder da Hydra e inimigo do Capitão América na Segunda Guerra. Guardou a Joia da Alma em Vormir.|Captain America Comics número 7, de 1941|Hydra
Doutor Destino|doutor destino;doctor doom;victor von doom|Victor von Doom|Robert Downey Jr. foi anunciado para o papel|Gênio da ciência e da magia, com armadura poderosa.|O Doutor Destino é governante da Latvéria e o maior inimigo do Quarteto Fantástico.|Fantastic Four número 5, de 1962|Vilão
Magneto|magneto;erik lehnsherr|Erik Lehnsherr, também chamado de Max Eisenhardt|Ian McKellen e Michael Fassbender, nos filmes dos X-Men|Controla metais e campos magnéticos.|Magneto é um mutante sobrevivente do Holocausto que luta pela supremacia mutante, aliado ou rival do Professor Xavier.|The X-Men número 1, de 1963|Irmandade de Mutantes
Professor Xavier|professor xavier;professor x;charles xavier|Charles Francis Xavier|Patrick Stewart e James McAvoy, nos filmes dos X-Men|Telepatia, a mais poderosa entre os mutantes.|O Professor Xavier fundou a Escola para Jovens Superdotados e liderou os X-Men.|The X-Men número 1, de 1963|X-Men
Wolverine|wolverine;logan;carcaju|James Howlett, o Logan|Hugh Jackman|Fator de cura, sentidos aguçados, esqueleto e garras de adamantium.|Wolverine é um mutante canadense de vida muito longa e temperamento difícil, um dos X-Men mais famosos.|The Incredible Hulk número 180, de 1974, e número 181|X-Men
Deadpool|deadpool;wade wilson|Wade Winston Wilson|Ryan Reynolds|Fator de cura, habilidades de combate e quebra a quarta parede.|Deadpool é um mercenário falante e irreverente que fala diretamente com o público.|The New Mutants número 98, de 1991|X-Force
Tempestade|tempestade x men;ororo munroe;storm marvel|Ororo Munroe|Halle Berry, nos filmes antigos dos X-Men|Controla o clima: chuva, raios e vento.|Tempestade é uma das X-Men mais poderosas e foi rainha de Wakanda ao se casar com o Pantera Negra nos quadrinhos.|Giant-Size X-Men número 1, de 1975|X-Men
Ciclope|ciclope x men;scott summers;cyclops marvel|Scott Summers|James Marsden, nos filmes antigos|Rajadas de energia pelos olhos, que ele controla com um visor.|Ciclope é o líder de campo dos X-Men e marido de Jean Grey nos quadrinhos.|The X-Men número 1, de 1963|X-Men
Jean Grey|jean grey;fenix x men;fenix negra|Jean Grey|Famke Janssen e Sophie Turner, nos filmes dos X-Men|Telepatia, telecinese e, como Fênix, poder cósmico quase sem limite.|Jean Grey é uma das fundadoras dos X-Men, ligada à Força Fênix.|The X-Men número 1, de 1963|X-Men
Demolidor|demolidor;daredevil;matt murdock|Matthew Michael Murdock, o Matt Murdock|Charlie Cox|Cego, mas tem sentidos aguçados e um radar natural, e é acrobata e lutador.|Matt Murdock é advogado de dia e justiceiro em Hell's Kitchen à noite.|Daredevil número 1, de 1964|Defensores
Justiceiro|justiceiro;punisher;frank castle|Frank Castle|Jon Bernthal|Não tem superpoderes. É ex-fuzileiro, atirador e estrategista.|Frank Castle perdeu a família num tiroteio da máfia e virou o Justiceiro.|Amazing Spider-Man número 129, de 1974|Solitário
Rei do Crime|rei do crime;kingpin;wilson fisk|Wilson Fisk|Vincent D'Onofrio|Força física enorme e inteligência criminosa.|Wilson Fisk é o chefão do crime de Nova York e inimigo do Demolidor e do Homem-Aranha.|Amazing Spider-Man número 50, de 1967|Vilão
Venom|venom;eddie brock|Eddie Brock|Tom Hardy, nos filmes da Sony|Força, agilidade e regeneração, graças a um simbionte alienígena.|Venom é a união de Eddie Brock com um simbionte alienígena, ora vilão, ora anti-herói.|Amazing Spider-Man número 300, de 1988|Vilão e anti-herói
Duende Verde|duende verde;green goblin;norman osborn|Norman Osborn|Willem Dafoe|Força aumentada por soro, planador e bombas-abóbora.|Norman Osborn é um empresário que virou o Duende Verde, o maior inimigo do Homem-Aranha.|Amazing Spider-Man número 14, de 1964|Vilão
Doutor Octopus|doutor octopus;doc ock;otto octavius|Otto Octavius|Alfred Molina|Quatro braços mecânicos controlados pela mente e inteligência de gênio.|Otto Octavius é um cientista que ganhou tentáculos metálicos e se tornou inimigo do Homem-Aranha.|Amazing Spider-Man número 3, de 1963|Vilão
Mysterio|mysterio;quentin beck|Quentin Beck|Jake Gyllenhaal|Ilusões, hologramas e drones.|Quentin Beck é um ex-especialista em efeitos especiais que engana o mundo como um herói falso.|Amazing Spider-Man número 13, de 1964|Vilão
Abutre|abutre homem aranha;vulture;adrian toomes|Adrian Toomes|Michael Keaton|Asas tecnológicas de voo e força extra.|Adrian Toomes é um empresário que passou a roubar tecnologia alienígena e virou o Abutre.|Amazing Spider-Man número 2, de 1963|Vilão
Groot|groot|Groot|Vin Diesel, na voz|Cresce, regenera, estica os galhos e é muito forte.|Groot é uma árvore alienígena que só diz: Eu sou Groot. É membro dos Guardiões da Galáxia, melhor amigo do Rocket.|Tales to Astonish número 13, de 1960|Guardiões da Galáxia
Rocket|rocket raccoon;rocket guardioes|Rocket|Bradley Cooper, na voz|Gênio da engenharia e de armas, e muito bom de mira.|Rocket é um guaxinim geneticamente modificado, piloto, atirador e engenheiro dos Guardiões da Galáxia.|Marvel Preview número 7, de 1976|Guardiões da Galáxia
Senhor das Estrelas|senhor das estrelas;star lord;peter quill|Peter Jason Quill|Chris Pratt|Pistolas de elementos, botas de voo e muito carisma.|Peter Quill foi levado da Terra criança e virou o Senhor das Estrelas, líder dos Guardiões da Galáxia.|Marvel Preview número 4, de 1976|Guardiões da Galáxia
Gamora|gamora|Gamora|Zoe Saldana|Mestra em combate, agilidade e força.|Gamora foi criada por Thanos, rebelou-se e entrou para os Guardiões da Galáxia. É conhecida como a mulher mais perigosa da galáxia.|Strange Tales número 180, de 1975|Guardiões da Galáxia
Drax|drax;drax o destruidor|Arthur Douglas, o Drax|Dave Bautista|Força e resistência enormes.|Drax quer vingar a morte da família e é conhecido por levar tudo ao pé da letra.|Iron Man número 55, de 1973|Guardiões da Galáxia
Nebulosa|nebulosa guardioes;nebula marvel|Nebulosa|Karen Gillan|Ciborgue com força e treino de combate.|Nebulosa é filha adotiva de Thanos e irmã de Gamora. Passou de inimiga a aliada.|Avengers número 257, de 1985|Guardiões da Galáxia
Mantis|mantis marvel;mantis guardioes|Mantis|Pom Klementieff|Empatia: sente e controla emoções.|Mantis é empata e se junta aos Guardiões da Galáxia.|Avengers número 112, de 1973|Guardiões da Galáxia
Shang-Chi|shang chi|Shang-Chi|Simu Liu|Mestre de kung fu e dono dos Dez Anéis.|Shang-Chi é filho de Wenwu, líder dos Dez Anéis, e escolhe seguir outro caminho.|Special Marvel Edition número 15, de 1973|Vingadores
Cavaleiro da Lua|cavaleiro da lua;moon knight;marc spector|Marc Spector|Oscar Isaac|Força e velocidade potencializadas pelo deus egípcio Khonshu.|Marc Spector é um mercenário e uma pessoa com várias identidades, entre elas Steven Grant e Jake Lockley.|Werewolf by Night número 32, de 1975|Solitário
Ms. Marvel|ms marvel;miss marvel;kamala khan|Kamala Khan|Iman Vellani|Estica e muda de forma, com poderes cósmicos.|Kamala Khan é uma adolescente de Nova Jersey, fã dos Vingadores, que ganha poderes e vira a Ms. Marvel.|Captain Marvel número 14, de 2013|Vingadores e Marvels
Mulher-Hulk|mulher hulk;she hulk;jennifer walters|Jennifer Walters|Tatiana Maslany|Força enorme, e consegue manter a mente quando se transforma.|Jennifer Walters é advogada e prima de Bruce Banner. Ganhou poderes com uma transfusão de sangue.|The Savage She-Hulk número 1, de 1980|Vingadores
Namor|namor|Namor McKenzie|Tenoch Huerta|Voo, força, respira na água e vive no mar.|Namor é o rei de Talocan, um reino submarino, conhecido como mutante do mar. Um dos primeiros heróis da Marvel.|Marvel Comics número 1, de 1939|Atlantes
Shuri|shuri|Shuri|Letitia Wright|Gênia da tecnologia de Wakanda.|Shuri é a princesa de Wakanda e irmã de T'Challa. Em Wakanda para Sempre, assume o manto da Pantera Negra.|Black Panther número 1, de 2005|Wakanda
Galactus|galactus|Galactus|Ralph Ineson, em Quarteto Fantástico: Primeiros Passos|Poder cósmico gigantesco, devora planetas para sobreviver.|Galactus é um devorador de mundos e uma das maiores ameaças do universo, ligada ao Surfista Prateado.|Fantastic Four número 48, de 1966|Cósmico
Quarteto Fantástico|quarteto fantastico|Reed Richards, Sue Storm, Johnny Storm e Ben Grimm|Pedro Pascal, Vanessa Kirby, Joseph Quinn e Ebon Moss-Bachrach, no filme de 2025|Esticar, ficar invisível, pegar fogo e ter força de pedra.|O Quarteto Fantástico é a primeira família da Marvel: Senhor Fantástico, Mulher Invisível, Tocha Humana e o Coisa.|Fantastic Four número 1, de 1961|Quarteto Fantástico
Senhor Fantástico|senhor fantastico;reed richards|Reed Richards|Pedro Pascal, no filme de 2025|Corpo elástico e inteligência genial.|Reed Richards é o líder do Quarteto Fantástico e um dos maiores cientistas da Marvel.|Fantastic Four número 1, de 1961|Quarteto Fantástico
Mulher Invisível|mulher invisivel;sue storm|Susan Storm|Vanessa Kirby, no filme de 2025|Invisibilidade e campos de força.|Sue Storm é a Mulher Invisível, do Quarteto Fantástico.|Fantastic Four número 1, de 1961|Quarteto Fantástico
Tocha Humana|tocha humana;johnny storm|Johnny Storm|Joseph Quinn, no filme de 2025|Voo, fogo e explosões de calor.|Johnny Storm é irmão de Sue e o Tocha Humana do Quarteto Fantástico.|Fantastic Four número 1, de 1961|Quarteto Fantástico
O Coisa|o coisa;ben grimm;the thing|Benjamin Grimm|Ebon Moss-Bachrach, no filme de 2025|Força sobre-humana e corpo de pedra.|Ben Grimm é o Coisa, do Quarteto Fantástico, um piloto transformado em pedra pelos raios cósmicos.|Fantastic Four número 1, de 1961|Quarteto Fantástico
Dormammu|dormammu|Dormammu|Benedict Cumberbatch, na voz|Poder mágico imenso e controle da Dimensão Sombria.|Dormammu governa a Dimensão Sombria e é o maior inimigo do Doutor Estranho.|Strange Tales número 126, de 1964|Vilão
Hela|hela|Hela|Cate Blanchett|Força, necro-poder e armas de energia negra.|Hela é a deusa da morte e irmã mais velha de Thor, que foi presa por Odin.|Journey into Mystery número 102, de 1964|Asgard
Killmonger|killmonger;erik killmonger|Erik Stevens, o Killmonger|Michael B. Jordan|Força, treino militar e traje de vibranium.|Erik Killmonger é o primo de T'Challa que quer tomar o trono de Wakanda.|Jungle Action número 6, de 1973|Vilão
Kang|kang;kang o conquistador|Nathaniel Richards, o Kang|Jonathan Majors|Tecnologia avançada e viagem no tempo.|Kang é o conquistador que viaja pelo tempo e pelo multiverso.|Avengers número 8, de 1964|Vilão
Apocalipse|apocalipse x men;en sabah nur|En Sabah Nur|Oscar Isaac, no filme X-Men: Apocalipse|Poderes quase sem limite e a capacidade de absorver outros mutantes.|Apocalipse é considerado o primeiro mutante e um dos maiores inimigos dos X-Men.|X-Factor número 5, de 1986|Vilão
Blade|blade marvel;blade o cacador de vampiros|Eric Brooks|Mahershala Ali foi anunciado, e Wesley Snipes fez os filmes dos anos 1998 a 2004|Força, agilidade e sentidos de vampiro, sem as fraquezas deles.|Blade é meio humano e meio vampiro, e caça vampiros.|Tomb of Dracula número 10, de 1973|Solitário
Miles Morales|miles morales|Miles Gonzalo Morales|Shameik Moore, na voz, nos filmes do Aranhaverso|Poderes de aranha, invisibilidade e descargas elétricas chamadas de ferrão de veneno.|Miles Morales é o Homem-Aranha de outro universo, do Aranhaverso.|Ultimate Fallen Future número 1, de 2011|Aranhaverso
Ironheart|ironheart;riri williams|Riri Williams|Dominique Thorne|Armadura tecnológica criada por ela.|Riri Williams é uma jovem gênia que construiu a própria armadura inspirada em Tony Stark.|Invincible Iron Man número 7, de 2016|Heróis jovens
Yelena Belova|yelena belova|Yelena Belova|Florence Pugh|Combate treinado, sem superpoderes.|Yelena é irmã de Natasha e uma Viúva Negra.|Inhumans número 5, de 1999|Thunderbolts
Wong|wong|Wong|Benedict Wong|Magia e conhecimento místico.|Wong é o bibliotecário de Kamar-Taj e aliado de Doutor Estranho.|Strange Tales número 110, de 1963|Mestres das Artes Místicas
Pepper Potts|pepper potts|Virginia Potts|Gwyneth Paltrow|Inteligência e liderança empresarial.|Pepper é a esposa de Tony Stark e CEO da Stark Industries.|Tales of Suspense número 45, de 1963|Stark
Happy Hogan|happy hogan|Harold Hogan|Jon Favreau|Segurança e lealdade.|Happy é chefe de segurança de Tony e amigo de Peter Parker.|Tales of Suspense número 45, de 1963|Stark
Maria Hill|maria hill|Maria Hill|Cobie Smulders|Estrategista e agente de elite.|Maria Hill é ex-agente da S.H.I.E.L.D. e braço direito de Nick Fury.|Secret War número 1, de 2004|S.H.I.E.L.D.
Phil Coulson|phil coulson;agente coulson|Phil Coulson|Clark Gregg|Agente da S.H.I.E.L.D., sem superpoderes.|Coulson é um agente dedicado e fã de heróis, líder da série Agentes da S.H.I.E.L.D..|Homem de Ferro, de 2008|S.H.I.E.L.D.
Agatha Harkness|agatha harkness|Agatha Harkness|Kathryn Hahn|Bruxaria e feitiços.|Agatha é uma bruxa centenária que protagoniza Agatha desde Sempre.|Fantastic Four número 94, de 1970|Bruxas
Sentinela|sentinela marvel|Robert Reynolds, o Bob|Lewis Pullman, em Thunderbolts*|Poder quase sem limite e instabilidade mental.|Bob Reynolds é o Sentinela e se torna o centro de Thunderbolts*.|Sentry número 1, de 2000|Thunderbolts
John Walker|john walker|John Walker|Wyatt Russell|Força de super-soldado.|John Walker foi o Capitão América do governo e depois o Agente Americano.|Captain America número 323, de 1986|Thunderbolts
""".trim().lines()

    private val FILMS = """
Homem de Ferro|homem de ferro;iron man|2008|Jon Favreau|Obadiah Stane, o Monge de Ferro|Tony Stark, preso no Afeganistão por terroristas, constrói uma armadura e vira o Homem de Ferro. Foi o primeiro filme do MCU.|1
O Incrível Hulk|o incrivel hulk;incrivel hulk|2008|Louis Leterrier|O Abominável|Bruce Banner foge do exército enquanto busca uma cura para o Hulk.|1
Homem de Ferro 2|homem de ferro 2;iron man 2|2010|Jon Favreau|Ivan Vanko, o Chicote Negro, e Justin Hammer|Tony revela ser o Homem de Ferro, enfrenta a rivalidade com Hammer e o veneno do reator.|1
Thor|thor;filme thor;thor 2011|2011|Kenneth Branagh|Loki|Thor é banido de Asgard para a Terra e aprende a ser digno do Mjölnir.|1
Capitão América: O Primeiro Vingador|o primeiro vingador;capitao america o primeiro vingador;capitao america 1|2011|Joe Johnston|Caveira Vermelha|Steve Rogers vira o Capitão América e enfrenta a Hydra na Segunda Guerra.|1
Os Vingadores|os vingadores;vingadores 2012;the avengers|2012|Joss Whedon|Loki e os Chitauri|Nick Fury reúne os heróis para impedir Loki e a invasão chitauri em Nova York.|1
Homem de Ferro 3|homem de ferro 3;iron man 3|2013|Shane Black|Aldrich Killian, o falso Mandarim|Tony enfrenta o Mandarim e a Extremis, depois do trauma de Nova York.|2
Thor: O Mundo Sombrio|o mundo sombrio;thor 2;thor o mundo sombrio|2013|Alan Taylor|Malekith|Thor enfrenta os elfos negros, que querem usar o Éter, a Joia da Realidade.|2
Capitão América 2: O Soldado Invernal|o soldado invernal;soldado invernal filme;capitao america 2|2014|Anthony e Joe Russo|O Soldado Invernal e Alexander Pierce, da Hydra|Steve descobre que a Hydra se infiltrou na S.H.I.E.L.D.|2
Guardiões da Galáxia|guardioes da galaxia;guardioes da galaxia 1|2014|James Gunn|Ronan, o Acusador|Peter Quill forma um grupo improvável para impedir Ronan de usar a Joia do Poder.|2
Vingadores: Era de Ultron|era de ultron;vingadores 2|2015|Joss Whedon|Ultron|Os Vingadores enfrentam o robô Ultron, que quer extinguir a humanidade.|2
Homem-Formiga|homem formiga;ant man 1|2015|Peyton Reed|Darren Cross, o Jaqueta Amarela|Scott Lang, um ex-ladrão, usa o traje de Hank Pym para um assalto heroico.|2
Capitão América: Guerra Civil|guerra civil;capitao america 3|2016|Anthony e Joe Russo|Helmut Zemo|Os heróis se dividem entre os Acordos de Sokovia, entre Tony e Steve.|3
Doutor Estranho|doutor estranho;doctor strange 2016|2016|Scott Derrickson|Kaecilius e Dormammu|Um neurocirurgião aprende artes místicas e se torna o Mago Supremo.|3
Guardiões da Galáxia Vol. 2|guardioes da galaxia 2;guardioes 2|2017|James Gunn|Ego, o Planeta Vivo|Peter Quill encontra o pai, Ego.|3
Homem-Aranha: De Volta ao Lar|de volta ao lar;homem aranha 2017|2017|Jon Watts|Abutre, Adrian Toomes|Peter Parker tenta provar que merece ser um Vingador.|3
Thor: Ragnarok|thor ragnarok;ragnarok|2017|Taika Waititi|Hela|Thor, preso em Sakaar com o Hulk, volta a Asgard para enfrentar Hela.|3
Pantera Negra|pantera negra;filme pantera negra|2018|Ryan Coogler|Erik Killmonger|T'Challa assume o trono de Wakanda e é desafiado por Killmonger.|3
Vingadores: Guerra Infinita|guerra infinita;vingadores 3|2018|Anthony e Joe Russo|Thanos|Thanos reúne as Joias do Infinito e estala os dedos, eliminando metade da vida.|3
Homem-Formiga e a Vespa|homem formiga e a vespa;ant man 2|2018|Peyton Reed|Fantasma, Ava Starr|Scott e Hope buscam Janet no Reino Quântico.|3
Capitã Marvel|capita marvel;captain marvel|2019|Anna Boden e Ryan Fleck|Yon-Rogg, dos Kree|Carol Danvers descobre seus poderes e a verdade sobre os Kree e os Skrulls, nos anos 90.|3
Vingadores: Ultimato|ultimato;endgame;vingadores ultimato;vingadores 4|2019|Anthony e Joe Russo|Thanos|Os heróis sobreviventes viajam no tempo para desfazer o estalo de Thanos.|3
Homem-Aranha: Longe de Casa|longe de casa;homem aranha 2019|2019|Jon Watts|Mysterio, Quentin Beck|Peter viaja pela Europa e enfrenta ilusões de Mysterio.|3
Viúva Negra|viuva negra;black widow|2021|Cate Shortland|Dreykov, o Treinador|Natasha reencontra a família russa e destrói a Sala Vermelha.|4
Shang-Chi e a Lenda dos Dez Anéis|shang chi e a lenda dos dez aneis;lenda dos dez aneis|2021|Destin Daniel Cretton|Wenwu, o Mandarim|Shang-Chi enfrenta o passado e o pai, líder dos Dez Anéis.|4
Eternos|eternos;eternals|2021|Chloé Zhao|Os Deviantes, o Kro e Ikaris|Seres imortais protegem a Terra dos Deviantes por séculos.|4
Homem-Aranha: Sem Volta para Casa|sem volta para casa;homem aranha 2021|2021|Jon Watts|Duende Verde e Doutor Octopus|Peter pede um feitiço ao Doutor Estranho e abre o multiverso, trazendo vilões de outros mundos.|4
Doutor Estranho no Multiverso da Loucura|multiverso da loucura;doutor estranho 2|2022|Sam Raimi|Wanda, a Feiticeira Escarlate|Strange e America Chavez percorrem universos para fugir de Wanda.|4
Thor: Amor e Trovão|amor e trovao;thor 4|2022|Taika Waititi|Gorr, o Carniceiro dos Deuses|Thor e Jane Foster, a Poderosa Thor, enfrentam Gorr.|4
Pantera Negra: Wakanda para Sempre|wakanda para sempre;pantera negra 2|2022|Ryan Coogler|Namor|Wakanda enfrenta Namor e Talocan após a morte do rei T'Challa.|4
Homem-Formiga e a Vespa: Quantumania|quantumania;homem formiga 3|2023|Peyton Reed|Kang, o Conquistador|Scott, Hope e a família ficam presos no Reino Quântico com Kang.|5
Guardiões da Galáxia Vol. 3|guardioes da galaxia 3;guardioes 3|2023|James Gunn|O Alto Evolucionário|Os Guardiões tentam salvar a vida do Rocket e descobrem seu passado.|5
As Marvels|as marvels|2023|Nia DaCosta|Dar-Benn|Carol Danvers, Monica Rambeau e Kamala Khan trocam de lugar a cada vez que usam seus poderes.|5
Deadpool & Wolverine|deadpool e wolverine;deadpool 3;deadpool wolverine|2024|Shawn Levy|Cassandra Nova|Deadpool recruta um Wolverine de outro universo para salvar o seu mundo.|5
Capitão América: Admirável Mundo Novo|admiravel mundo novo;capitao america 4|2025|Julius Onah|Samuel Sterns, o Líder, e o Hulk Vermelho|Sam Wilson, como Capitão América, enfrenta uma conspiração internacional.|5
Thunderbolts*|thunderbolts;thunderbolts asterisco|2025|Jake Schreier|O Sentinela, Bob Reynolds|Um time de anti-heróis é reunido e enfrenta o Sentinela.|5
Quarteto Fantástico: Primeiros Passos|primeiros passos;quarteto fantastico filme|2025|Matt Shakman|Galactus|O Quarteto Fantástico enfrenta Galactus, um devorador de mundos, num universo retrofuturista.|6
""".trim().lines()

    private class Ch(
        val display: String, val aliases: List<Regex>, val maxAlias: Int,
        val real: String, val actor: String, val powers: String, val summary: String, val first: String, val team: String
    )

    private class Fl(
        val title: String, val aliases: List<Regex>, val maxAlias: Int,
        val year: String, val director: String, val villain: String, val summary: String, val phase: String
    )

    private fun regexes(text: String): Pair<List<Regex>, Int> {
        val list = text.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        return Pair(list.map { Regex("\\b" + Regex.escape(it) + "\\b") }, list.maxOfOrNull { it.length } ?: 0)
    }

    private val chars: List<Ch> by lazy {
        CHARS.mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 8) null
            else {
                val (re, mx) = regexes(p[1])
                Ch(p[0], re, mx, p[2], p[3], p[4], p[5], p[6], p[7])
            }
        }
    }

    private val films: List<Fl> by lazy {
        FILMS.mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 7) null
            else {
                val (re, mx) = regexes(p[1])
                Fl(p[0], re, mx, p[2], p[3], p[4], p[5], p[6])
            }
        }
    }

    /** Pergunta # resposta # palavras que indicam acerto */
    val QUIZ = listOf(
        "Quem interpreta o Homem de Ferro no cinema?#Robert Downey Jr.#downey",
        "Qual é o nome verdadeiro do Capitão América?#Steve Rogers.#steve|rogers",
        "Quem é o deus do trovão na Marvel?#Thor.#thor",
        "De que metal é feito o escudo do Capitão América?#Vibranium.#vibranium",
        "Quantas Joias do Infinito existem?#Seis.#seis|6",
        "Qual Joia do Infinito é amarela?#A Joia da Mente.#mente",
        "Qual Joia do Infinito é azul?#A Joia do Espaço.#espaco",
        "Quem é o vilão de Vingadores: Guerra Infinita?#Thanos.#thanos",
        "Em que ano foi lançado Homem de Ferro, o primeiro filme do MCU?#Em 2008.#2008",
        "Quem criou o Homem-Aranha junto com Steve Ditko?#Stan Lee.#stan|lee",
        "Qual é o nome do martelo do Thor?#Mjölnir.#mjolnir",
        "Qual é a nação do Pantera Negra?#Wakanda.#wakanda",
        "Quem é o irmão adotivo de Thor?#Loki.#loki",
        "Qual herói diz: Eu sou Groot?#O Groot.#groot",
        "Quem é a Feiticeira Escarlate?#Wanda Maximoff.#wanda|maximoff",
        "Qual herói vira um gigante verde quando fica com raiva?#O Hulk.#hulk",
        "Quem interpreta o Thor no cinema?#Chris Hemsworth.#hemsworth",
        "Qual é o nome verdadeiro do Homem-Aranha?#Peter Parker.#peter|parker",
        "Quem dirigiu Vingadores: Ultimato?#Os irmãos Russo.#russo",
        "Qual é a agência de espionagem de Nick Fury?#A S.H.I.E.L.D..#shield|s h i e l d",
        "Quem é o Mago Supremo do cinema?#O Doutor Estranho.#estranho|strange",
        "Quem interpreta Wolverine nos filmes dos X-Men?#Hugh Jackman.#jackman",
        "Quem é o Soldado Invernal?#Bucky Barnes.#bucky|barnes",
        "Quem fez o papel da Viúva Negra?#Scarlett Johansson.#scarlett|johansson",
        "De qual planeta Thanos vem?#De Titã.#tita|titan"
    )

    private val ACTOR = Regex("\\b(quem (interpreta|faz|vive|da vida|atua|e o ator|e a atriz|foi o ator|foi a atriz|interpretou)|ator|atriz|interpretado|interpretada|interprete|dublador|dubla)\\b")
    private val POWERS = Regex("\\b(poder|poderes|superpoder|superpoderes|habilidade|habilidades|o que (ele|ela) (faz|consegue|pode)|sabe fazer)\\b")
    private val REAL = Regex("\\b(nome (verdadeiro|real|de verdade|civil)|identidade|alter ego|por tras da mascara|nome de nascimento)\\b")
    private val FIRST = Regex("\\b(primeira aparicao|primeira vez|apareceu pela primeira|quando (surgiu|foi criado)|estreou nos quadrinhos|nos quadrinhos)\\b")
    private val TEAM = Regex("\\b(equipe|grupo|faz parte|pertence|de que time|qual time)\\b")
    private val FILM_ATTR = Regex(
        "\\b(quando (saiu|foi lancado|lancou|estreou)|ano (de|do) (lancamento|filme)|lancamento|diretor|dirigiu|dirigido|vilao|antagonista|" +
            "sobre o que|trama|sinopse|enredo|em que fase|qual fase|do filme|o filme|filme)\\b"
    )
    private val ABOUT = Regex("\\b(fale sobre|me fale|conte sobre|me conte|resumo|explique|o que e|o que foi)\\b")
    private val FILM_YEAR = Regex("\\b(quando|ano|lancamento|lancado|saiu|estreou)\\b")
    private val FILM_DIR = Regex("\\b(diretor|dirigiu|dirigido|direcao)\\b")
    private val FILM_VIL = Regex("\\b(vilao|antagonista|inimigo|contra quem)\\b")
    private val FILM_PHASE = Regex("\\b(fase)\\b")

    /** Responde perguntas de Marvel, ou devolve null se a frase não for sobre personagens ou filmes conhecidos. */
    fun answer(n: String): String? {
        val ch = chars.filter { c -> c.aliases.any { it.containsMatchIn(n) } }.maxByOrNull { c ->
            c.aliases.filter { it.containsMatchIn(n) }.maxOf { it.pattern.length }
        }
        val fl = films.filter { f -> f.aliases.any { it.containsMatchIn(n) } }.maxByOrNull { f ->
            f.aliases.filter { it.containsMatchIn(n) }.maxOf { it.pattern.length }
        }
        if (ch == null && fl == null) return null
        if (ch == null && !(FILM_ATTR.containsMatchIn(n) || ABOUT.containsMatchIn(n))) return null

        val chLen = ch?.aliases?.filter { it.containsMatchIn(n) }?.maxOfOrNull { it.pattern.length } ?: 0
        val flLen = fl?.aliases?.filter { it.containsMatchIn(n) }?.maxOfOrNull { it.pattern.length } ?: 0
        val filmAttr = FILM_ATTR.containsMatchIn(n)

        if (fl != null && (ch == null || (filmAttr && !ACTOR.containsMatchIn(n)) || flLen > chLen)) return film(fl, n)
        return if (ch != null) character(ch, n) else null
    }

    private fun film(f: Fl, n: String): String {
        return when {
            FILM_DIR.containsMatchIn(n) -> "${f.title} foi dirigido por ${f.director}."
            FILM_VIL.containsMatchIn(n) -> "O vilão de ${f.title} é ${f.villain}."
            FILM_PHASE.containsMatchIn(n) -> "${f.title} faz parte da Fase ${f.phase} do Universo Cinematográfico Marvel."
            FILM_YEAR.containsMatchIn(n) -> "${f.title} foi lançado em ${f.year}."
            else -> "${f.title}, de ${f.year}, dirigido por ${f.director}. ${f.summary}"
        }
    }

    private fun character(c: Ch, n: String): String {
        return when {
            ACTOR.containsMatchIn(n) -> "No cinema, ${c.display} é vivido por ${c.actor}."
            POWERS.containsMatchIn(n) -> "${c.display}: ${c.powers}"
            REAL.containsMatchIn(n) -> "A identidade de ${c.display} é ${c.real}."
            FIRST.containsMatchIn(n) -> "${c.display} estreou nos quadrinhos em ${c.first}."
            TEAM.containsMatchIn(n) -> "${c.display} está ligado a: ${c.team}."
            else -> "${c.summary} No cinema: ${c.actor}."
        }
    }

    private fun r(pattern: String, vararg answers: String) = Intent(Regex(pattern), answers.toList())

    /** Responde assuntos gerais da Marvel (joias, lugares, frases...), que têm prioridade sobre o perfil de personagem. */
    fun specific(n: String): String? {
        for (i in SPECIFIC) if (i.pattern.containsMatchIn(n)) return i.answers[(Math.random() * i.answers.size).toInt()]
        return null
    }

    /** Assuntos gerais da Marvel. */
    private val SPECIFIC: List<Intent> = listOf(
        r("\\b(joias|joia|gemas|pedras) do infinito\\b|\\bcores das joias\\b",
            "São seis Joias do Infinito: Espaço, azul; Mente, amarela; Realidade, vermelha; Poder, roxa; Tempo, verde; e Alma, laranja."),
        r("\\bonde (esta|estava|fica) (a )?joia do (espaco)\\b|\\btesseract\\b",
            "O Tesseract guardava a Joia do Espaço. Apareceu em Capitão América: O Primeiro Vingador e em Os Vingadores."),
        r("\\bcetro (do )?loki\\b|\\bjoia da mente\\b", "A Joia da Mente ficou no cetro de Loki e depois na testa do Visão."),
        r("\\bjoia da realidade|\\betere\\b", "A Joia da Realidade é o Éter, que apareceu em Thor: O Mundo Sombrio e ficou com o Colecionador."),
        r("\\bjoia do tempo|\\bolho de agamotto\\b", "A Joia do Tempo ficava no Olho de Agamotto, guardado por Doutor Estranho."),
        r("\\bjoia da alma|\\bvormir\\b", "A Joia da Alma ficava em Vormir e exigia o sacrifício de algo que se ama. Natasha se sacrificou por ela, em Ultimato."),
        r("\\bjoia do poder\\b", "A Joia do Poder ficava no Orbe, que Peter Quill pegou em Guardiões da Galáxia."),
        r("\\bmanopla do infinito\\b", "A Manopla do Infinito é a luva que reúne as seis Joias. Thanos a usou para estalar os dedos."),
        r("\\b(o que foi|o que e) (o )?(estalo|blip)\\b|\\bestalo do thanos\\b",
            "O Estalo foi quando Thanos eliminou metade da vida do universo, em Guerra Infinita. Cinco anos depois, em Ultimato, os heróis reverteram isso."),
        r("\\bcomo (o )?(tony|homem de ferro) (morreu|morre)|\\bmorte do (tony|homem de ferro)\\b",
            "Tony Stark morreu em Ultimato ao usar as Joias do Infinito para eliminar Thanos e o exército dele. Suas últimas palavras de herói foram: eu sou o Homem de Ferro."),
        r("\\bquem matou (o )?thanos|\\bcomo (o )?thanos (morreu|morre)\\b",
            "Em Ultimato, Thor cortou a cabeça de Thanos no passado, e depois o Homem de Ferro estalou os dedos para destruir o Thanos do passado e o exército dele."),
        r("\\bcomo (a )?(natasha|viuva negra) (morreu|morre)\\b", "Natasha se sacrificou em Vormir, em Ultimato, para que Clint e ela conseguissem a Joia da Alma."),
        r("\\bquem (foi )?o primeiro vingador\\b", "Steve Rogers, o Capitão América, é conhecido como o Primeiro Vingador."),
        r("\\b(vingadores|vingadores originais) (originais|do filme)\\b|\\bquem sao os vingadores\\b|\\bquem e vingador\\b",
            "Os Vingadores originais do cinema, de 2012, são o Homem de Ferro, o Capitão América, o Thor, o Hulk, a Viúva Negra e o Gavião Arqueiro."),
        r("\\bquem sao os guardioes da galaxia\\b|\\bmembros dos guardioes\\b",
            "Os Guardiões da Galáxia são o Senhor das Estrelas, Gamora, Drax, Rocket e Groot, com Nebulosa e Mantis em outros filmes."),
        r("\\bquem sao os x men\\b|\\bmembros dos x men\\b|\\bquem faz parte dos x men\\b",
            "Os X-Men são mutantes liderados pelo Professor Xavier. Entre eles estão Wolverine, Tempestade, Ciclope, Jean Grey, Fera, Vampira, Gambit e Noturno."),
        r("\\bquem sao os (defensores|thunderbolts)\\b", "Os Defensores reúnem o Demolidor, Jessica Jones, Luke Cage e Punho de Ferro. Os Thunderbolts são anti-heróis reunidos pelo governo."),
        r("\\bquem (criou|inventou|fundou) a marvel\\b|\\bcriadores da marvel\\b|\\bstan lee\\b",
            "A Marvel foi fundada em 1939, com o nome Timely Comics. Stan Lee, Jack Kirby e Steve Ditko criaram muitos heróis dos anos 1960, como Homem-Aranha, Hulk, Thor, Homem de Ferro, X-Men e Quarteto Fantástico. Stan Lee faleceu em 2018."),
        r("\\bquem (e|eh) (o )?(presidente|chefe) da marvel (studios)?\\b|\\bkevin feige\\b",
            "Kevin Feige é o presidente da Marvel Studios e o grande arquiteto do Universo Cinematográfico Marvel."),
        r("\\b(quando|quem) (a )?disney (comprou|adquiriu) (a )?marvel\\b|\\bdisney compra\\b",
            "A Disney comprou a Marvel em 2009, por cerca de 4 bilhões de dólares."),
        r("\\b(o que e|o que significa) (o )?(mcu|universo cinematografico)\\b",
            "MCU é o Universo Cinematográfico Marvel, a série de filmes e séries que começou com Homem de Ferro, em 2008."),
        r("\\bquantos filmes (tem|tem o|da|existem na) (marvel|mcu)\\b|\\bquantos filmes (a )?marvel\\b",
            "O MCU tem 37 filmes até Quarteto Fantástico: Primeiros Passos, de 2025. Há mais séries e novidades a caminho."),
        r("\\bordem (dos )?filmes (da )?(marvel|mcu)\\b|\\bordem para assistir\\b|\\bordem de lancamento\\b",
            "Ordem de lançamento: Fase 1, Homem de Ferro, Hulk, Homem de Ferro 2, Thor, Capitão América e Os Vingadores. Peça a fase, por exemplo: filmes da fase 2."),
        r("\\bfilmes (da )?fase (1|um)\\b|\\bfase (1|um)\\b",
            "Fase 1: Homem de Ferro, O Incrível Hulk, Homem de Ferro 2, Thor, Capitão América: O Primeiro Vingador e Os Vingadores."),
        r("\\bfilmes (da )?fase (2|dois)\\b|\\bfase (2|dois)\\b",
            "Fase 2: Homem de Ferro 3, Thor: O Mundo Sombrio, Capitão América: O Soldado Invernal, Guardiões da Galáxia, Vingadores: Era de Ultron e Homem-Formiga."),
        r("\\bfilmes (da )?fase (3|tres)\\b|\\bfase (3|tres)\\b",
            "Fase 3: Guerra Civil, Doutor Estranho, Guardiões 2, Homem-Aranha: De Volta ao Lar, Thor: Ragnarok, Pantera Negra, Guerra Infinita, Homem-Formiga e a Vespa, Capitã Marvel, Ultimato e Homem-Aranha: Longe de Casa."),
        r("\\bfilmes (da )?fase (4|quatro)\\b|\\bfase (4|quatro)\\b",
            "Fase 4: Viúva Negra, Shang-Chi, Eternos, Homem-Aranha: Sem Volta para Casa, Doutor Estranho no Multiverso da Loucura, Thor: Amor e Trovão e Pantera Negra: Wakanda para Sempre."),
        r("\\bfilmes (da )?fase (5|cinco)\\b|\\bfase (5|cinco)\\b",
            "Fase 5: Quantumania, Guardiões da Galáxia Vol. 3, As Marvels, Deadpool & Wolverine, Capitão América: Admirável Mundo Novo e Thunderbolts*."),
        r("\\bfilmes (da )?fase (6|seis)\\b|\\bfase (6|seis)\\b",
            "A Fase 6 começou com Quarteto Fantástico: Primeiros Passos, em 2025."),
        r("\\b(series|serie) (da )?(marvel|mcu|disney)\\b|\\bseries do mcu\\b",
            "Séries do MCU no Disney Plus: WandaVision, Falcão e o Soldado Invernal, Loki, What If, Gavião Arqueiro, Cavaleiro da Lua, Ms. Marvel, Mulher-Hulk, Invasão Secreta, Echo, Agatha desde Sempre, Demolidor: Renascido e Ironheart."),
        r("\\bmaior bilheteria (da )?marvel\\b|\\bfilme mais (rentavel|assistido) (da )?marvel\\b|\\bbilheteria do ultimato\\b",
            "Vingadores: Ultimato é a maior bilheteria da Marvel, com cerca de 2,8 bilhões de dólares, e esteve entre as maiores da história do cinema."),
        r("\\bcena pos creditos\\b|\\bcenas pos creditos\\b", "Os filmes do MCU costumam ter cenas durante ou depois dos créditos, com pistas dos próximos filmes."),
        r("\\b(o que e|como funciona) (o )?multiverso\\b", "No MCU, o multiverso são infinitas realidades paralelas, cada uma com versões diferentes dos heróis."),
        r("\\b(o que e|onde fica) wakanda\\b", "Wakanda é uma nação africana fictícia, avançada tecnologicamente por causa do vibranium, o metal mais valioso da Marvel."),
        r("\\b(o que e|de que e feito) (o )?vibranium\\b|\\bescudo do capitao\\b",
            "Vibranium é um metal raríssimo de Wakanda, que absorve vibrações. O escudo do Capitão América e o traje do Pantera Negra são feitos dele."),
        r("\\b(o que e|onde fica) asgard\\b", "Asgard é o reino de Thor, o lar dos deuses nórdicos na Marvel, que foi destruído em Ragnarok."),
        r("\\bmjolnir|\\bmartelo do thor\\b", "Mjölnir é o martelo de Thor. Só quem é digno consegue levantá-lo. Foi destruído por Hela, em Ragnarok."),
        r("\\bstormbreaker\\b|\\bmachado do thor\\b", "Stormbreaker é o machado forjado em Nidavellir, que Thor usou contra Thanos."),
        r("\\b(o que e|quem e) (a )?(shield|s h i e l d)\\b",
            "A S.H.I.E.L.D. é a agência de espionagem e segurança que Nick Fury dirigiu, que protege o mundo de ameaças."),
        r("\\b(o que e|quem e) (a )?hydra\\b", "A Hydra é uma organização extremista, nascida no nazismo, que enfrentou o Capitão América e infiltrou a S.H.I.E.L.D.."),
        r("\\b(quem sao|o que sao) (os )?(skrulls?|kree)\\b", "Os Skrulls são alienígenas que mudam de forma. Os Kree são uma raça guerreira azul, rivais deles."),
        r("\\bquem sao os chitauri\\b|\\bchitauri\\b", "Os Chitauri são o exército alienígena que Loki trouxe a Nova York em Os Vingadores."),
        r("\\bonde (fica|e) (a )?(sokovia|latveria|knowhere|vormir|xandar)\\b", "É um lugar fictício da Marvel: Sokovia, na Europa Oriental, Latvéria, do Doutor Destino, e Vormir, Knowhere e Xandar, no espaço."),
        r("\\b(frase|bordao) (do )?(capitao|capitao america)\\b|\\bvingadores avante\\b",
            "O Capitão América dá o grito de: Vingadores, avante! E também diz que pode fazer isso o dia todo."),
        r("\\b(frase|bordao) (do )?(groot)\\b", "A frase do Groot é: Eu sou Groot."),
        r("\\b(frase|bordao) (do )?(homem de ferro|tony stark)\\b", "A frase mais famosa do Tony Stark é: Eu sou o Homem de Ferro."),
        r("\\b(quem e|qual e) o (melhor|mais forte) (vingador|heroi|personagem)\\b",
            "É uma briga boa! Muita gente diz que a Capitã Marvel ou a Feiticeira Escarlate são as mais poderosas, e o Homem de Ferro e o Capitão América são os mais queridos. E você, quem escolhe?"),
        r("\\b(qual e )?(seu|sua) (heroi|vilao|personagem) (favorito|favorita)\\b",
            "Eu gosto do Homem de Ferro, pela inteligência e pelo humor. E você?"),
        r("\\bnunca vi nada igual\\b", "Marvel é assim mesmo!")
    )

    val CATCH_ALL: List<Intent> = listOf(
        r("\\bmarvel\\b", "Gosto de Marvel! Pergunte sobre personagens, atores, poderes, filmes, séries, joias do infinito ou me peça um quiz.")
    )
}
