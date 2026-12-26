// Bot de Minecraft Java Edition controlado pela Nova (Mineflayer).
// Comandos (pela Nova, por HTTP, ou no chat do jogo com "!" se MC_OWNER for o seu nome):
//   minere 67 diamantes | colete 64 madeira | pegue 30 ferro | parar | status | venha
// NAO FOI TESTADO em um mundo de verdade. Use em servidor seu, de preferência com backup do mundo.
const mineflayer = require('mineflayer')
const { pathfinder, Movements, goals } = require('mineflayer-pathfinder')
const { plugin: collectBlock } = require('mineflayer-collectblock')
const http = require('http')

const cfg = {
  host: process.env.MC_HOST || 'localhost',
  port: parseInt(process.env.MC_PORT || '25565', 10),
  username: process.env.MC_USER || 'NovaBot',
  version: process.env.MC_VERSION || false,
  owner: process.env.MC_OWNER || '',
  httpPort: parseInt(process.env.NOVA_PORT || '3000', 10),
}

const bot = mineflayer.createBot({ host: cfg.host, port: cfg.port, username: cfg.username, version: cfg.version })
bot.loadPlugin(pathfinder)
bot.loadPlugin(collectBlock)

let mcData = null
let parar = false
let tarefa = null // texto da tarefa atual
let estado = 'livre'

function say(msg) {
  console.log('[Nova]', msg)
  try { bot.chat(msg) } catch (e) { /* ignora */ }
  estado = msg
}

// rank mínimo de picareta: 1 madeira/ouro, 2 pedra, 3 ferro, 4 diamante, 5 netherite
const RANK = { wooden_pickaxe: 1, golden_pickaxe: 1, stone_pickaxe: 2, iron_pickaxe: 3, diamond_pickaxe: 4, netherite_pickaxe: 5 }
function melhorPicareta() {
  let r = 0
  for (const it of bot.inventory.items()) if (RANK[it.name] && RANK[it.name] > r) r = RANK[it.name]
  return r
}

function ids(names) {
  return names.map((n) => mcData.blocksByName[n]).filter(Boolean).map((b) => b.id)
}
function contar(pred) {
  return bot.inventory.items().filter((i) => pred(i.name)).reduce((s, i) => s + i.count, 0)
}

// y: altura onde o minério mais aparece (Minecraft 1.18 ou mais novo)
const ALVOS = {
  diamante: { blocos: () => ids(['diamond_ore', 'deepslate_diamond_ore']), conta: (n) => n === 'diamond', y: -58, rank: 3 },
  ferro: { blocos: () => ids(['iron_ore', 'deepslate_iron_ore']), conta: (n) => n === 'raw_iron' || n === 'iron_ingot', y: 16, rank: 2 },
  ouro: { blocos: () => ids(['gold_ore', 'deepslate_gold_ore']), conta: (n) => n === 'raw_gold' || n === 'gold_ingot', y: -16, rank: 3 },
  cobre: { blocos: () => ids(['copper_ore', 'deepslate_copper_ore']), conta: (n) => n === 'raw_copper', y: 48, rank: 2 },
  carvao: { blocos: () => ids(['coal_ore', 'deepslate_coal_ore']), conta: (n) => n === 'coal', y: 45, rank: 1 },
  redstone: { blocos: () => ids(['redstone_ore', 'deepslate_redstone_ore']), conta: (n) => n === 'redstone', y: -58, rank: 3 },
  lapis: { blocos: () => ids(['lapis_ore', 'deepslate_lapis_ore']), conta: (n) => n === 'lapis_lazuli', y: 0, rank: 2 },
  esmeralda: { blocos: () => ids(['emerald_ore', 'deepslate_emerald_ore']), conta: (n) => n === 'emerald', y: 100, rank: 3 },
  pedra: { blocos: () => ids(['stone']), conta: (n) => n === 'cobblestone', y: null, rank: 1 },
  areia: { blocos: () => ids(['sand']), conta: (n) => n === 'sand', y: null, rank: 0 },
  madeira: {
    blocos: () => Object.values(mcData.blocksByName).filter((b) => b.name.endsWith('_log')).map((b) => b.id),
    conta: (n) => n.endsWith('_log'), y: null, rank: 0,
  },
}
const SINONIMOS = {
  diamantes: 'diamante', diamante: 'diamante', ferro: 'ferro', ouro: 'ouro', cobre: 'cobre', carvao: 'carvao',
  redstone: 'redstone', lapis: 'lapis', esmeralda: 'esmeralda', esmeraldas: 'esmeralda', pedra: 'pedra', pedras: 'pedra',
  areia: 'areia', madeira: 'madeira', tronco: 'madeira', troncos: 'madeira',
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function comer() {
  if (bot.food >= 14) return
  const comida = bot.inventory.items().find((i) => bot.registry.foodsByName && bot.registry.foodsByName[i.name])
  if (!comida) return
  try { await bot.equip(comida, 'hand'); await bot.consume() } catch (e) { /* ignora */ }
}

async function explorar(alvo) {
  // anda (cavando, se precisar) numa direção aleatória até a altura certa e olha de novo
  const dirs = [[1, 0], [-1, 0], [0, 1], [0, -1]]
  const [dx, dz] = dirs[Math.floor(Math.random() * 4)]
  const p = bot.entity.position
  const y = alvo.y === null ? Math.floor(p.y) : alvo.y
  const meta = new goals.GoalBlock(Math.floor(p.x + dx * 24), y, Math.floor(p.z + dz * 24))
  try { await bot.pathfinder.goto(meta) } catch (e) { await sleep(500) }
}

async function minerar(qtd, nomeAlvo) {
  const alvo = ALVOS[nomeAlvo]
  parar = false
  tarefa = `minerar ${qtd} ${nomeAlvo}`
  if (alvo.rank > melhorPicareta()) {
    say(`Preciso de uma picareta melhor para ${nomeAlvo}. Coloque uma no meu inventário (ou me peça madeira/pedra primeiro).`)
    tarefa = null
    return
  }
  say(`Começando: ${qtd} de ${nomeAlvo}.`)
  let semProgresso = 0
  while (!parar && contar(alvo.conta) < qtd) {
    if (bot.health < 8) { say('Vida baixa, parei para me proteger.'); break }
    await comer()
    const antes = contar(alvo.conta)
    const posicoes = bot.findBlocks({ matching: alvo.blocos(), maxDistance: 48, count: 6 })
    if (posicoes.length > 0) {
      const blocos = posicoes.map((p) => bot.blockAt(p)).filter(Boolean)
      try { await bot.collectBlock.collect(blocos) } catch (e) { console.log('coleta falhou:', e.message) }
    } else {
      await explorar(alvo)
    }
    if (contar(alvo.conta) === antes) semProgresso++
    else semProgresso = 0
    if (semProgresso > 40) { say('Estou sem conseguir progredir. Parei.'); break }
  }
  const tem = contar(alvo.conta)
  say(parar ? `Parei com ${tem} de ${nomeAlvo}.` : tem >= qtd ? `Pronto! Tenho ${tem} de ${nomeAlvo}.` : `Terminei com ${tem} de ${nomeAlvo}.`)
  tarefa = null
}

function norm(s) {
  return s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim()
}

function comando(texto) {
  const t = norm(texto).replace(/^!/, '')
  if (/^(parar|pare|para|stop)$/.test(t)) { parar = true; return 'Parando.' }
  if (/^status$/.test(t)) return `${estado}${tarefa ? ' (tarefa: ' + tarefa + ')' : ''}. Vida ${Math.round(bot.health)}, fome ${bot.food}.`
  if (/^(venha|vem aqui|vem)$/.test(t)) {
    const alvo = bot.players[cfg.owner] && bot.players[cfg.owner].entity
    if (!alvo) return 'Não estou vendo o dono (defina MC_OWNER com o seu nome no jogo).'
    bot.pathfinder.setGoal(new goals.GoalNear(alvo.position.x, alvo.position.y, alvo.position.z, 2))
    return 'Indo até você.'
  }
  const m = t.match(/(?:minere|minerar|mine|colete|coletar|pegue|pegar)\s+(\d+)\s+(\w+)/)
  if (m) {
    const nome = SINONIMOS[m[2]]
    if (!nome) return `Não conheço "${m[2]}". Sei: ${Object.keys(ALVOS).join(', ')}.`
    if (tarefa) return `Já estou em uma tarefa (${tarefa}). Diga parar primeiro.`
    const qtd = Math.min(parseInt(m[1], 10), 2000)
    minerar(qtd, nome).catch((e) => { say('Deu erro: ' + e.message); tarefa = null })
    return `Combinado: ${qtd} de ${nome}.`
  }
  return 'Não entendi. Exemplos: minere 67 diamantes, colete 64 madeira, parar, status.'
}

bot.once('spawn', () => {
  mcData = require('minecraft-data')(bot.version)
  const mov = new Movements(bot)
  mov.canDig = true
  bot.pathfinder.setMovements(mov)
  say('Nova Bot pronto.')
})

bot.on('chat', (usuario, mensagem) => {
  if (usuario === bot.username) return
  if (cfg.owner && usuario !== cfg.owner) return
  if (!mensagem.startsWith('!')) return
  say(comando(mensagem))
})
bot.on('kicked', (r) => console.log('Expulso:', r))
bot.on('error', (e) => console.log('Erro:', e.message))
bot.on('end', () => { console.log('Desconectado.'); process.exit(0) })

// Servidor local para a Nova mandar comandos: POST /cmd (texto no corpo) e GET /status
http
  .createServer((req, res) => {
    const fim = (code, txt) => { res.writeHead(code, { 'Content-Type': 'text/plain; charset=utf-8' }); res.end(txt) }
    if (!mcData) return fim(503, 'O bot ainda está entrando no jogo.')
    if (req.method === 'GET' && req.url.startsWith('/status')) return fim(200, comando('status'))
    if (req.method === 'POST' && req.url.startsWith('/cmd')) {
      let corpo = ''
      req.on('data', (d) => { corpo += d; if (corpo.length > 2000) req.destroy() })
      req.on('end', () => fim(200, comando(corpo)))
      return
    }
    fim(404, '?')
  })
  .listen(cfg.httpPort, '127.0.0.1', () => console.log('Nova pode mandar comandos em http://127.0.0.1:' + cfg.httpPort))
