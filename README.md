# Nova — assistente de voz para Android

Você fala, a Nova entende, **executa no celular** e **responde por voz**.
Tudo em português do Brasil.

> Este projeto foi escrito sem poder compilar no ambiente onde foi criado
> (sem Android SDK). Se o Android Studio mostrar algum erro ao compilar,
> é só copiar a mensagem e pedir a correção.

## Como instalar no seu celular

1. Instale o **Android Studio** (versão Koala ou mais nova) no computador.
2. Abra a pasta `Nova` (File > Open) e espere o Gradle sincronizar.
   Se ele pedir para instalar o SDK 34, aceite.
3. No celular: Configurações > Sobre o telefone > toque 7 vezes em "Número da versão"
   para liberar as opções de desenvolvedor, depois ative a **Depuração USB**.
4. Conecte o celular por USB, escolha ele na barra de cima do Android Studio e clique em **Run**.

## Sem instalar o Android Studio (compilando online, de graça)

1. Crie uma conta em github.com e um repositório novo (pode ser privado).
2. Envie todo o conteúdo da pasta `Nova` para ele (Add file > Upload files),
   incluindo a pasta `.github`, que é ela que manda o GitHub compilar.
3. Aba **Actions** > **Build APK** > **Run workflow**. Leva uns 5 minutos.
4. Quando ficar verde, abra a execução e baixe **nova-apk** em Artifacts.
   Dentro vem o `app-debug.apk`.
5. Passe o APK para o celular, toque nele e permita "instalar apps desconhecidos".

Se a execução ficar vermelha, copie o erro e peça a correção.

## Primeiro uso

- Aceite as permissões: microfone, contatos e telefone.
- Toque no círculo e fale. Exemplos:
  - "abrir WhatsApp", "abrir YouTube"
  - "ligar para Maria", "ligar para 11 99999 8888"
  - "mandar mensagem para João dizendo estou chegando"
  - "alarme para as 7 e meia", "timer de 10 minutos"
  - "rota para a Avenida Paulista", "onde fica o Mercado Municipal"
  - "tocar Legião Urbana", "pesquisar receita de bolo"
  - "ligar lanterna", "aumentar volume", "que horas são", "quanto de bateria"
  - "o que você faz?" (ela lista os comandos)
- **Modo contínuo**: fica ouvindo de novo depois de cada resposta (só com o app aberto).

## Para a Nova mexer na tela (clicar, rolar, voltar, digitar, ler)

1. Toque em **Ajustes > Ativar controle do celular** e ative a **Nova** em Acessibilidade.
2. No Android 13 ou mais novo, como o app foi instalado por fora da loja, o botão pode vir
   bloqueado. Vá em Configurações > Apps > Nova > menu de três pontinhos >
   **Permitir configurações restritas** e tente de novo.
3. Comandos: "voltar", "tela inicial", "apps recentes", "abrir notificações", "tirar print",
   "rolar para baixo", "subir", "clicar em Enviar", "digitar olá tudo bem", "ler a tela".

## Conversar sem chave da API (IA do próprio celular)

Se você **não** colocar a chave nos Ajustes, a Nova tenta conversar com o **Gemini Nano**, a IA que já vem
em alguns celulares (pelo app AICore do Google). Funciona sem internet e sem custo.

- Só funciona em **celulares compatíveis** (modelos recentes, como linhas Pixel e Galaxy topo de linha) e com
  o bootloader bloqueado. No resto, ela avisa que o celular não tem a IA e os comandos seguem funcionando.
- Na primeira vez o celular pode baixar o modelo (precisa de internet e espaço).
- O modelo é pequeno: serve para conversa simples. **Não pesquisa na internet nem programa**; para isso
  ainda é preciso a chave.
- Se você colocar a chave, a Nova passa a usar a Claude, que é muito mais capaz.

### Cérebro próprio da Nova (funciona em qualquer celular, sem internet)

A Nova tem um cérebro próprio, feito para ela, que roda dentro do app. Não usa internet, chave nem terceiros.
Não é uma IA que "pensa": ela reconhece o assunto e responde com o que sabe. Ela sabe:

- conversar (cumprimentos, como você está, quem é ela, apoio quando você está triste ou ansioso);
- piadas, charadas (com resposta), curiosidades, trava-línguas, histórias curtas, frases de motivação, dicas;
- contas ("quanto é 15 vezes 4", "20 por cento de 150", "raiz quadrada de 144"), tabuada, dado, cara ou coroa, sorteio;
- conversões (km, metros, quilos, litros, horas, graus Celsius e Fahrenheit);
- capitais do Brasil e do mundo, tradução de palavras comuns para inglês e espanhol;
- receitas simples, ciência, história, geografia, tecnologia e dicas do dia a dia.

**Marvel:** a Nova sabe cerca de 130 personagens (Eternos, Wakanda, Asgard, Guardiões, X-Men, vilões e mais) (ator, poderes, identidade, estreia nos quadrinhos, grupo) e os 37 filmes do MCU
(ano, diretor, vilão, resumo, fase), além de séries, Joias do Infinito, lugares (Knowhere, Sakaar, Kamar-Taj...), sagas dos quadrinhos, organizações (TVA, Dez Anéis...), quiz ("quiz da Marvel") e curiosidades.
Exemplos: "quem interpreta o Thor", "poderes da Feiticeira Escarlate", "quem dirigiu Guerra Infinita", "filmes da fase 3".

**Pesquisa e estudo (um "mini ChatGPT" sem chave):** quando a Nova não sabe uma pergunta, ela pesquisa de verdade: busca vários
artigos da Wikipédia (e o DuckDuckGo se precisar), lê o texto, escolhe as frases que respondem à pergunta e guarda tudo numa base de
conhecimento no próprio celular (até ~3 MB). Na próxima vez ela responde pelo que guardou, até sem internet. Diga "aprenda sobre
buracos negros" ou "estude os assuntos: dinossauros, Roma, vulcões" para ela estudar de propósito, "o que você aprendeu na internet"
para ver quantos trechos tem guardados, e "esqueça o que você aprendeu da internet" para apagar.
Importante: isso não é uma rede neural como o ChatGPT. Ela acha e junta frases de fontes reais, não inventa texto novo.
Para conversa livre de verdade, use a chave da Claude.

**Personalidade e humor (fase 1, básica):** a Nova tem um humor simulado que muda com as conversas: alegria, curiosidade, calma,
energia (depende da hora) e vínculo. Elogios deixam ela mais animada, ofensas pesam, e quando você some por dias ela diz que sentiu
saudade. O humor aparece embaixo do nome e dá um toque no jeito de responder. Pergunte "como você está?", "qual sua personalidade?"
ou "você tem sentimentos?". Ela responde com honestidade: é uma IA, o humor é simulado. Nas próximas versões a personalidade ganha
mais camadas.

**Pesquisar dentro dos apps escolhidos:** diga "pesquise gatos no app Wikipédia". Nos apps que você marcou em Ajustes, a Nova abre
o app, toca no ícone de busca, escreve o termo no campo de busca (nunca em senha), envia, lê os resultados e guarda na base de conhecimento.
Só funciona nos apps liberados e fora da lista bloqueada.

**Interface:** fundo em degradê, balões de conversa, botões arredondados e um campo para escrever quando não dá para falar.

**Explorar apps para aprender:** em Ajustes, toque em "Apps para a Nova explorar" e marque os apps que ela pode ler (jornais, Wikipédia,
receitas, jogos...). Depois diga "explorar os apps selecionados" ou "explore o app Wikipédia". A Nova abre o app, lê o que aparece,
rola a tela umas 10 vezes e guarda o texto na base de conhecimento do celular. Ao explorar, ela só lê e rola. Só na pesquisa dentro do app ela toca no botão de busca e escreve o termo. Ela não compra,
não curte e não envia nada. Campos de senha são ignorados. Bancos, mensagens, e-mail, senhas, galeria e ajustes ficam bloqueados e nem
aparecem na lista. Precisa do controle do celular (acessibilidade) ligado e da tela desbloqueada. "Parar de explorar" cancela.

**Vincular dois celulares (um controla o outro):** em Ajustes, toque em Vincular celulares. No celular que será controlado,
escolha "Este celular será controlado": aparece um código secreto de 20 letras e números. No outro, escolha "Controlar outro celular"
e digite o código. Depois, por voz ou pelo botão: "no outro celular, abrir o YouTube", "achar o outro celular" (toca um alarme),
"ver a tela do outro celular" (lê o texto) ou "no outro celular, que horas são". Não precisa de chave de API.
As mensagens passam pelo serviço público ntfy.sh, sempre criptografadas (AES-256) com uma chave tirada do código: sem o código
ninguém lê nem manda comandos. Ligações, mensagens, pagamentos e apagar coisas nunca são feitos de longe. O celular controlado mostra
sempre uma notificação, com o botão Desvincular. Limites: os dois precisam de internet, o celular controlado precisa estar com a
Nova aberta ao menos uma vez depois de reiniciar, e abrir apps de longe funciona melhor com a bolha (sobrepor a outros apps) ligada.
É de um sentido só: quem tem o código de controle manda; para os dois se controlarem, faça dois vínculos.

**Conversa e aprendizado:** a Nova lembra do assunto por uns 10 minutos. Depois de "quem foi Santos Dumont", dá para dizer
"fale mais", "onde ele nasceu?", "e o Einstein?" ou "o que eu perguntei antes?". Ela também compara ("diferença entre gato e cachorro")
e responde "como funciona", "para que serve", "quem inventou", "por que". Tudo que ela busca na internet (Wikipédia, e DuckDuckGo se
a Wikipédia não tiver) fica guardado no celular e depois responde até sem internet. Diga "aprenda sobre buracos negros" para ensinar de
propósito, "o que você aprendeu na internet" para ver a lista e "esqueça o que você aprendeu da internet" para apagar.
Ela não lê o Google em si. "Pesquise X" continua abrindo o Google no navegador.

**HQs (quadrinhos):** além do cinema, a Nova conhece os quadrinhos: criadores e primeira aparição dos heróis (Marvel e DC),
sagas famosas (Morte da Gwen Stacy, Um Dia a Mais, Crise nas Infinitas Terras, Watchmen, Cavaleiro das Trevas, Sandman...),
as eras dos quadrinhos, Terra-616 e Universo Ultimate, Image Comics, mangás, Turma da Mônica e indicações do que ler.
Exemplos: "quem criou o Homem-Aranha", "o que é Watchmen", "o que é a Terra 616", "por onde começo a ler HQ".

**Enviar foto:** na tela principal, toque em **Foto**, escolha uma imagem da galeria e a Nova analisa.
Sem chave, o celular reconhece objetos e lê o texto da foto (por exemplo, o título de uma capa de HQ), responde sobre Marvel se reconhecer,
ou procura na Wikipédia. Com chave da Claude, a foto é enviada à Claude, que descreve e explica. Ela não identifica pessoas pelo rosto.

**Internet sem chave:** quando o cérebro não sabe, a Nova consulta fontes públicas gratuitas:

- **Wikipédia** para "o que é...", "quem foi...", "pesquise sobre...", "me fale sobre...";
- **Open-Meteo** para "previsão do tempo em Recife", "vai chover hoje?" (diga "eu moro em ..." para ela guardar sua cidade).

Só o assunto da busca ou a cidade é enviado. A Nova avisa na primeira vez e dá para desligar em
**Ajustes > "Sem chave: buscar na Wikipédia e previsão do tempo"**. Sem internet, ela avisa que não conseguiu.
Ela também tem quiz ("me faça uma pergunta"), símbolos químicos, números romanos e signos.

**Treinando a Nova:** ela aprende o que você ensinar e guarda no celular.

- "Quando eu disser bom dia amigo, responda oi chefe."
- "Aprenda que meu cachorro é o Rex." (depois: "quem é meu cachorro?")
- "Meu nome é Ana" (ela lembra), "o que você aprendeu?", "esqueça tudo que eu ensinei".

Quando não sabe, ela diz que não sabe. Para conversa livre de verdade e pesquisa na web, use a chave da Claude.

**Programar sem chave:** peça "criar um app de cronômetro" (ou calculadora, jogo da velha, timer, lista de tarefas,
lista de compras, contador, sorteador, jogo da memória, pedra papel e tesoura, adivinhe o número, IMC, gerador de senha,
jogo da cobrinha, bloco de notas, desenho, conversor, relógio, lanterna ou tabuada). A Nova monta o app pronto no celular,
mostra o código e dá para transformar em mini app. Ideias diferentes dessas precisam da chave da Claude.
Ainda existe, desligada, a opção em Ajustes de perguntar a uma **IA gratuita de terceiros** quando ela não souber
(limite de uma pergunta a cada ~30 s; suas perguntas vão para esse serviço).

## Bolha sobre outros apps

Em **Ajustes > Ligar bolha sobre outros apps**, a Nova vira uma bolha flutuante que fica por cima dos outros apps.

1. Na primeira vez, o Android abre a tela de **Exibir sobre outros apps**. Ative para a Nova e volte.
2. Conceda o microfone (e as notificações, se pedir) e toque em ligar de novo.
3. **Toque** na bolha para falar, **arraste** para mover e **segure** por quase um segundo para fechar.
   Também dá para dizer "fechar a bolha" ou tocar em Fechar na notificação.
4. Ela aceita os mesmos comandos e perguntas do app. Para programar, abra o app principal.

Se o celular pedir, deixe a Nova fora da economia de bateria para a bolha não ser fechada pelo sistema.
A bolha só ouve quando você toca nela.

### Ler e observar a tela

- **"Leia a tela"** ou **"o que está escrito na tela"**: a Nova lê em voz alta o texto que aparece (reconhecimento de texto do celular).
- **"Observe a tela"** (ou "observe a tela e explique"): por até 5 minutos ela olha a tela a cada ~6 segundos e avisa quando o assunto
  principal muda ("Agora vejo: cachorro"). Diga **"parar de observar"** para encerrar. Não é tempo real de verdade: é uma olhada a cada poucos segundos, para poupar bateria. Só reconhece objetos e cenas, não pessoas.

### "O que é isso?" na tela

Com a bolha ligada e o controle do celular (acessibilidade) ativo, toque na bolha, em qualquer app, e pergunte:
"o que é isso", "o que é isso na tela", "pesquise isso", "me explica isso".

- A Nova tira uma captura da tela (a bolha some por um instante para não sair na imagem).
- **Sem chave:** o próprio celular reconhece objetos na imagem (bicho, comida, planta, lugar...), a Nova pesquisa o
  resultado na Wikipédia e, se não achar, abre a pesquisa na internet. Se a tela só tem texto, ela usa o texto.
  Ela não identifica pessoas.
- **Com chave da Claude:** a captura é enviada à Claude, que descreve e explica o que vê, pesquisando na web se precisar.
- **Privacidade:** a captura fica só no celular, a não ser que você tenha a chave da Claude, e aí ela é enviada à Anthropic.
  Sem chave, só o nome do objeto ou o texto pesquisado sai do celular. Apps que bloqueiam capturas (bancos, por exemplo) não aparecem.
- Depois de atualizar o app, desligue e ligue de novo a acessibilidade da Nova, para liberar a captura de tela.

## Nome e personalidade

Em **Ajustes** você troca o **nome** da assistente e escreve uma **personalidade**
(ex.: "você é um chef italiano animado e fala com carinho"). O nome vale também para chamá-la
("Ei, <nome>") e a personalidade vale para as conversas e para quando ela pesquisa na internet.

## Internet

- **Pesquisa na internet** (Ajustes > "Pesquisar na internet quando precisar", ligado por padrão): para
  notícias, preços, placares e clima, a Claude pesquisa na web sozinha e responde por voz.
  Usa a ferramenta de busca da API da Anthropic, que tem custo à parte por pesquisa e precisa estar liberada
  na sua conta da API (em console.anthropic.com). Se não estiver liberada, a Nova conversa normalmente, sem pesquisar.
- **Abrir sites**: "abrir g1.com.br", "ir para wikipedia.org" abre o site no navegador do celular.
- Ela **não navega sozinha** clicando em páginas nem lê o conteúdo de um site aberto no navegador.

## Programar e transformar em app (precisa da chave da API)

- Diga: "criar um app de calculadora", "fazer um jogo da velha", "programar um cronômetro".
- A Nova escreve o código com a Claude e mostra na tela, com os botões **Copiar**, **Compartilhar**
  e, quando o código é uma página HTML, **Transformar em app**.
- **Transformar em app** salva um **mini app** dentro da Nova e abre em tela cheia.
  Diga "meus apps" para ouvir a lista e "abrir" + o nome para abrir de novo.
- Mini apps são páginas HTML que rodam dentro da Nova. Eles não viram um ícone separado na tela
  inicial do Android nem um arquivo APK.
- Cuidado: o código vem de uma IA e roda no seu celular. Abra só o que você pediu e leia antes
  de colar dados pessoais nele.

## Bluetooth

- "quais dispositivos Bluetooth estão conectados" (fones, caixas, carro) e "dispositivos pareados".
- Música em qualquer aparelho Bluetooth ou no próprio celular: "pausar", "continuar", "próxima música",
  "música anterior".
- "conectar no fone": abre a tela do Bluetooth. O Android não deixa apps conectarem ou desconectarem
  fones sozinhos, só você toca no aparelho.
- Os mini apps enxergam o objeto `NovaBT` e por isso conseguem listar aparelhos e controlar a música:
  `NovaBT.paired()`, `NovaBT.connected()`, `NovaBT.refresh()` (chama `window.onNovaBluetooth()`),
  `NovaBT.media("play" | "pause" | "next" | "prev")` e `NovaBT.hasPermission()`.
  Peça, por exemplo: "criar um app que mostra os aparelhos Bluetooth conectados e tem botões de música".
- Não dá para falar com aparelhos Bluetooth específicos (lâmpadas, ESP32, sensores). Isso precisa de código
  feito para cada aparelho, e esta versão não faz isso.
- A permissão de Bluetooth aparece na primeira vez (Android 12 ou mais novo).

## Conversa livre com a Claude (opcional)

Tudo que **não** for comando do celular vai para a Claude responder por voz.
Para isso, crie uma chave de API em console.anthropic.com e cole em **Ajustes**.
Sem a chave, os comandos continuam funcionando normalmente.

## Limites (do Android, não do app)

- Ligar/desligar Wi-Fi e Bluetooth direto: apps não podem. A Nova abre o painel certo.
- A escuta fica ativa só com o app aberto. Não há palavra de ativação com a tela apagada.
- O WhatsApp abre com a mensagem pronta; você toca em enviar. Em Ajustes dá para ligar o
  envio automático (usa a acessibilidade). Deixe desligado se não quiser risco de mandar
  mensagem para a pessoa errada por erro de reconhecimento de voz.
- iPhone não é suportado.

## Privacidade

- O reconhecimento de voz usa o serviço de voz do Android/Google do seu aparelho.
- Comandos do celular são executados no aparelho e não vão para a Claude.
- Só o texto das conversas livres e dos pedidos de programação vai para a API da Anthropic, e só se você colocar a chave.
- A lista de aparelhos Bluetooth fica no celular e só chega aos mini apps que você abrir.
- A chave fica salva no aparelho, em armazenamento privado do app, sem criptografia extra.
- "Ler a tela" só fala em voz alta o que está visível (ignora campos de senha) e não envia nada.

## Estrutura

- `MainActivity.kt` — tela, microfone e fluxo ouvir/pensar/falar
- `CommandProcessor.kt` — entende os comandos em português e executa
- `NovaAccessibilityService.kt` — toques, rolagem, digitação e leitura de tela
- `ClaudeClient.kt` — conversa livre e programação com a Claude
- `BluetoothHelper.kt` — aparelhos Bluetooth e controle de música
- `MiniApps.kt` e `MiniAppActivity.kt` — mini apps criados pela Nova
- `Speaker.kt` — voz (texto para fala)
- `OrbView.kt` — o círculo animado

O ícone do app foi feito a partir da imagem que você enviou (`icon-512.png` é a versão grande).

## Emoções complexas (v2.4, fase 2)
13 emoções simuladas com intensidade (alegria, empolgação, curiosidade, calma, carinho, gratidão, orgulho, surpresa, saudade, tristeza, ansiedade, frustração, tédio), que se misturam (dominante + secundária), 5 traços de personalidade (extroversão, humor, formalidade, empatia, curiosidade) e lembranças de momentos marcantes.
Controle total do usuário: Ajustes → "Sentimentos da Nova" (liga/desliga tudo, liga/desliga cada emoção, desliga as negativas, sliders de valor e personalidade, restaurar padrão) ou por voz: "desligue seus sentimentos", "fique mais alegre", "seja mais formal", "sem emoções negativas", "detalhe seus sentimentos", "momentos marcantes".
Emoções negativas são sempre leves (teto 60%). Mensagens de crise (CVV 188) nunca recebem enfeite emocional. Tudo é simulado e a Nova diz isso.

## Programar sem chave, bem mais forte (v2.5)
- 16 novos mini apps prontos (2048, forca, campo minado, pegue as estrelas, bingo, pomodoro, gastos, flashcards, diário, juros, times, idade, letreiro LED, desconto, ideias, parabéns).
- Montador genérico: "criar um app de X" (lista com anotações, salva no aparelho) e "criar um jogo de X" (jogo de toques com emoji do tema), para qualquer tema.
- Funções prontas em Python, JavaScript e Kotlin (fatorial, fibonacci, primo, palíndromo, ordenação, busca binária e mais).
- Imagens por IA gratuita (precisa de internet) com arte offline de reserva, como antes.

## Barra de digitar (v2.6)
Na tela do app já havia o campo "Escreva para a Nova…". Agora a bolha sobre outros apps também tem um botão ⌨ que abre uma barra de digitar na parte de baixo da tela, para mandar comandos e perguntas sem falar.

## Sprites e diversão (v2.7)
- **Aparência da Nova** (Ajustes): a bola continua como padrão. Dá para trocar por 5 personagens originais (Gosminha, Robozinho, Gatinho, Fantasminha, Alienzinho), desenhados por código, que mudam de rosto conforme a emoção, ouvindo, pensando e falando.
- **Meus sprites:** editor de pixels 24x24 com um desenho para cada situação (13: normal, feliz, empolgada, triste, curiosa, com sono, surpresa, pensando, ouvindo, carinho, frustrada, fala aberta e fala fechada), com base do personagem, borracha e importação de imagem da galeria.
- Comandos de voz: "troque para o robô", "volte para a bola", "use meus sprites".
- **NovaFun:** ~110 respostas sobre jogos, filmes, séries, animes, música, esportes, brincadeiras, festas, hobbies e curiosidades.

## Nova Cérebro (segundo app, v2.8)
- **Módulo `brain`** (`com.nova.cerebro`): app separado que estuda a Wikipédia em português (lista pronta, assunto escolhido ou "estudar sozinho", seguindo links), explora apps escolhidos (só lê e rola, via acessibilidade própria, sem clicar nem digitar, bloqueando bancos, mensagens, e-mail, galeria etc.) e guarda tudo num banco com busca (FTS), com limite de tamanho (50 MB a 1 GB).
- **Rede neural:** modelo de embeddings de palavras (skip-gram com amostragem negativa, 48 dimensões) treinado no próprio celular com os textos guardados. Refina a busca por sentido. É uma rede pequena, não um modelo de linguagem.
- **Ligação:** a Nova consulta o Cérebro por um ContentProvider protegido por permissão de assinatura (só apps com a mesma chave leem). Comandos: "como está seu cérebro", "abra o cérebro".
- **Assinatura:** os dois apps são assinados com `nova-debug.keystore` (chave de debug pública no repositório, uso pessoal). Isso também permite atualizar o app sem desinstalar.
- O workflow gera dois artefatos: `nova-apk` e `cerebro-apk`.

## Conexão entre Nova e Cérebro (Nova 2.9, Cérebro 1.1)
- A ordem de instalação não importa mais.
- O Cérebro mostra no topo se a Nova está conectada, com a versão dela, e tem o botão "Abrir a Nova".
- Se o celular recusar a instalação ("app não instalado"), desinstale a versão antiga (anterior à 2.8) e instale de novo. Isso apaga os dados do app antigo.

## Cérebro 1.2: estuda só o que você manda
- "Estudar este assunto" agora estuda apenas aquele assunto. Não mexe mais na fila antiga (lista pronta ou links de antes), que era o que fazia ele estudar coisas aleatórias.
- Nada começa sozinho: ele só estuda quando você toca num botão.
- A opção de links ficou limitada a 8 links do assunto escolhido, e vem desligada.

## Cérebro 1.3: estudar a fila
- Novo botão **Estudar a fila que está parada**: estuda os assuntos de "Na fila" um por um, até acabar ou você tocar em Parar. Nada na fila anda sem você tocar nele.
- Os links dos artigos não entram mais na fila (só o botão de "ler até 8 links" do assunto escolhido, quando ligado).
- Enquanto estuda, o app mantém o processador ligado com a tela apagada, para o sistema não pausar o estudo.

## Cérebro 1.4: palavras selecionadas
- Campo **Palavras selecionadas** (separe por vírgula) e botão **Estudar só estas palavras até parar**: ele busca na Wikipédia os artigos mais relevantes de cada palavra, alternando entre elas, e continua até você tocar em **Parar**. Não usa a fila e não segue links.
- Só para sozinho se acabarem os artigos de todas as palavras, ou se chegar no limite de tamanho.

## Cérebro 1.5: vídeos e se adaptar
- **Aprender com vídeos do YouTube (essas palavras):** para cada palavra escolhida ele busca no YouTube, abre um vídeo novo por vez, tira 3 capturas da área do vídeo (reconhece objetos e texto na imagem, no celular), lê título e descrição e abre a transcrição, se houver. Até 30 vídeos por palavra por vez. Ele **não ouve** o vídeo e os objetos vêm em inglês. Só toca no vídeo, em "mais" e em "transcrição", dentro do YouTube. Precisa de Android 11+, acessibilidade do Cérebro religada depois de atualizar, YouTube instalado e tela desbloqueada.
- **Se adaptar:** perguntas da Nova que o Cérebro não soube bem ficam guardadas (só no celular, dá para desligar). O botão **Estudar o que a Nova não soube** estuda 2 artigos da Wikipédia por pergunta. Nada é estudado sozinho.

## Cérebro 1.6: 4 lugares ao mesmo tempo
- Botão **Pesquisar nos 4 lugares ao mesmo tempo**: para as palavras selecionadas, roda juntos (um em cada thread) Wikipédia, Wikilivros e Wikiversidade, DuckDuckGo e vídeos do YouTube. A tela mostra uma linha por lugar. A rede neural treina uma vez, no fim.
- DuckDuckGo usa a resposta instantânea (resumo e assuntos relacionados), então traz pouco texto por busca: ele faz 7 buscas por palavra.
- O YouTube usa a tela, então a tela fica ligada e o celular não deve ser usado. Se a acessibilidade estiver desligada, os outros 3 lugares continuam e o YouTube avisa.
- Um único botão **Parar** interrompe os 4.

## Cérebro 1.7: treino sem parar ou com timer
- Campo **Minutos de treino** (vazio = sem parar) e botão **Treinar a rede neural**. O treino roda em ciclos de até 4 minutos e salva no fim de cada um. Parar no meio não perde o que já aprendeu.
- Antes, cada treino recomeçava do zero e parava sozinho. Agora ele **continua do modelo salvo** (palavras já conhecidas mantêm o que aprenderam), com outros textos sorteados a cada ciclo. Os treinos automáticos depois de estudar também continuam do modelo.
- Limites: a rede é pequena (48 números por palavra), então depois de um tempo o ganho diminui. Cada ciclo usa até 40 mil trechos sorteados. Sem parar gasta bateria; o Android pode encerrar o app depois de muitas horas.

## Cérebro 1.8: tempo do treino com unidades
- O campo de tempo do treino aceita `90` (minutos), `2h`, `1h30`, `1 dia`, `1d 6h`, `2 horas e 30 minutos`. Vazio = sem parar. Máximo: 67000 horas.
- Botão **Deixar o Cérebro fora da economia de bateria** (abre a tela do Android). Para treinos longos, deixe o celular carregando.

## Cérebro 1.9: rede neural mais complexa
- **Embeddings maiores:** 96 números por palavra (antes 48) e vocabulário de até 40 mil palavras (antes 25 mil). Quem tinha um modelo da versão anterior continua buscando com ele até o próximo treino; o primeiro treino novo recomeça do zero (tamanho diferente).
- **Camada extra (encoder):** uma segunda rede, com camada escondida de 128 neurônios, aprende a aproximar título/pergunta do trecho certo e trecho do trecho seguinte (perda contrastiva InfoNCE). Começa idêntica aos embeddings e continua de onde parou a cada treino.
- **Teste interno:** depois de treinar, o Cérebro separa pares que a camada extra não viu e mede quantas vezes o trecho certo fica entre os 5 melhores, com e sem a camada. Ela só é usada na busca se melhorar. O resultado aparece na tela principal. É um teste aproximado: os pares são sorteados de novo a cada treino.
- O treino usa mais memória; o app pede o limite maior de memória ao Android (largeHeap).

## Cérebro 1.10: ver melhor vídeos e informações
- **Vídeos:** 6 capturas por vídeo (antes 3), a cada 10 s, sem analisar de novo cena parada; objetos reconhecidos em português (lista de ~200 nomes, o resto fica em inglês); toca em "Pular anúncio" quando o vídeo começa com anúncio (um clique a mais no YouTube, além de vídeo, "mais" e "transcrição"); lê a transcrição por até 90 s (antes 12 rolagens); guarda título, duração, canal e visualizações da lista.
- **Wikipédia e irmãs:** o título da seção vira o começo do trecho ("História: ..."), "Referências", "Ligações externas" e similares são ignorados, e a descrição curta do Wikidata abre o artigo ("X (descrição curta): ..."). Novas fontes no modo 4 lugares: Wikinotícias e definição exata no Wikcionário.
- Os artigos já guardados continuam como estavam; só os novos entram no formato novo.

## Cérebro 1.11: abas por tema
- A tela agora tem abas: **Geral** (tudo o que já existia), **Ciências**, **Anime** e **Diversão**. O progresso do estudo aparece no topo em todas.
- Cada tema tem a sua lista de palavras (salva), um botão **Escolher sugestões** (24 por tema), e os botões **Pesquisar nos 4 lugares**, **Só Wikipédia** e **Só vídeos do YouTube**, que usam os mesmos modos de estudo de antes.
- Os temas não separam o banco: tudo vai para o mesmo lugar, que a Nova consulta.

## Cérebro 1.12: aba Treino e Modo Jarvis
- Nova aba **Treino**. O treino da rede neural (campo de tempo, botão e economia de bateria) saiu da aba Geral e veio para cá, junto com o resumo da rede.
- **Modo Jarvis:** repete rodadas de 20 min estudando as palavras dos temas marcados nos 4 lugares e 10 min treinando a rede neural, até acabar o tempo total (vazio = sem parar) ou tocar em Parar. Só estuda as palavras dos temas marcados (e, se ligado, as da aba Geral). A tela fica ligada só na fase de estudo.
- Isso não transforma o Cérebro num assistente como o Jarvis do filme: a rede continua pequena e serve para achar o trecho certo.

## v2.9.1 (pronta, ainda não lançada)
Cadeia de resposta com o Cérebro: a Nova responde sozinha, depois consulta o Nova Cérebro, e se ele não souber ele mesmo pesquisa na Wikipédia, estuda o que achou (fica guardado) e responde. Só depois disso a Nova usa a internet dela, como antes. Cérebro v1.1.

### Secretária (parte da 2.9.1, ainda não lançada)
- **Lembretes e compromissos por voz ou digitando:** "me lembre de pagar a luz amanhã às 9", "marque dentista sexta às 14h", "me lembre de tomar remédio todo dia às 7 e meia", "me lembre daqui a 2 horas". Aviso por notificação com botões Feito e Adiar 10 min; voltam depois de reiniciar o celular.
- **Agenda:** "o que tenho hoje / amanhã / essa semana", "apague o lembrete do dentista". Compromissos também entram na agenda do celular (Google Agenda, se sincronizada) quando a permissão está liberada, e a agenda do celular entra no resumo.
- **Resumo diário:** "resumo diário às 8" (e "desligue o resumo diário").
- **WhatsApp:** "mande mensagem para a Maria amanhã às 8 dizendo bom dia" agenda o aviso; na hora, a notificação abre o WhatsApp com a mensagem pronta e você só toca em enviar (nunca envia sozinha). "Me avise no WhatsApp" + "meu número é ..." deixa um botão para mandar o lembrete para você mesmo.
- Tela: Ajustes, "Agenda e lembretes (secretária)".

## v3.0
Reúne a 2.9.1 (Cérebro que pesquisa quando não sabe) e a secretária, com **avisos da agenda do Google**: a Nova lê os compromissos da agenda do celular (a que o Google Agenda sincroniza, pela permissão de agenda do Android; não pede login nem chave) dos próximos 3 dias e avisa por notificação 15 minutos antes (mude com "avise 30 minutos antes dos compromissos"). Comandos: "conectar a agenda do Google", "desligue os avisos da agenda". Atualiza ao abrir o app, a cada ~3 horas e depois de reiniciar o celular. Nova 3.0 e Cérebro 1.1.

## v4.0 "Jarvis"
- **Bom dia / resumo do dia**: saudação, data, hora, agenda de hoje, bateria e clima (Open-Meteo, grátis, sem chave). Diga "minha cidade é ...".
- **Clima**: "previsão do tempo", "vai chover?".
- **Rotinas**: "crie a rotina manhã: resumo do dia, ligar lanterna" e depois "rotina manhã".
- **Memória pessoal**: "saiba que eu gosto de café", "o que você sabe sobre mim", "esqueça tudo sobre mim". Não guarda senhas, cartões nem documentos.
- **Calculadora e conversões**: "quanto é 15% de 230", "converta 10 km em milhas".
- **Timer e alarme**: "timer de 5 minutos", "alarme às 7".
- **Status do sistema** e **modo banco** (fecha a bolinha e desliga a acessibilidade para o banco abrir).

## v4.1 Casa e nuvem
- **Home Assistant**: "ligue a luz da sala", "desligue o ventilador", "feche a cortina", "ative a cena cinema", "como está a temperatura da sala", "meus aparelhos". Configure em "Casa e nuvem" (endereço + token).
- **Gatilhos na nuvem**: "dispare NOME" chama um link (IFTTT, Make, Zapier, webhook) que controla Alexa, Google Home, Tuya, e-mail, planilhas etc.
- Segurança: nunca destranca portas nem desarma alarmes; portões pedem "confirmo".

## v4.2 Impressora 3D e Roblox
- **Impressora 3D** (Klipper/Moonraker, Mainsail, Fluidd ou OctoPrint): status e tempo restante, pausar/retomar, cancelar e iniciar arquivo (com "confirmo"), pré-aquecer por filamento, esfriar, aviso quando terminar e dicas de problemas comuns.
- **Roblox**: scripts Luau prontos (obby, moedas, salvar progresso, clicker, rodadas, correr, inimigo, trampolim). Com chave da Claude, pedidos livres vão para a Claude. O Roblox Studio só existe para PC/Mac.

## v4.3 Roblox: projetos grandes
Com a chave da Claude nos Ajustes, pedidos de Roblox geram projetos completos em vários scripts (módulos, servidor, cliente, RemoteEvents, DataStore) com a árvore do Explorer e passos de teste, tudo numa tela com botão Copiar. Sem chave, vêm os 8 modelos prontos.

## v4.6 Roblox sem chave
Sem chave da Claude, pedidos grandes de Roblox vão para a IA gratuita de terceiros (Pollinations), com o mesmo roteiro de projeto em vários scripts. Qualidade menor, pode errar, e o pedido vai para esse serviço. Se falhar, voltam os modelos prontos.

## v4.7 Roblox Studio (PC)
Plugin `roblox-plugin/NovaImportador.lua`: no PC, cole o projeto copiado do Nova e ele cria os scripts nos lugares certos (com permissão do Studio e Ctrl+Z). No app: peça "plugin do Roblox Studio".

## v4.8 Ponte com o Roblox Studio e autoclicker
- **Ponte Roblox Studio**: o celular vira servidor na rede local (porta 8765, código de 6 dígitos). O plugin Nova Importador busca os projetos sozinho e também pode pedir jogos pelo PC.
- **Autoclicker e macros**: grava toques e deslizes, repete no intervalo escolhido, segura toques longos (Minecraft) e para pelo botão PARAR. Recusa Brawl Stars e apps sensíveis. Precisa ligar a acessibilidade de novo depois de atualizar, para liberar os gestos.

## v4.9 Bot de Minecraft e conversa melhor
- Pasta `minecraft-bot`: bot Mineflayer (Java Edition) que minera pelo comando "minere 67 diamantes", vindo da Nova ou do chat do jogo. Não testado.
- Conversa: a IA agora recebe a hora, seu nome, cidade e o que você mandou lembrar; respostas mais naturais e mais longas; memória maior. Esse contexto vai junto com a pergunta para a Claude ou para o serviço gratuito.

## v5.0 IA no celular, sem chave
O app aceita um modelo .task (Qwen 2.5 0,5B ou 1,5B, Apache 2.0) baixado do Hugging Face e roda a conversa dentro do aparelho (MediaPipe LLM Inference). Fica na cadeia de respostas antes da IA do Google e do serviço gratuito. Não testado em aparelho.

## v5.1 Conversa sem chave
Download do modelo dentro do app (com retomada), exemplos em português no prompt da IA local, comando "ligar a IA gratuita" e dica de como ligar quando a Nova não sabe responder.

## v5.2 Cérebro primeiro
Nas perguntas sobre o mundo, o Nova Cérebro é a primeira fonte consultada (resposta só se cobrir bem a pergunta). Se não souber, segue a cadeia normal e, mais adiante, o Cérebro pesquisa. Comandos: "ligar/desligar o cérebro primeiro".

## v5.3 Robustez
Relatório de problemas (travamentos e eventos, sem chaves), menu único de Recursos nos Ajustes, pedido para o Android não fechar a Nova, segredos criptografados no cofre do Android, botão nas configurações rápidas e abertura como assistente (ASSIST).

## v5.4 Testes automáticos
Testes JUnit dos analisadores (calculadora, conversões, datas da agenda). O resultado fica na branch `testlog`.

## v5.5 Mais assuntos e conversa que aprofunda
- `assets/topics_pt.txt`: cerca de 120 assuntos prontos (ciência, saúde e primeiros socorros, história do mundo e do Brasil, geografia, tecnologia e segurança, economia, cultura, esportes, filosofia, matemática, meio ambiente, animais), funcionando sem internet.
- Cada assunto tem um resumo e parágrafos de aprofundamento. Diga "mais", "conte mais" ou "aprofunde" para continuar.
- O "mais" também aprofunda respostas do Cérebro, da base estudada e da internet, mostrando o restante do texto em pedaços.
- Só responde quando a pergunta é mesmo sobre o assunto (a chave precisa cobrir mais da metade da pergunta), para não atrapalhar outras respostas.
- Testes: TopicsTest.

## v5.6 Ei Nova e memória que aprende sozinha
- **Ei Nova** (NovaHotword.kt): com a bolha ativa, a Nova escuta em ciclos curtos e acorda ao ouvir "ei Nova", "oi Nova", "ok Nova" ou "Nova" no começo da frase, e já executa o que vier depois. Liga e desliga em Recursos ou por voz: "ligar ei Nova" e "desligar ei Nova". Usa o reconhecedor do sistema, então gasta bateria, pode enviar áudio ao Google e pode dar um som curto a cada ciclo. Vem desligado.
- **Memória automática**: frases como "eu gosto de café", "meu time é o Flamengo", "eu moro em Recife" ou "eu tenho um cachorro chamado Rex" são anotadas no celular e entram nas conversas. Não guarda senhas nem documentos. Para apagar: "esqueça que café" ou "esqueça tudo sobre mim".
