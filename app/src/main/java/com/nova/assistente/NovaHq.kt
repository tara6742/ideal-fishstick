package com.nova.assistente

/**
 * Conhecimento de HQs (quadrinhos): Marvel, DC, Image, Turma da Mônica e mangás.
 * Funciona no celular, sem internet. Recebe o texto já normalizado (minúsculo, sem acento, sem pontuação).
 */
object NovaHq {

    private fun r(pattern: String, vararg answers: String) = Intent(Regex(pattern), answers.toList())

    fun answer(n: String): String? {
        for (i in LIST) if (i.pattern.containsMatchIn(n)) return i.answers[(Math.random() * i.answers.size).toInt()]
        return null
    }

    private val LIST: List<Intent> = listOf(
        // ---- conceitos ----
        r("\\b(o que e|o que sao) (uma |um )?(hq|hqs|historia em quadrinhos|historias em quadrinhos|quadrinhos)\\b",
            "HQ é história em quadrinhos: uma narrativa contada com desenhos em sequência, balões de fala e textos. Pode ser gibi, revista, mangá ou graphic novel."),
        r("\\b(o que e|o que sao) (uma |um )?graphic novel\\b",
            "Graphic novel é um livro de quadrinhos com uma história completa, geralmente mais longa e mais densa que uma revista mensal. Exemplos: Watchmen e Maus."),
        r("\\b(o que e|o que sao) (um |o )?(manga|mangas)\\b|\\bdiferenca (entre )?(hq|quadrinhos) (e|de) manga\\b",
            "Mangá é o quadrinho japonês, lido da direita para a esquerda e geralmente em preto e branco. Exemplos: Dragon Ball, de Akira Toriyama, One Piece, de Eiichiro Oda, e Naruto, de Masashi Kishimoto."),
        r("\\b(eras?|epocas?) (de ouro|de prata|de bronze|moderna|dos quadrinhos|das hqs)\\b|\\bera de ouro dos quadrinhos\\b",
            "Os fãs dividem a história dos quadrinhos americanos em eras. Era de Ouro: de 1938 até os anos 1950, com Superman e Capitão América. Era de Prata: de 1956 até o começo dos anos 1970, com os heróis da Marvel de Stan Lee. Era de Bronze: dos anos 1970 a meados dos 1980, com temas mais sombrios. Era Moderna: de 1985 em diante, com Watchmen e Cavaleiro das Trevas."),
        r("\\b(o que e|qual e) (a )?terra 616\\b|\\bterra 616\\b",
            "Terra-616 é o nome do universo principal da Marvel nos quadrinhos. O universo do cinema, o MCU, é a Terra-199999."),
        r("\\b(o que e|o que foi) (o )?(universo )?ultimate\\b|\\bterra 1610\\b",
            "O Universo Ultimate, a Terra-1610, foi uma versão moderna e separada dos heróis da Marvel, criada em 2000 com Ultimate Spider-Man, de Brian Michael Bendis e Mark Bagley. Foi lá que nasceu o Miles Morales."),
        r("\\b(o que e|o que foi) (a )?era do apocalipse\\b|\\bage of apocalypse\\b",
            "A Era do Apocalipse, de 1995, é uma realidade alternativa dos X-Men em que o Professor Xavier nunca existiu e o Apocalipse domina o mundo."),

        // ---- editoras e história ----
        r("\\b(quando|como) (a )?marvel (foi )?(fundada|comecou|surgiu|nasceu)\\b|\\bhistoria da marvel\\b|\\bantes de ser marvel\\b",
            "A Marvel começou em 1939 como Timely Comics, com Marvel Comics número 1. O nome Marvel Comics veio nos anos 1960, e Quarteto Fantástico número 1, de 1961, por Stan Lee e Jack Kirby, abriu a Era Marvel moderna."),
        r("\\b(o que e|quem e) (a )?dc( comics)?\\b|\\bhistoria da dc\\b|\\bquando (a )?dc (foi )?(fundada|comecou|surgiu|nasceu)\\b",
            "A DC Comics é a editora do Superman, Batman e Mulher-Maravilha. O Superman estreou em Action Comics número 1, de 1938, e o Batman em Detective Comics número 27, de 1939."),
        r("\\b(o que e|quando surgiu|quem fundou) (a )?image comics\\b",
            "A Image Comics foi fundada em 1992 por sete artistas que saíram da Marvel, entre eles Todd McFarlane, Jim Lee e Rob Liefeld. Publica Spawn e The Walking Dead."),
        r("\\b(quem|qual editora) (publica|lanca|edita) (marvel|dc|quadrinhos|hqs?) no brasil\\b|\\bpanini\\b",
            "No Brasil, a Panini publica HQs da Marvel e da DC. Também existem editoras de mangá, como a JBC e a Panini, e de quadrinhos brasileiros."),

        // ---- primeiros quadrinhos dos personagens ----
        r("\\b(quem criou|criador (do|da)|quando surgiu|primeira aparicao (do|da)) (o )?(homem aranha|spider man)\\b",
            "O Homem-Aranha foi criado por Stan Lee e Steve Ditko e estreou em Amazing Fantasy número 15, em agosto de 1962."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?hulk\\b",
            "O Hulk foi criado por Stan Lee e Jack Kirby e estreou em The Incredible Hulk número 1, em maio de 1962."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?thor\\b",
            "O Thor da Marvel foi criado por Stan Lee, Larry Lieber e Jack Kirby e estreou em Journey into Mystery número 83, em 1962."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(homem de ferro|iron man)\\b",
            "O Homem de Ferro foi criado por Stan Lee, Larry Lieber, Don Heck e Jack Kirby e estreou em Tales of Suspense número 39, em 1963."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (os )?vingadores\\b",
            "Os Vingadores foram criados por Stan Lee e Jack Kirby e estreiam em The Avengers número 1, em setembro de 1963."),
        r("\\b(quem criou|criador (do|da)|quando surgiram) (os )?x men\\b",
            "Os X-Men foram criados por Stan Lee e Jack Kirby e estreiam em X-Men número 1, em setembro de 1963."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(demolidor|daredevil)\\b",
            "O Demolidor foi criado por Stan Lee e Bill Everett e estreou em Daredevil número 1, em abril de 1964."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(capitao america)\\b",
            "O Capitão América foi criado por Joe Simon e Jack Kirby e estreou em Captain America Comics número 1, em 1941, com o herói socando Hitler na capa."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(pantera negra|black panther)\\b",
            "O Pantera Negra foi criado por Stan Lee e Jack Kirby e estreou em Fantastic Four número 52, em 1966. Foi o primeiro super-herói negro dos quadrinhos americanos mais conhecidos."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(wolverine|carcaju)\\b",
            "O Wolverine foi criado por Len Wein, Roy Thomas e John Romita Sr. e estreou em The Incredible Hulk número 180, em 1974."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(justiceiro|punisher)\\b",
            "O Justiceiro estreou em Amazing Spider-Man número 129, de 1974, criado por Gerry Conway, John Romita Sr. e Ross Andru."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?deadpool\\b",
            "O Deadpool foi criado por Rob Liefeld e Fabian Nicieza e estreou em The New Mutants número 98, em 1991."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?venom\\b",
            "O Venom foi criado por David Michelinie e Todd McFarlane e estreou em Amazing Spider-Man número 300, em 1988."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?thanos\\b",
            "O Thanos foi criado por Jim Starlin e estreou em Iron Man número 55, em 1973."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(miles morales)\\b",
            "O Miles Morales foi criado por Brian Michael Bendis e Sara Pichelli e estreou em 2011, no Universo Ultimate."),
        r("\\b(quem criou|criadores (do|da)|quando surgiu) (a )?(kamala khan|ms marvel|miss marvel)\\b",
            "A Kamala Khan, Ms. Marvel, foi criada por Sana Amanat, Stephen Wacker, G. Willow Wilson e Adrian Alphona e estreou em 2013."),
        r("\\b(quem criou|criador (do|da)|quando surgiram) (o )?quarteto fantastico\\b",
            "O Quarteto Fantástico foi criado por Stan Lee e Jack Kirby e estreou em Fantastic Four número 1, em novembro de 1961, o começo da Era Marvel."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?superman\\b",
            "O Superman foi criado por Jerry Siegel e Joe Shuster e estreou em Action Comics número 1, em 1938."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?batman\\b",
            "O Batman foi criado por Bob Kane e Bill Finger e estreou em Detective Comics número 27, em 1939."),
        r("\\b(quem criou|criadora?|criador (do|da)|quando surgiu) (a )?mulher maravilha\\b",
            "A Mulher-Maravilha foi criada por William Moulton Marston e H. G. Peter e estreou em All Star Comics número 8, em 1941."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(coringa|joker)\\b",
            "O Coringa estreou em Batman número 1, de 1940, e a criação é creditada a Bill Finger, Bob Kane e Jerry Robinson."),
        r("\\b(quem criou|criadores (do|da)|quando surgiu) (a )?arlequina\\b|\\bharley quinn\\b",
            "A Arlequina foi criada por Paul Dini e Bruce Timm e estreou na série animada Batman, de 1992."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?(flash)\\b",
            "O primeiro Flash, Jay Garrick, estreou em 1940. O mais famoso, Barry Allen, estreou em Showcase número 4, de 1956, e abriu a Era de Prata da DC."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (a )?liga da justica\\b",
            "A Liga da Justiça estreou em The Brave and the Bold número 28, de 1960, reunindo os grandes heróis da DC."),
        r("\\b(quem criou|criador (do|da)|quando surgiu) (o )?spawn\\b",
            "O Spawn foi criado por Todd McFarlane em 1992, e é o grande sucesso da Image Comics."),

        // ---- sagas famosas ----
        r("\\bmorte (da )?gwen stacy\\b|\\bquem matou (a )?gwen stacy\\b",
            "A morte da Gwen Stacy está em Amazing Spider-Man números 121 e 122, de 1973. O Duende Verde a joga de uma ponte, e muita gente diz que ali acabou a inocência dos quadrinhos."),
        r("\\b(um dia a mais|one more day)\\b",
            "Um Dia a Mais, de 2007, é a história em que Peter Parker e Mary Jane fazem um pacto com Mephisto, para salvar a vida da tia May, e o casamento deles deixa de existir."),
        r("\\bmorte do capitao america\\b|\\bquem matou (o )?capitao america\\b",
            "Em Captain America número 25, de 2007, depois de Guerra Civil, o Capitão América é assassinado, e o Bucky assume o escudo por um tempo."),
        r("\\b(invasao secreta|secret invasion)\\b",
            "Invasão Secreta, de 2008, escrita por Brian Michael Bendis, mostra os Skrulls infiltrados entre os heróis da Terra."),
        r("\\b(marvel zombies|zumbis marvel)\\b",
            "Marvel Zombies, de 2005, mostra um universo onde os heróis da Marvel viraram zumbis e devoram a vida."),
        r("\\b(vingadores desunidos|avengers disassembled)\\b",
            "Vingadores Desunidos, de 2004, é a saga em que a Feiticeira Escarlate perde o controle e destrói os Vingadores, o que levou depois a Dinastia M."),
        r("\\bdemolidor (renascido|born again)\\b|\\bborn again demolidor\\b",
            "Demolidor: Renascido, de Frank Miller e David Mazzucchelli, de 1986, mostra o Rei do Crime destruindo a vida de Matt Murdock. É uma das melhores histórias do herói."),
        r("\\bdemolidor o homem sem medo\\b",
            "Demolidor: O Homem sem Medo, de Frank Miller e John Romita Jr., de 1993, conta a origem do herói e do seu treino."),

        // ---- clássicos da DC e de outras editoras ----
        r("\\bwatchmen\\b",
            "Watchmen, de Alan Moore e Dave Gibbons, 1986 e 1987, é uma série da DC que questiona os super-heróis. Foi a única HQ a entrar na lista de melhores romances da revista Time."),
        r("\\b(cavaleiro das trevas|dark knight returns)\\b",
            "O Cavaleiro das Trevas, de Frank Miller, 1986, mostra um Batman velho que volta à ativa em Gotham. Mudou o tom dos quadrinhos de super-heróis."),
        r("\\bbatman ano um\\b|\\bbatman year one\\b",
            "Batman: Ano Um, de Frank Miller e David Mazzucchelli, de 1987, conta o primeiro ano de Bruce Wayne como Batman, ao lado do tenente Jim Gordon."),
        r("\\b(v de vinganca|v for vendetta)\\b",
            "V de Vingança, de Alan Moore e David Lloyd, é uma HQ sobre um anarquista de máscara que enfrenta um governo totalitário na Inglaterra do futuro."),
        r("\\bsandman\\b(?!.*\\b(marvel|homem aranha|areia|marko)\\b)|\\bneil gaiman\\b",
            "Sandman, de Neil Gaiman, publicada pela DC de 1989 a 1996, segue Morpheus, o Senhor dos Sonhos. É uma das HQs mais premiadas do mundo."),
        r("\\b(crise nas infinitas terras|crisis on infinite earths)\\b",
            "Crise nas Infinitas Terras, de 1985 e 1986, é a saga da DC que reuniu os universos paralelos em um só. Nela morreram o Flash Barry Allen e a Supergirl."),
        r("\\b(morte do superman|death of superman|doomsday dc)\\b",
            "A Morte do Superman, de 1992, em Superman número 75, mostra o herói morrendo ao enfrentar o Apocalipse, também chamado Doomsday. Ele voltou meses depois."),
        r("\\bmaus\\b.*\\b(hq|quadrinho|spiegelman|livro)\\b|\\bart spiegelman\\b",
            "Maus, de Art Spiegelman, é uma graphic novel sobre o Holocausto, em que judeus são ratos e nazistas, gatos. Ganhou o Prêmio Pulitzer de 1992."),
        r("\\b(will eisner|um contrato com deus)\\b",
            "Will Eisner foi um mestre dos quadrinhos, criador do The Spirit e autor de Um Contrato com Deus, de 1978, que popularizou o termo graphic novel."),
        r("\\b(quem foi|quem e) (o )?jack kirby\\b|\\bjack kirby\\b",
            "Jack Kirby, o Rei dos Quadrinhos, criou ou ajudou a criar o Capitão América, o Quarteto Fantástico, o Hulk, o Thor e os X-Men, ao lado de Stan Lee e outros."),
        r("\\b(quem foi|quem e) (o )?steve ditko\\b|\\bsteve ditko\\b",
            "Steve Ditko foi o artista que criou o Homem-Aranha e o Doutor Estranho com Stan Lee."),
        r("\\b(quem e|quem foi) (o )?frank miller\\b|\\bfrank miller\\b",
            "Frank Miller é o autor de O Cavaleiro das Trevas, Batman: Ano Um e Demolidor: Renascido, e criador de 300 e Sin City."),
        r("\\b(quem e|quem foi) (o )?alan moore\\b|\\balan moore\\b",
            "Alan Moore é um escritor inglês, autor de Watchmen, V de Vingança e A Piada Mortal."),
        r("\\b(quem e|quem foi) (o )?(todd mcfarlane)\\b|\\btodd mcfarlane\\b",
            "Todd McFarlane é o criador do Spawn e cofundador da Image Comics. Antes, desenhou Homem-Aranha e cocriou o Venom."),

        // ---- Turma da Mônica ----
        r("\\b(quem criou|criador (da|de)) (a )?(turma da )?monica\\b|\\bmauricio de sousa\\b",
            "A Turma da Mônica foi criada por Mauricio de Sousa. A Mônica estreou em tirinhas de jornal, em 1963, e a primeira revista da turma saiu em 1970. O nome e a personalidade vieram da filha dele, Mônica."),
        r("\\b(quem sao|personagens da) (os )?(turma da monica)\\b|\\bpersonagens da turma da monica\\b",
            "Na Turma da Mônica estão a Mônica, o Cebolinha, o Cascão, a Magali, o Chico Bento, o Penadinho, o Horácio, o Bidu e o Franjinha, entre outros."),

        // ---- por onde começar ----
        r("\\b(por onde|como) (comecar|comeco|devo comecar) (a )?(ler|lendo) (hq|hqs|quadrinhos|marvel|dc)\\b|\\b(melhores|boas) (hqs|quadrinhos)\\b|\\bindica\\w* (uma )?(hq|hqs|quadrinho)\\b",
            "Para começar nos quadrinhos, vale ler: Watchmen, O Cavaleiro das Trevas, Maus, Sandman, A Manopla do Infinito, Guerra Civil, Demolidor: Renascido e Ms. Marvel, de Kamala Khan. Se curtir mangá, tente Dragon Ball, Naruto ou One Piece. Pergunte sobre qualquer um deles.")
    )
}
