package com.nova.assistente

/**
 * Roblox (v4.2): scripts Luau prontos para colar no Roblox Studio (que só existe para PC e Mac).
 * Funciona sem internet. Com chave da Claude, pedidos mais livres vão para a Claude.
 */
object NovaRoblox {

    private class G(val name: String, val keys: Regex, val where: String, val how: String, val code: String)

    val NAMES = "obby (parkour com lava e checkpoints), moedas com placar, salvar progresso, clicker/tycoon, rodadas de minigame, ragdoll (física de boneco), correr com Shift, inimigo que persegue, trampolim"

    private val games = listOf(
        G("Ragdoll (boneco que desaba com física)", Regex("""ragdoll|boneco de pano|fisica realista|desabar"""),
            "ServerScriptService > Script (o primeiro) e StarterPlayer > StarterPlayerScripts > LocalScript (o segundo)",
            "Cai de altura, leva pancada de peças chamadas Ragdolador ou aperta R, e o personagem vira boneco de física por uns segundos e levanta sozinho. Sem sangue: o Roblox não permite.",
            """-- RAGDOLL (servidor)
local Players = game:GetService("Players")
local RS = game:GetService("ReplicatedStorage")
local RunService = game:GetService("RunService")

local evento = Instance.new("RemoteEvent")
evento.Name = "RagdollToggle"
evento.Parent = RS

local function ragdoll(char, segundos)
	local hum = char:FindFirstChildOfClass("Humanoid")
	local root = char:FindFirstChild("HumanoidRootPart")
	if not hum or not root or hum.Health <= 0 or char:GetAttribute("Ragdoll") then return end
	char:SetAttribute("Ragdoll", true)
	hum.PlatformStand = true
	hum:ChangeState(Enum.HumanoidStateType.Physics)

	local feitos = {}
	for _, m in char:GetDescendants() do
		if m:IsA("Motor6D") and m.Part0 and m.Part1 and m.Name ~= "RootJoint" then
			local a0 = Instance.new("Attachment")
			local a1 = Instance.new("Attachment")
			a0.CFrame = m.C0
			a1.CFrame = m.C1
			a0.Parent = m.Part0
			a1.Parent = m.Part1
			local b = Instance.new("BallSocketConstraint")
			b.Attachment0 = a0
			b.Attachment1 = a1
			b.LimitsEnabled = true
			b.TwistLimitsEnabled = true
			b.Parent = m.Part0
			m.Part1.CanCollide = true
			m.Enabled = false
			table.insert(feitos, {m, a0, a1, b})
		end
	end

	task.delay(segundos, function()
		for _, f in feitos do
			f[1].Enabled = true
			f[2]:Destroy()
			f[3]:Destroy()
			f[4]:Destroy()
		end
		if hum.Parent then
			hum.PlatformStand = false
			hum:ChangeState(Enum.HumanoidStateType.GettingUp)
		end
		char:SetAttribute("Ragdoll", nil)
	end)
end

-- 1) queda forte
local function vigiar(char)
	local root = char:WaitForChild("HumanoidRootPart")
	local con
	con = RunService.Heartbeat:Connect(function()
		if not char.Parent then con:Disconnect() return end
		if root.AssemblyLinearVelocity.Y < -70 then ragdoll(char, 3) end
	end)
end
Players.PlayerAdded:Connect(function(plr)
	plr.CharacterAdded:Connect(vigiar)
end)

-- 2) peças chamadas "Ragdolador" derrubam quem encosta e empurram para cima
for _, d in workspace:GetDescendants() do
	if d:IsA("BasePart") and d.Name == "Ragdolador" then
		d.Touched:Connect(function(hit)
			local char = hit.Parent
			local root = char and char:FindFirstChild("HumanoidRootPart")
			if root and Players:GetPlayerFromCharacter(char) then
				ragdoll(char, 4)
				root.AssemblyLinearVelocity = (root.Position - d.Position).Unit * 60 + Vector3.new(0, 40, 0)
			end
		end)
	end
end

-- 3) tecla R (validada no servidor, com intervalo)
local ultimo = {}
evento.OnServerEvent:Connect(function(plr)
	if os.clock() - (ultimo[plr] or 0) < 6 then return end
	ultimo[plr] = os.clock()
	if plr.Character then ragdoll(plr.Character, 4) end
end)
Players.PlayerRemoving:Connect(function(plr) ultimo[plr] = nil end)
```

Segundo script, LocalScript em StarterPlayer > StarterPlayerScripts:
```lua
-- RAGDOLL (cliente): aperte R
local UIS = game:GetService("UserInputService")
local evento = game:GetService("ReplicatedStorage"):WaitForChild("RagdollToggle")
UIS.InputBegan:Connect(function(input, processado)
	if processado then return end
	if input.KeyCode == Enum.KeyCode.R then evento:FireServer() end
end)"""),
        G("Obby com lava e checkpoints", Regex("""obby|parkour|lava|checkpoint"""),
            "ServerScriptService > Script",
            "Chame de Kill as partes que matam e coloque SpawnLocations (nomeados Checkpoint) ao longo do caminho.",
            """-- Obby: partes chamadas "Kill" matam; SpawnLocations chamados "Checkpoint" salvam o progresso
local Players = game:GetService("Players")

for _, d in workspace:GetDescendants() do
	if d:IsA("BasePart") and d.Name == "Kill" then
		d.Touched:Connect(function(hit)
			local hum = hit.Parent and hit.Parent:FindFirstChildOfClass("Humanoid")
			if hum then hum.Health = 0 end
		end)
	elseif d:IsA("SpawnLocation") and d.Name == "Checkpoint" then
		d.Touched:Connect(function(hit)
			local plr = Players:GetPlayerFromCharacter(hit.Parent)
			if plr then plr.RespawnLocation = d end
		end)
	end
end"""),
        G("Moedas com placar", Regex("""moeda|coin|placar|leaderstats|coletar"""),
            "ServerScriptService > Script",
            "Chame de Moeda as partes coletáveis (elas reaparecem depois de 5 segundos).",
            """-- Placar com Moedas + moedas coletáveis
local Players = game:GetService("Players")

Players.PlayerAdded:Connect(function(plr)
	local ls = Instance.new("Folder")
	ls.Name = "leaderstats"
	ls.Parent = plr
	local coins = Instance.new("IntValue")
	coins.Name = "Moedas"
	coins.Parent = ls
end)

local function setup(part)
	local taken = false
	part.Touched:Connect(function(hit)
		if taken then return end
		local plr = Players:GetPlayerFromCharacter(hit.Parent)
		local ls = plr and plr:FindFirstChild("leaderstats")
		if ls then
			taken = true
			ls.Moedas.Value += 1
			part.Transparency = 1
			part.CanTouch = false
			task.wait(5)
			part.Transparency = 0
			part.CanTouch = true
			taken = false
		end
	end)
end

for _, d in workspace:GetDescendants() do
	if d:IsA("BasePart") and d.Name == "Moeda" then setup(d) end
end"""),
        G("Salvar progresso (DataStore)", Regex("""salvar|datastore|data store|progresso|salva os dados"""),
            "ServerScriptService > Script",
            "Ligue em Game Settings > Security > Enable Studio Access to API Services para testar no Studio.",
            """-- Placar de Moedas que é salvo quando o jogador sai
local Players = game:GetService("Players")
local DSS = game:GetService("DataStoreService")
local store = DSS:GetDataStore("MoedasV1")

Players.PlayerAdded:Connect(function(plr)
	local ls = Instance.new("Folder")
	ls.Name = "leaderstats"
	ls.Parent = plr
	local coins = Instance.new("IntValue")
	coins.Name = "Moedas"
	coins.Parent = ls
	local ok, data = pcall(function() return store:GetAsync(tostring(plr.UserId)) end)
	if ok and data then coins.Value = data end
end)

local function save(plr)
	local ls = plr:FindFirstChild("leaderstats")
	if ls then
		pcall(function() store:SetAsync(tostring(plr.UserId), ls.Moedas.Value) end)
	end
end

Players.PlayerRemoving:Connect(save)
game:BindToClose(function()
	for _, plr in Players:GetPlayers() do save(plr) end
end)"""),
        G("Clicker / Tycoon simples", Regex("""clicker|tycoon|simulador|clicar|upgrade"""),
            "ServerScriptService > Script",
            "Crie duas partes: Maquina (cada clique dá dinheiro) e Upgrade (compra mais dinheiro por clique). Coloque um ClickDetector dentro de cada uma.",
            """-- Clicker: clique na Maquina para ganhar, clique no Upgrade para melhorar
local Players = game:GetService("Players")

Players.PlayerAdded:Connect(function(plr)
	local ls = Instance.new("Folder")
	ls.Name = "leaderstats"
	ls.Parent = plr
	local money = Instance.new("IntValue")
	money.Name = "Dinheiro"
	money.Parent = ls
	local lvl = Instance.new("IntValue")
	lvl.Name = "Nivel"
	lvl.Value = 1
	lvl.Parent = ls
end)

local maquina = workspace:WaitForChild("Maquina")
local upgrade = workspace:WaitForChild("Upgrade")

maquina.ClickDetector.MouseClick:Connect(function(plr)
	local ls = plr.leaderstats
	ls.Dinheiro.Value += ls.Nivel.Value
end)

upgrade.ClickDetector.MouseClick:Connect(function(plr)
	local ls = plr.leaderstats
	local custo = ls.Nivel.Value * 50
	if ls.Dinheiro.Value >= custo then
		ls.Dinheiro.Value -= custo
		ls.Nivel.Value += 1
	end
end)"""),
        G("Rodadas de minigame (lobby e arena)", Regex("""rodada|minigame|mini game|arena|round|ultimo a sobreviver|battle royale"""),
            "ServerScriptService > Script",
            "Crie duas partes: LobbySpawn e ArenaSpawn. Para mostrar o texto, ponha um TextLabel na tela que leia ReplicatedStorage.Status.",
            """-- Rodadas: espera 2 jogadores, leva todos à arena e o último vivo vence
local Players = game:GetService("Players")
local RS = game:GetService("ReplicatedStorage")

local status = Instance.new("StringValue")
status.Name = "Status"
status.Parent = RS

local arenaSpawn = workspace:WaitForChild("ArenaSpawn")
local lobbySpawn = workspace:WaitForChild("LobbySpawn")

local function tp(plr, part)
	local c = plr.Character
	if c and c:FindFirstChild("HumanoidRootPart") then
		c:PivotTo(part.CFrame + Vector3.new(math.random(-8, 8), 4, math.random(-8, 8)))
	end
end

while true do
	repeat
		status.Value = "Esperando jogadores (mínimo 2)..."
		task.wait(2)
	until #Players:GetPlayers() >= 2

	for i = 10, 1, -1 do
		status.Value = "A rodada começa em " .. i
		task.wait(1)
	end

	local alive = {}
	for _, p in Players:GetPlayers() do
		local hum = p.Character and p.Character:FindFirstChildOfClass("Humanoid")
		if hum and hum.Health > 0 then
			alive[p] = true
			tp(p, arenaSpawn)
			hum.Died:Connect(function() alive[p] = nil end)
		end
	end

	local t = 60
	while t > 0 do
		local n = 0
		for _ in alive do n += 1 end
		if n <= 1 then break end
		status.Value = "Rodada: " .. t .. "s | vivos: " .. n
		t -= 1
		task.wait(1)
	end

	local winner
	for p in alive do winner = p end
	status.Value = winner and ("Vencedor: " .. winner.Name) or "Fim da rodada!"
	task.wait(4)
	for _, p in Players:GetPlayers() do tp(p, lobbySpawn) end
end"""),
        G("Correr segurando Shift", Regex("""correr|sprint|corrida|velocidade"""),
            "StarterPlayer > StarterPlayerScripts > LocalScript",
            "No celular, o Shift não existe; em jogo mobile use um botão na tela. Este é para PC.",
            """-- Segure Shift para correr
local UIS = game:GetService("UserInputService")
local plr = game.Players.LocalPlayer

local function humanoid()
	local c = plr.Character
	return c and c:FindFirstChildOfClass("Humanoid")
end

UIS.InputBegan:Connect(function(input, processed)
	if processed then return end
	if input.KeyCode == Enum.KeyCode.LeftShift then
		local h = humanoid()
		if h then h.WalkSpeed = 28 end
	end
end)

UIS.InputEnded:Connect(function(input)
	if input.KeyCode == Enum.KeyCode.LeftShift then
		local h = humanoid()
		if h then h.WalkSpeed = 16 end
	end
end)"""),
        G("Inimigo que persegue", Regex("""inimigo|npc|zumbi|monstro|persegue|perseguir"""),
            "Dentro do modelo do inimigo (precisa de Humanoid e HumanoidRootPart) > Script",
            "O inimigo corre atrás do jogador mais próximo (até 60 studs) e causa 10 de dano ao encostar, com intervalo de 1 segundo.",
            """-- Inimigo que persegue o jogador mais próximo
local npc = script.Parent
local hum = npc:WaitForChild("Humanoid")
local root = npc:WaitForChild("HumanoidRootPart")
local Players = game:GetService("Players")
local cooldown = false

root.Touched:Connect(function(hit)
	if cooldown then return end
	local h = hit.Parent and hit.Parent:FindFirstChildOfClass("Humanoid")
	if h and Players:GetPlayerFromCharacter(hit.Parent) then
		cooldown = true
		h:TakeDamage(10)
		task.wait(1)
		cooldown = false
	end
end)

while hum.Health > 0 do
	local nearest, dist = nil, 60
	for _, p in Players:GetPlayers() do
		local r = p.Character and p.Character:FindFirstChild("HumanoidRootPart")
		if r then
			local d = (r.Position - root.Position).Magnitude
			if d < dist then nearest, dist = r, d end
		end
	end
	if nearest then hum:MoveTo(nearest.Position) end
	task.wait(0.3)
end"""),
        G("Trampolim", Regex("""trampolim|jump pad|pulo alto|impulso|boost"""),
            "Dentro da parte que será o trampolim > Script",
            "Mude o 90 para pular mais alto ou mais baixo.",
            """-- Trampolim: lança o jogador para cima
local part = script.Parent
part.Touched:Connect(function(hit)
	local root = hit.Parent and hit.Parent:FindFirstChild("HumanoidRootPart")
	if root then
		root.AssemblyLinearVelocity = Vector3.new(root.AssemblyLinearVelocity.X, 90, root.AssemblyLinearVelocity.Z)
	end
end)""")
    )

    /** Pedido de jogo/script de Roblox? */
    fun matches(n: String) = Regex("""\broblox\b|\bluau\b|roblox studio""").containsMatchIn(n)

    fun generate(n: String): String? {
        if (!matches(n)) return null
        val g = games.firstOrNull { it.keys.containsMatchIn(n) }
        val pc = "Lembrete: o Roblox Studio só existe para PC e Mac. No celular dá para jogar, mas não para criar. Guarde este código para colar quando tiver acesso a um computador."
        if (g == null) {
            return "Faço scripts de Roblox (Luau) sem internet: $NAMES. Diga, por exemplo: criar um obby no Roblox, ou moedas com placar no Roblox. Para um jogo mais livre, coloque a chave da Claude nos Ajustes. $pc"
        }
        return "Roblox: ${g.name}. Onde colar: ${g.where}. ${g.how} $pc\n```lua\n${g.code}\n```"
    }
}
