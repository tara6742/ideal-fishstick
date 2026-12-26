package com.nova.assistente

/** Plugin do Roblox Studio (também está em roblox-plugin/NovaImportador.lua). */
object NovaRobloxPlugin {
    const val CODE = """-- Nova Importador: plugin do Roblox Studio.
-- 1) Manual: cole o projeto copiado do app Nova e toque em "Criar no jogo".
-- 2) Automático: digite o endereço e o código mostrados no app Nova (celular e PC na mesma rede Wi-Fi),
--    toque em "Ligar" e os projetos que a Nova gerar aparecem aqui sozinhos. Você também pode pedir jogos pelo PC.
-- Só cria ou atualiza Scripts, LocalScripts e ModuleScripts. Dá para desfazer tudo com Ctrl+Z.
-- Na primeira vez, o Studio pede permissão para o plugin usar HTTP (só para o endereço do seu celular).
local CHS = game:GetService("ChangeHistoryService")
local HttpService = game:GetService("HttpService")

local info = DockWidgetPluginGuiInfo.new(Enum.InitialDockState.Right, false, false, 460, 640, 340, 360)
local widget = plugin:CreateDockWidgetPluginGui("NovaImportador", info)
widget.Title = "Nova Importador"

local toolbar = plugin:CreateToolbar("Nova")
local button = toolbar:CreateButton("Nova", "Importar projeto da Nova", "")
button.ClickableWhenViewportHidden = true
button.Click:Connect(function()
	widget.Enabled = not widget.Enabled
end)

local scroll = Instance.new("ScrollingFrame")
scroll.Size = UDim2.fromScale(1, 1)
scroll.BackgroundColor3 = Color3.fromRGB(32, 32, 32)
scroll.BorderSizePixel = 0
scroll.AutomaticCanvasSize = Enum.AutomaticSize.Y
scroll.CanvasSize = UDim2.new()
scroll.Parent = widget
local list = Instance.new("UIListLayout")
list.Padding = UDim.new(0, 6)
list.Parent = scroll
local pad = Instance.new("UIPadding")
pad.PaddingTop = UDim.new(0, 8)
pad.PaddingLeft = UDim.new(0, 8)
pad.PaddingRight = UDim.new(0, 8)
pad.PaddingBottom = UDim.new(0, 8)
pad.Parent = scroll

local function rotulo(texto, altura)
	local l = Instance.new("TextLabel")
	l.Size = UDim2.new(1, 0, 0, altura or 20)
	l.BackgroundTransparency = 1
	l.TextColor3 = Color3.fromRGB(200, 200, 200)
	l.Font = Enum.Font.SourceSans
	l.TextSize = 15
	l.TextWrapped = true
	l.TextXAlignment = Enum.TextXAlignment.Left
	l.TextYAlignment = Enum.TextYAlignment.Top
	l.Text = texto
	l.Parent = scroll
	return l
end

local function campo(placeholder, altura, multi)
	local t = Instance.new("TextBox")
	t.Size = UDim2.new(1, 0, 0, altura or 28)
	t.BackgroundColor3 = Color3.fromRGB(46, 46, 46)
	t.TextColor3 = Color3.new(1, 1, 1)
	t.PlaceholderText = placeholder
	t.ClearTextOnFocus = false
	t.Text = ""
	t.Font = multi and Enum.Font.Code or Enum.Font.SourceSans
	t.TextSize = multi and 14 or 16
	t.MultiLine = multi or false
	t.TextWrapped = false
	t.TextXAlignment = Enum.TextXAlignment.Left
	t.TextYAlignment = multi and Enum.TextYAlignment.Top or Enum.TextYAlignment.Center
	t.Parent = scroll
	return t
end

local function botao(texto, cor)
	local b = Instance.new("TextButton")
	b.Size = UDim2.new(1, 0, 0, 32)
	b.Text = texto
	b.Font = Enum.Font.SourceSansBold
	b.TextSize = 17
	b.BackgroundColor3 = cor or Color3.fromRGB(0, 120, 215)
	b.TextColor3 = Color3.new(1, 1, 1)
	b.Parent = scroll
	return b
end

rotulo("CONEXÃO AUTOMÁTICA (celular e PC no mesmo Wi-Fi)", 20)
local ipBox = campo("Endereço do celular (ex.: 192.168.0.15)")
local codeBox = campo("Código de 6 dígitos mostrado no app")
ipBox.Text = tostring(plugin:GetSetting("nova_ip") or "")
codeBox.Text = tostring(plugin:GetSetting("nova_code") or "")
local ligar = botao("Ligar", Color3.fromRGB(46, 160, 67))
local estado = rotulo("Desligado.", 34)

rotulo("PEDIR UM JOGO PELO PC (a Nova gera no celular e o projeto chega aqui)", 36)
local pedido = campo("Ex.: jogo de sobrevivência com zumbis", 60, true)
local pedir = botao("Pedir à Nova")

rotulo("MANUAL: cole o projeto copiado do app", 20)
local box = campo("Cole aqui o projeto...", 160, true)
local btn = botao("Criar no jogo")
local log = rotulo("Formato aceito: linhas '### Tipo > Servico/Pasta/Nome' seguidas de um bloco de código.", 110)
log.Font = Enum.Font.Code
log.TextSize = 13

local TIPOS = { Script = true, LocalScript = true, ModuleScript = true }

local function trim(s)
	return (s:gsub("^%s+", ""):gsub("%s+$", ""))
end

local function parse(text)
	text = (text:gsub("\r\n", "\n"))
	local itens = {}
	local pos = 1
	while true do
		local s, e, tipo, caminho = text:find("###%s*(%w+)%s*>%s*([^\n]+)\n", pos)
		if not s then break end
		local fs, fe = text:find("```[%w]*[ \t]*\n", e + 1)
		if not fs then break end
		local ce = text:find("\n```", fe + 1, true)
		if not ce then break end
		table.insert(itens, { tipo = tipo, caminho = trim(caminho), codigo = text:sub(fe + 1, ce - 1) })
		pos = ce + 4
	end
	return itens
end

local function pasta(caminho)
	local partes = string.split(caminho, "/")
	local nome = trim(table.remove(partes))
	local atual = game
	for i, p in ipairs(partes) do
		p = trim(p)
		local filho
		if i == 1 then
			local ok, svc = pcall(function()
				return game:GetService(p)
			end)
			if ok then filho = svc end
		else
			filho = atual:FindFirstChild(p)
		end
		if not filho then
			assert(i > 1, "serviço desconhecido: " .. p)
			filho = Instance.new("Folder")
			filho.Name = p
			filho.Parent = atual
		end
		atual = filho
	end
	return atual, nome
end

local function criar(item)
	assert(TIPOS[item.tipo], "tipo inválido: " .. item.tipo)
	local pai, nome = pasta(item.caminho)
	local s = pai:FindFirstChild(nome)
	if s and s.ClassName ~= item.tipo then
		error("já existe '" .. nome .. "' de outro tipo (" .. s.ClassName .. ")")
	end
	local atualizado = s ~= nil
	if not s then
		s = Instance.new(item.tipo)
		s.Name = nome
		s.Parent = pai
	end
	s.Source = item.codigo
	return atualizado
end

local function importar(texto)
	local itens = parse(texto)
	if #itens == 0 then
		log.Text = "Não achei scripts. O texto precisa ter linhas assim: ### Script > ServerScriptService/Nome, seguidas de um bloco de código."
		return false
	end
	CHS:SetWaypoint("Nova: antes de importar")
	local linhas = {}
	for _, it in ipairs(itens) do
		local ok, res = pcall(criar, it)
		if ok then
			table.insert(linhas, (res and "ATUALIZADO: " or "CRIADO: ") .. it.caminho)
		else
			table.insert(linhas, "ERRO: " .. it.caminho .. " - " .. tostring(res))
		end
	end
	CHS:SetWaypoint("Nova: importar projeto")
	log.Text = table.concat(linhas, "\n")
	return true
end

btn.MouseButton1Click:Connect(function()
	importar(box.Text)
end)

-- ---------- conexão com o app Nova ----------
local ligado = false

local function chamar(metodo, caminho, corpo)
	local ip = trim(ipBox.Text)
	local codigo = trim(codeBox.Text)
	local req = { Url = "http://" .. ip .. ":8765" .. caminho .. "?c=" .. codigo, Method = metodo }
	if corpo then
		req.Headers = { ["Content-Type"] = "text/plain" }
		req.Body = corpo
	end
	local ok, res = pcall(function()
		return HttpService:RequestAsync(req)
	end)
	if not ok then return nil, tostring(res) end
	return res
end

ligar.MouseButton1Click:Connect(function()
	if ligado then
		ligado = false
		ligar.Text = "Ligar"
		estado.Text = "Desligado."
		return
	end
	plugin:SetSetting("nova_ip", trim(ipBox.Text))
	plugin:SetSetting("nova_code", trim(codeBox.Text))
	local r, erro = chamar("GET", "/ping")
	if not r then
		estado.Text = "Sem acesso: " .. tostring(erro) .. " (permita HTTP quando o Studio perguntar e confira o endereço)."
		return
	end
	if r.StatusCode == 403 then
		estado.Text = "Código errado."
		return
	elseif r.StatusCode == 503 then
		estado.Text = "A ponte está desligada no app. Toque em Ligar na tela Roblox Studio do Nova."
		return
	elseif not r.Success then
		estado.Text = "O celular respondeu erro " .. tostring(r.StatusCode) .. "."
		return
	end
	ligado = true
	ligar.Text = "Desligar"
	estado.Text = "Conectado. Esperando projetos da Nova..."
	task.spawn(function()
		while ligado do
			local p, e = chamar("GET", "/pending")
			if not p then
				estado.Text = "Perdi a conexão: " .. tostring(e)
			elseif p.StatusCode == 200 and #p.Body > 0 then
				if importar(p.Body) then estado.Text = "Projeto recebido da Nova e criado." end
			elseif p.StatusCode == 204 then
				local st = chamar("GET", "/status")
				estado.Text = "Conectado. " .. ((st and st.Body == "gerando") and "A Nova está gerando o projeto..." or "Esperando projetos da Nova...")
			elseif not p.Success then
				estado.Text = "O celular respondeu erro " .. tostring(p.StatusCode) .. "."
			end
			task.wait(3)
		end
	end)
end)

pedir.MouseButton1Click:Connect(function()
	local txt = trim(pedido.Text)
	if txt == "" then
		estado.Text = "Escreva o pedido primeiro."
		return
	end
	if not ligado then
		estado.Text = "Toque em Ligar antes."
		return
	end
	local r, e = chamar("POST", "/request", txt)
	if not r then
		estado.Text = "Não consegui enviar: " .. tostring(e)
	elseif r.StatusCode == 202 then
		estado.Text = "Pedido enviado. A Nova está gerando (pode levar alguns minutos)..."
	elseif r.StatusCode == 409 then
		estado.Text = "A Nova ainda está gerando outro projeto."
	else
		estado.Text = "O celular respondeu: " .. tostring(r.StatusCode) .. " " .. tostring(r.Body)
	end
end)
"""
}
