# Nova: guia para continuar o projeto em outro chat

## Quem é o usuário
Fala português do Brasil, usa um Moto G34, plano gratuito do Claude, sem PC e com pouca experiência técnica. Responda sempre em português, curto, e diga com honestidade que NÃO testou no celular (o ambiente do Claude não tem Android SDK nem acesso à internet aberta).

## O que existe (repositório tara6742/ideal-fishstick, branch main)
- `app/` = **Nova** (com.nova.assistente, v2.9): assistente de voz em Kotlin. Bolha sobre outros apps, comandos do celular, cérebro próprio sem chave (NovaBrain, NovaChat, NovaKb, NovaResearch), personalidade e emoções (NovaMood), sprites (Sprites.kt, SpriteUi.kt), programação sem chave (OfflineCoder, OfflineMore), link entre celulares (NovaLink), exploração de apps (NovaExplore).
- `brain/` = **Nova Cérebro** (com.nova.cerebro, v1.12), app separado:
  - `StudyService`: estuda a Wikipédia pt (fila `queue`, `seeds.txt` em assets), explora apps escolhidos (só lê e rola) e treina a rede neural.
  - `Neural.kt`: embeddings de palavras (skip-gram com amostragem negativa, 96 dimensões) + camada extra (encoder com camada escondida, perda contrastiva) que só liga se passar num teste interno. Treinados no celular. Refinam a busca em `Search.kt`.
  - `Db.kt`: SQLite FTS4 com busca por palavras-chave e idf.
  - `BrainProvider`: ContentProvider `com.nova.cerebro.provider` (`/search`, `/stats`), protegido por permissão de assinatura `com.nova.cerebro.permission.READ`.
  - A Nova lê o Cérebro por `NovaBrainLink.kt`, que é chamado dentro de `NovaKb.search`.
- Os dois apps são assinados com `nova-debug.keystore` (committed). Os dois manifestos declaram a permissão `com.nova.cerebro.permission.READ` (idêntica), então a ordem de instalação não importa. APKs anteriores à 2.8 tinham outra assinatura: é preciso desinstalar antes.

## Como compilar e entregar (o laço de trabalho)
1. Edite a pasta de trabalho e copie para o clone: `cp -a Nova/. ideal-fishstick/`.
2. Commit e `git -c push.negotiate=true push origin main`. O GitHub Actions (`.github/workflows/build.yml`) compila sozinho e gera os artefatos `nova-apk` e `cerebro-apk`.
3. Acompanhe `https://api.github.com/repos/tara6742/ideal-fishstick/actions/runs?per_page=1` comparando o `head_sha`.
4. Se falhar, leia `build.log` na branch `buildlog`. Se der `startup_failure` (problema do GitHub), rode `gh workflow run build.yml --ref main`.
5. Entregue ao usuário o link da run: Artifacts → `nova-apk` e `cerebro-apk`.
6. Suba o `versionCode` e o `versionName` a cada versão e documente no `README.md`.

## Limites que já foram ditos ao usuário (mantenha)
- Não dá para "treinar por horas". O conhecimento vem de respostas escritas, do estudo na internet (retrieval) e dessa rede pequena de embeddings. Não é um modelo como o ChatGPT.
- Sentimentos são simulados, o usuário pode ligar e desligar.
- Controle remoto e exploração nunca fazem ligações, mensagens, pagamentos ou apagam coisas. Bancos, mensagens, e-mail, galeria e senhas são bloqueados.
- Não publico na Play Store nem peço credenciais.
- Não desenho personagens protegidos (Marvel, Disney etc.). Os sprites prontos são originais.

## Ideias ainda não feitas
Joguinho automático (auto-clicker), palavra de ativação sempre ouvindo, tile nas configurações rápidas, pacote AAB e textos para a Play Store, treino do Cérebro ligado ao Wi-Fi e carregando, importar/exportar o banco do Cérebro.
