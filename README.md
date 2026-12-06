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

### Celular sem a IA embutida (ex.: Moto G34)

Sem chave e sem a IA do celular, a Nova usa um **serviço gratuito de terceiros** (Pollinations, API de texto,
sem cadastro). Pontos importantes:

- **Privacidade:** suas perguntas e o seu nome/personalidade vão para esse serviço. Na primeira vez a Nova avisa
  por voz. Dá para desligar em **Ajustes > "Sem chave: usar IA gratuita de terceiros"**.
- **Limites:** o serviço aceita **uma pergunta a cada ~30 segundos** sem chave, não tem garantia de funcionar e pode
  mudar ou sair do ar. As respostas são mais simples do que as da Claude.
- Não pesquisa na internet nem programa. Para isso, a chave da API.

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
