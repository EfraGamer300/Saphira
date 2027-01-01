<div align="center">

# 💎 Saphira

**Items Addon completo para Minecraft - Custom Itens, Blocos, Modelos e Mais**

[![Paper](https://img.shields.io/badge/Paper-1.21.8+-blue.svg)](https://papermc.io)
[![Folia](https://img.shields.io/badge/Folia-Supported-green.svg)](https://papermc.io/software/folia)
[![Geyser](https://img.shields.io/badge/Bedrock-Compatible-orange.svg)](https://geysermc.org)
[![License](https://img.shields.io/badge/License-Private-red.svg)](LICENSE)

*[Crie. Personalize. Encante.]*

</div>

---

## Sobre o Projeto

Saphira é um addon de itens completo para servidores Minecraft Paper. Permite criar itens, blocos, ferramentas, armaduras, armas, comidas, mobiliário e muito mais - tudo com texturas, modelos 3D, sons e comportamentos customizados.

Desenvolvido para **Wolf Network** com foco em performance, facilidade de uso e compatibilidade cross-platform.

---

## Funcionalidades

### 🎒 Itens Customizados
- **Itens basicos** - Items com texturas, nomes, lore customizados
- **Ferramentas** - Picaretas, machados, pas, etc com durabilidade e eficiencia customizadas
- **Armas** - Espadas, arcos, tridentes com dano, efeitos e habilidades
- **Armaduras** - Sets completos com efeitos, resistencias e aparencia customizada
- **Comidas** - Itens consumaveis com efeitos, sons e animacoes
- **Materiais** - Ingredientes, minerais, componentes para crafting

### 🧱 Blocos Customizados
- **Blocos decorativos** - Mobiliario, decoracao, plantas
- **Blocos funcionais** - Mesas, baus, portas, alavancas com comportamentos
- **Minerios** - Geracao natural no mundo com drop customizado
- **Blocos animados** - Texturas animadas, particulas, efeitos
- **Blocos interativos** - Clique para abrir GUI, executar comandos

### 🎨 Modelos e Texturas
- **Custom Model Data** - Modelos 3D usando Display Entities
- **Texturas HD** - Suporte a 16x, 32x, 64x, 128x, 256x, 512x
- **Texturas animadas** - GIFs convertidas em texturas animadas
- **Texturas emissivas** - Itens que brilham no escuro
- **Modelos de armadura** - Aparencia 3D customizada para sets
- **Modelos de itens na mao** - Itens com formato especial quando segurados

### 🔊 Sons Customizados
- **Sons de uso** - Ao comer, usar, quebrar
- **Sons de ataque** - Ao bater com arma/ferramenta
- **Sons de ambiente** - Para blocos (vento, agua, etc)
- **Sons de UI** - Abrir GUIs, clicar em botoes
- **Musicas** - Discos customizados

### 🌍 Geracao de Mundo
- **Minerios** - Geracao configuravel (altura, frequencia, tamanho)
- **Estruturas** - Geracao de dungeons, ruinas, casas
- **Plantas/Arvores** - Vegetacao customizada
- **Biomas** - Biomas proprios (experimental)

### 🎮 Gameplay
- **Crafting recipes** - Crafts customizados (shaped, shapeless, furnace, etc)
- **Permissoes** - Controle de acesso por item/bloco
- **Raridade** - Comum, raro, epico, lendario com efeitos visuais
- **Encantamentos** - Encantamentos customizados com efeitos
- **Habilidades** - Itens com habilidades ativas/passivas
- **Sets** - Bonus por usar sets completos de armadura

### 🖼️ Interface
- **GUI Admin** - Menu visual para gerenciar itens
- **GUI de Itens** - Loja, inventario customizado
- **HUD** - Informacoes na tela para itens especiais
- **Formularios Bedrock** - UI nativa para jogadores Bedrock

---

## Requisitos

| Componente | Versão | Obrigatório |
|------------|--------|-------------|
| Paper | 1.21.8+ | ✅ Sim |
| Java | 21+ | ✅ Sim |
| WolfMOD (cliente) | 0.1+ | ⚠️ Opcional* |

*\*O plugin funciona sem o mod cliente, mas texturas avancadas requerem resource pack.*

---

## Instalação

```bash
# Build
./gradlew build

# Instalar
cp build/libs/Saphira-*.jar plugins/

# Reiniciar servidor
```

**Primeiro inicio:**
1. O plugin cria `plugins/Saphira/emojis.yml` e `plugins/Saphira/textures/`
2. Coloque as PNGs em `plugins/Saphira/textures/<id>.png` (veja o LEIA-ME da pasta)
3. Rode `/saphira pack`: cadastra as PNGs novas, monta o zip e envia (ou use `/saphira emoji add <nome> <url> [categoria] [nome personalizado]`)
4. Confira o console: ele diz quantos emojis entraram, o `pack_format`, a URL e quem recusou o pack

---

## Configuração

```yaml
# config.yml (resumo; os comentários completos estão no arquivo)
resource-pack:
  auto-generate: true
  distribution: internal   # internal | external | geyser | none
  external-url: ""
  send-on-join: true
  required: false
  pack-format: auto        # 1.21.8 = 64; auto detecta pela versão do servidor
  supported-formats: "15-999"
  host:
    enabled: true
    bind: "0.0.0.0"
    port: 8080
    public-url: ""         # ex: http://meuip:8080/saphira.zip
  geyser-pack-folder: ""   # vazio = detecta plugins/Geyser-*/packs

emoji:
  chat-enabled: true
  max-per-message: 10      # 0 desliga o limite
  signs-enabled: true
  books-enabled: true
  font-height: 9           # altura do glifo na linha
  font-ascent: 7

tab:
  enabled: false           # liga o cabeçalho/rodapé do TAB com emojis
  update-interval-ticks: 20
  header:
    - "&b&lSaphira &7- Emojis"
    - ":star: &fBem-vindo ao servidor! :fire:"
  footer:
    - "&7Digite :heart: no chat para usar emojis."
    - "&7Exemplo de placeholder: %img_star%"
```

Permissões (declaradas no `plugin.yml`):

| Permissão | Padrão | Para que serve |
|-----------|--------|----------------|
| `saphira.use` | todos | Usar emojis no chat, placas, livros, TAB e no menu |
| `saphira.admin` | op | `/saphira reload`, `/saphira pack`, adicionar/remover/renomear emojis e gerenciar categorias |
| `saphira.give` | op | Reservada para o sistema de stickers (ainda não implementado) |

---

## Comandos

| Comando | Descrição |
|---------|-----------|
| `/saphira gui` | Menu de emojis (categorias → emojis, com paginação) |
| `/saphira list [categoria]` | Listar emojis (caractere, `:codigo:`, id, nome personalizado, categoria e aviso de textura faltando) |
| `/saphira info <emoji>` | Código, nome personalizado, codepoint (`char`), categoria, textura, tamanho, permissão |
| `/saphira categories` | Listar categorias (inclui categorias personalizadas vazias) |
| `/saphira search <termos>` | Busca avançada: nome, id, `:codigo:`, nome personalizado e categoria (veja abaixo) |
| `/saphira emoji add <nome> <url> [categoria] [nome personalizado]` | Baixa a imagem da URL (http/https), valida e grava a PNG em `textures/`, cadastra o emoji, gera o pack e atualiza TAB/placeholders (admin) |
| `/saphira emoji remove <emoji>` | Remove pelo id, `:codigo:` ou nome personalizado; apaga a PNG quando nenhum outro emoji usa a mesma textura (admin) |
| `/saphira emoji name <emoji> <nome\|->` | Define ou limpa (`-`) o nome personalizado (admin) |
| `/saphira emoji category <emoji> <categoria>` | Move o emoji para uma categoria (cria a categoria se não existir) (admin) |
| `/saphira emoji uncategory <emoji> [categoria]` | Remove o emoji da categoria (volta para `general`) (admin) |
| `/saphira category create <nome>` | Cria uma categoria personalizada (admin) |
| `/saphira category delete <nome>` | Exclui uma categoria; os emojis dela voltam para `general` (admin) |
| `/saphira pack` | Gerar o pack, zipar e distribuir (admin) |
| `/saphira reload` | Recarregar config/emojis/TAB, regenerar e reenviar o pack (admin) |
| `/saphira give` | Reservado para stickers (admin) |

Os nomes antigos `/saphira add ...` e `/saphira remove <emoji>` continuam funcionando como atalhos para `/saphira emoji add ...` e `/saphira emoji remove ...`, mas não aparecem mais na ajuda nem no tab complete. Também são aceitos `delete`/`del`/`remover`/`excluir` no lugar de `remove`.

Tab complete em todos os subcomandos, categorias, ids e nomes personalizados.

### Busca avançada

`/saphira search <termos>` aceita vários termos (todos precisam bater) e filtros:

| Filtro | Exemplo | O que faz |
|--------|---------|-----------|
| (livre) | `coracao` | Procura em id, `:codigo:`, nome personalizado e categoria (ignora acentos e maiúsculas) |
| `id:` | `id:flag` | Filtra pelo id do emoji |
| `code:` / `codigo:` | `code:heart` | Filtra pelo `:codigo:` |
| `name:` / `nome:` | `nome:vermelho` | Filtra pelo nome personalizado |
| `cat:` / `categoria:` / `@` | `cat:racing`, `@racing` | Filtra pela categoria |

Os resultados são ordenados por relevância: correspondência exata, depois prefixo, depois início de palavra e por fim trecho (desempate alfabético pelo nome exibido/id).

### Categorias e nomes personalizados

- Categorias organizam os emojis no chat/TAB/menu; elas **não** alteram inventário, itens, blocos nem texturas de outras coisas.
- Categorias personalizadas ficam salvas em `emojis.yml` (inclusive as vazias) e sobrevivem a reinícios. `general` sempre existe e não pode ser excluída; ao excluir uma categoria, os emojis dela voltam para `general` (a PNG continua onde estava).
- O nome personalizado (`name` no `emojis.yml`) é opcional, pode ter espaços/acentos e não pode colidir com o id, `:codigo:` ou nome de outro emoji. Ele aparece no `/saphira list`, `/saphira info`, `/saphira search`, no menu e nos placeholders `%img_%`.
- Adicionar um emoji que já existe no `emojis.yml` mas está sem textura apenas completa o cadastro (mantendo codepoint e código).
- Ao remover, o registro sai do `emojis.yml`, o índice de busca/cache é atualizado na hora, a PNG é apagada **somente** se nenhum outro emoji apontar para o mesmo arquivo, e o pack é regenerado/reenviado.

### TAB

O TAB (`tab.enabled: false` por padrão para não sobrescrever o TAB de outros plugins) usa o mesmo registro/texturas dos emojis e funciona mesmo com `emoji.chat-enabled: false`. Cada linha do `header`/`footer` aceita `:codigo:`, `%img_<id|codigo|nome>%` (funciona com ou sem PlaceholderAPI), cores `&`/`§` e outros placeholders do PlaceholderAPI (`%player_name%` etc.). A atualização usa o scheduler do jogador (compatível com Folia) e só reenvia quando o texto renderizado muda.

---

## API para Desenvolvedores

```java
// Criar item customizado
SaphiraItem item = Saphira.itemBuilder()
    .id("race_helmet")
    .name("§6Capacete de Corrida")
    .material(Material.DIAMOND_HELMET)
    .customModelData(1001)
    .lore("§7Capacete usado por pilotos", "§7da Wolf Network")
    .enchantment(Enchantment.PROTECTION, 4)
    .rarity(Rarity.EPIC)
    .build();

// Registrar item
Saphira.registry().register(item);

// Dar item para jogador
player.getInventory().addItem(item.createStack());

// Criar bloco customizado
SaphiraBlock block = Saphira.blockBuilder()
    .id("race_flag")
    .name("§cBandeira de Chegada")
    .material(Material.RED_WOOL)
    .customModelData(2001)
    .hardness(0.5f)
    .build();

// Evento de clique
Saphira.events().onItemUse(event -> {
    if (event.getItem().isCustom()) {
        // Logica customizada
    }
});
```

---

## Estrutura do Projeto

```
Saphira/
├── src/main/java/dev/EfraGroup/saphira/
│   ├── Saphira.java                 # Classe principal (wiring)
│   ├── api/SaphiraApi.java          # API publica
│   ├── emoji/
│   │   ├── Emoji.java               # Modelo (id, code, char, textura, categoria, nome...)
│   │   ├── EmojiRegistry.java       # emojis.yml, categorias, codepoints, add/remove persistente
│   │   ├── EmojiSearchIndex.java    # Indice imutavel: busca avancada, resolucao e conflitos
│   │   ├── EmojiManager.java        # Traducao :code: -> caractere (chat, placas, livros, TAB)
│   │   ├── TextureDownloader.java   # Download http/https seguro das PNGs
│   │   ├── TextureFiles.java        # Validacao de PNG e normalizacao de ids
│   │   └── EmojiUtils.java          # Codec do codepoint PUA e normalizacao de nomes
│   ├── tab/TabEmojiManager.java     # Cabecalho/rodape do TAB com emojis (Folia-safe)
│   ├── integration/                 # Pontes opcionais (PlaceholderAPI, nChat)
│   ├── placeholder/SaphiraExpansion.java # %img_<emoji>%
│   ├── resource/
│   │   ├── ResourcePackGenerator.java  # pack.mcmeta, fonte, zip + SHA-1
│   │   ├── ResourcePackServer.java     # Servidor HTTP embutido do zip
│   │   └── ResourcePackDelivery.java   # URL, Geyser e envio aos jogadores
│   ├── gui/
│   │   ├── EmojiGUI.java            # Menu de categorias e de emojis
│   │   ├── EmojiGUIListener.java    # Cliques
│   │   └── EmojiMenuHolder.java     # Estado do menu + acao por slot
│   ├── listener/
│   │   ├── ChatListener.java        # AsyncChatEvent
│   │   ├── SignListener.java        # Placas
│   │   ├── BookListener.java        # Livros
│   │   └── ResourcePackListener.java# Join + status do pack
│   ├── commands/SaphiraCommand.java # /saphira + tab complete
│   └── utils/ConfigManager.java
├── src/main/resources/
│   ├── plugin.yml
│   └── config.yml
├── build.gradle
└── settings.gradle
```

Gerados em runtime (dentro de `plugins/Saphira/`):

```
emojis.yml                    # emojis (code, char, texture, category, name...) + lista "categories"
textures/<id>.png             # suas texturas (uma PNG por emoji)
textures/<categoria>/<id>.png # alternativo: PNG em subpasta vira emoji daquela categoria no load
resource-pack/                # pack montado (pode inspecionar/abrir no jogo)
Saphira-ResourcePack.zip      # zip servido aos clientes
```

## Como o resource pack é montado

1. Cada emoji tem um **codepoint fixo** na Private Use Area (U+E000–U+F8FF), salvo em `emojis.yml` no campo `char`. É esse caractere que fica gravado no chat, nas placas e nos livros — por isso ele nunca é redistribuído.
2. As PNGs de `textures/` são copiadas para `assets/saphira/textures/emoji/<id>.png`.
3. `assets/saphira/font/emojis.json` ganha um provider `bitmap` por emoji (`ascent`/`height` da config, ou o override do emoji).
4. O `assets/minecraft/font/default.json` do **vanilla é reescrito** com as fontes originais (`include/space`, `include/default`, `include/unifont`) mais um `reference` para `saphira:emojis`, colocado **antes** do unifont — sem isso o unifont pode reivindicar o caractere e o emoji não aparece. Um arquivo em `saphira/font` sozinho não é aplicado pelo cliente.
5. `pack.mcmeta` leva o `pack_format` da versão do servidor (lido do `version.json` do jar, ou tabela conhecida: 1.21.8 = 64) e a faixa `supported_formats`.
6. O zip (raiz do pack, não a pasta) é gerado e o **SHA-1** dele é o mesmo enviado em `setResourcePack`.

Se outro plugin também sobrescrever `minecraft:default.json`, o pack que o cliente carregar por último vence — é o mesmo conflito que ItemsAdder/Oraxen têm entre si.

## Limitações conhecidas

- **Bedrock/Geyser não renderiza fonte customizada da Java Edition**: copiamos o zip para a pasta de packs do Geyser, mas o emoji no chat não aparece no Bedrock (limitação da plataforma, não do plugin).
- **`animated: true` não anima**: font bitmap do vanilla não suporta animação; o emoji é colado como está (o admin recebe um aviso no `/saphira pack`).
- **Cliente sem o pack** vê o caractere vazio (é o preço de usar a Private Use Area).
- O limite da PUA é 6400 emojis.

---

## Comparação com Items Adder

| Feature | Items Adder | Saphira |
|---------|-------------|---------|
| Itens customizados | ✅ | ✅ |
| Blocos customizados | ✅ | ✅ |
| Modelos 3D | ✅ | ✅ |
| Texturas HD | ✅ | ✅ |
| Texturas animadas | ✅ | ✅ |
| Sons customizados | ✅ | ✅ |
| Geracao de mundo | ✅ | ✅ |
| Crafting customizado | ✅ | ✅ |
| API para devs | ✅ | ✅ |
| Suporte Folia | ❌ | ✅ |
| Compatibilidade Bedrock | ⚠️ Parcial | ✅ Nativa |
| GUI Admin | ✅ | ✅ |
| Performance | ⚠️ Média | ✅ Otimizado |
| Hot Reload | ⚠️ Parcial | ✅ Completo |
| Gratuito | ✅ | ✅ |
| Open Source | ❌ | ❌ |

---

## Roadmap

### v0.1 - Base
- [ ] Sistema de registro de itens
- [ ] Custom Model Data basico
- [ ] Resource pack generator
- [ ] Comandos basicos

### v0.2 - Blocos
- [ ] Blocos customizados
- [ ] Texturas animadas
- [ ] Geracao de mundo (minerios)
- [ ] GUI Admin

### v0.3 - Gameplay
- [ ] Crafting customizado
- [ ] Ferramentas e armas
- [ ] Armaduras com efeitos
- [ ] Comidas e consumiveis

### v0.4 - Avancado
- [ ] Modelos 3D completos
- [ ] Sons customizados
- [ ] Encantamentos customizados
- [ ] Sets com bonus

### v0.5 - Polimento
- [ ] API completa
- [ ] Bedrock forms
- [ ] Hot reload
- [ ] Documentacao

---

## Créditos

**Desenvolvimento:**
- [WolfNetworkOFC](https://github.com/WolfNetworkOFC)
- EfraGroup

**Inspiracao:**
- Items Adder (Devs) - Pelo conceito original

---

## Licença

Uso privado da Wolf Network. Todos os direitos reservados.

---

<div align="center">

**[Wolf Network](https://wolfnetwork.com.br)** • **[GitHub](https://github.com/EfraGamer300/Saphira)**

© 2025 Wolf Network. Todos os direitos reservados.

</div>
