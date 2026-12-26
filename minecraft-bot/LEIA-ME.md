# Bot de Minecraft da Nova (Java Edition)

**Não foi testado em um mundo de verdade.** Use em um servidor seu, com backup. Em servidor dos outros, bot costuma dar banimento.

O Minecraft do celular (Bedrock) não funciona com este bot. Ele é para a **Java Edition**: o bot entra no seu servidor como um jogador a mais e minera por você.

## Precisa de
- Um servidor Java seu (por exemplo, um servidor gratuito ou um que rode no PC). Para o bot entrar sem login da Microsoft, o servidor tem que estar com `online-mode=false` (só faça isso em servidor privado).
- Node.js: no PC, instale em nodejs.org; no tablet/celular Android, instale o Termux (pelo F-Droid) e rode `pkg install nodejs`.

## Passo a passo
1. Copie esta pasta (bot.js e package.json) para o aparelho que vai rodar o bot.
2. Na pasta: `npm install`
3. Rode (troque pelos seus dados):
   `MC_HOST=endereco-do-servidor MC_PORT=25565 MC_USER=NovaBot MC_OWNER=SeuNomeNoJogo node bot.js`
4. Quando aparecer "Nova Bot pronto", mande comandos:
   - pelo chat do jogo: `!minere 67 diamantes`, `!colete 64 madeira`, `!parar`, `!status`, `!venha`
   - pelo app Nova (se o bot roda no mesmo aparelho): diga `minere 67 diamantes`. Se o bot roda em outro aparelho, mude `127.0.0.1` por `0.0.0.0` na última linha do bot.js e diga ao Nova: `bot do minecraft fica em 192.168.x.x`.

## O que ele faz e não faz
- Faz: acha minério, anda, cava, coleta e conta o que tem no inventário.
- Precisa de uma picareta compatível já no inventário (ferro ou melhor para diamante).
- Não luta contra monstros, não constrói e não fabrica ferramentas. Para se a vida ficar baixa.
- Minérios em Minecraft 1.18 ou mais novo (alturas: diamante -58, ouro -16, ferro 16).
