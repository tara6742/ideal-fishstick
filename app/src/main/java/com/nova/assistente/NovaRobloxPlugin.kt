package com.nova.assistente

/** Plugin do Roblox Studio (também está em roblox-plugin/NovaImportador.lua). */
object NovaRobloxPlugin {
    const val CODE = """-- Nova Importador: plugin do Roblox Studio.
-- Cole aqui o projeto copiado do app Nova e ele cria os scripts nos lugares certos.
-- Não usa internet. Só cria ou atualiza Scripts, LocalScripts e ModuleScripts.
-- Dá para desfazer tudo com Ctrl+Z.
local CHS = game:GetService("ChangeHistoryService")

local info = DockWidgetPluginGuiInfo.new(Enum.InitialDockState.Right, false, false, 440, 560, 320, 300)
local widget = plugin:CreateDockWidgetPluginGui("NovaImportador", info)
widget.Title = "Nova Importador"

local toolbar = plugin:CreateToolbar("Nova")
local button = toolbar:CreateButton("Nova", "Importar projeto copiado do app Nova", "")
button.ClickableWhenViewportHidden = true
button.Click:Connect(function()
	widget.Enabled = not widget.Enabled
end)

local frame = Instance.new("Frame")
frame.Size = UDim2.fromScale(1, 1)
frame.BackgroundColor3 = Color3.fromRGB(32, 32, 32)
frame.BorderSizePixel = 0
frame.Parent = widget

local box = Instance.new("TextBox")
box.Size = UDim2.new(1, -16, 1, -150)
box.Position = UDim2.fromOffset(8, 8)
box.MultiLine = true
box.ClearTextOnFocus = false
box.TextWrapped = false
box.TextXAlignment = Enum.TextXAlignment.Left
box.TextYAlignment = Enum.TextYAlignment.Top
box.Font = Enum.Font.Code
box.TextSize = 14
box.PlaceholderText = "Cole aqui o projeto copiado do app Nova..."
box.Text = ""
box.BackgroundColor3 = Color3.fromRGB(46, 46, 46)
box.TextColor3 = Color3.new(1, 1, 1)
box.Parent = frame

local btn = Instance.new("TextButton")
btn.Size = UDim2.new(1, -16, 0, 34)
btn.Position = UDim2.new(0, 8, 1, -134)
btn.Text = "Criar no jogo"
btn.Font = Enum.Font.SourceSansBold
btn.TextSize = 18
btn.BackgroundColor3 = Color3.fromRGB(0, 120, 215)
btn.TextColor3 = Color3.new(1, 1, 1)
btn.Parent = frame

local log = Instance.new("TextLabel")
log.Size = UDim2.new(1, -16, 0, 84)
log.Position = UDim2.new(0, 8, 1, -92)
log.TextWrapped = true
log.TextXAlignment = Enum.TextXAlignment.Left
log.TextYAlignment = Enum.TextYAlignment.Top
log.Font = Enum.Font.Code
log.TextSize = 13
log.BackgroundTransparency = 1
log.TextColor3 = Color3.fromRGB(200, 200, 200)
log.Text = "Formato aceito: linhas '### Tipo > Servico/Pasta/Nome' seguidas de um bloco de código."
log.Parent = frame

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

btn.MouseButton1Click:Connect(function()
	local itens = parse(box.Text)
	if #itens == 0 then
		log.Text = "Não achei scripts. O texto precisa ter linhas assim: ### Script > ServerScriptService/Nome, seguidas de um bloco de código."
		return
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
end)
"""
}
