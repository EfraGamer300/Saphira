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
1. O plugin gera a resource pack automaticamente
2. Distribua a pack para jogadores (via Geyser ou host proprio)
3. Use `/saphira reload` para aplicar

---

## Configuração

```yaml
# config.yml
general:
  language: pt_BR
  resource-pack:
    auto-generate: true
    distribution: geyser  # geyser, external, none
    external-url: ""

items:
  max-custom-model-data: 10000
  allow-duplicate-names: false

blocks:
  world-generation: true
  max-custom-blocks: 500

performance:
  cache-textures: true
  async-loading: true
  max-cache-size: 1000

bedrock:
  enabled: true
  use-forms: true
  fix-transparency: true

permissions:
  default-give: true
  default-craft: true
  default-place: true
```

---

## Comandos

| Comando | Descrição |
|---------|-----------|
| `/saphira` | Menu principal |
| `/saphira give <item> [player] [qtd]` | Dar item customizado |
| `/saphira list` | Listar todos os itens |
| `/saphira info <item>` | Informações do item |
| `/saphira recipe <item>` | Ver crafting do item |
| `/saphira reload` | Recarregar configs |
| `/saphira import <arquivo>` | Importar itens de arquivo |
| `/saphira export <item>` | Exportar item para arquivo |
| `/saphira pack` | Gerar resource pack |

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
│   ├── Saphira.java             # Classe principal
│   ├── api/                     # API publica
│   │   ├── SaphiraApi.java
│   │   ├── ItemBuilder.java
│   │   ├── BlockBuilder.java
│   │   └── events/
│   ├── items/                   # Sistema de itens
│   │   ├── ItemRegistry.java
│   │   ├── CustomItem.java
│   │   ├── ItemManager.java
│   │   └── types/               # Tipos especificos
│   │       ├── CustomTool.java
│   │       ├── CustomWeapon.java
│   │       ├── CustomArmor.java
│   │       └── CustomFood.java
│   ├── blocks/                  # Sistema de blocos
│   │   ├── BlockRegistry.java
│   │   ├── CustomBlock.java
│   │   └── WorldGenerator.java
│   ├── models/                  # Modelos 3D
│   │   ├── ModelManager.java
│   │   └── ModelLoader.java
│   ├── textures/                # Texturas
│   │   ├── TextureManager.java
│   │   └── ResourcePackGenerator.java
│   ├── sounds/                  # Sons
│   │   ├── SoundManager.java
│   │   └── SoundRegistry.java
│   ├── recipe/                  # Crafting
│   │   ├── RecipeManager.java
│   │   └── CustomRecipe.java
│   ├── gui/                     # Interfaces
│   │   ├── AdminGUI.java
│   │   ├── ItemBrowser.java
│   │   └── RecipeViewer.java
│   ├── commands/                # Comandos
│   │   ├── SaphiraCommand.java
│   │   └── GiveCommand.java
│   ├── listener/                # Eventos
│   │   ├── ItemListener.java
│   │   ├── BlockListener.java
│   │   └── CraftListener.java
│   └── utils/                   # Utilitarios
│       ├── ConfigManager.java
│       ├── PermissionUtils.java
│       └── ItemUtils.java
├── src/main/resources/
│   ├── plugin.yml
│   ├── config.yml
│   └── items/                   # Definicoes de itens
│       ├── tools.yml
│       ├── weapons.yml
│       ├── armor.yml
│       ├── food.yml
│       └── blocks.yml
├── build.gradle
└── settings.gradle
```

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
