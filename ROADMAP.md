# 🗺️ Roadmap — Saphira

> **Addon de Itens, Blocos, Texturas, Modelos, Sons, Crafting e Emojis para Paper/Folia 1.21.8+**
> Roadmap completo, do estado atual (v0.1) até a v1.0 estável.
>
> Última atualização: **2026-09-13**
> Documentos relacionados: [`README.md`](README.md) · [`FEATURES_COMPARISON.md`](FEATURES_COMPARISON.md)

---

## 📍 Sumário

- [1. Estado Atual do Projeto](#1-estado-atual-do-projeto)
- [2. Visão, Princípios e Escopo](#2-visão-princípios-e-escopo)
- [3. Visão Geral das Fases](#3-visão-geral-das-fases)
- [4. Fase v0.1 — Sistema de Emojis (✅ concluída)](#4-fase-v01--sistema-de-emojis--concluída)
- [5. Fase v0.1.1 — Higiene, Estabilidade e Testes](#5-fase-v011--higiene-estabilidade-e-testes)
- [6. Fase v0.2 — Núcleo: Itens Customizados](#6-fase-v02--núcleo-itens-customizados)
- [7. Fase v0.3 — Blocos Customizados e Geração de Mundo](#7-fase-v03--blocos-customizados-e-geração-de-mundo)
- [8. Fase v0.4 — Gameplay: Crafting, Mecânicas e Habilidades](#8-fase-v04--gameplay-crafting-mecânicas-e-habilidades)
- [9. Fase v0.5 — Modelos 3D, Texturas e Recursos Visuais](#9-fase-v05--modelos-3d-texturas-e-recursos-visuais)
- [10. Fase v0.6 — Furniture (Móveis)](#10-fase-v06--furniture-móveis)
- [11. Fase v0.7 — Mobs, Entidades e Integrações](#11-fase-v07--mobs-entidades-e-integrações)
- [12. Fase v0.8 — GUI, HUD e Bedrock (Geyser)](#12-fase-v08--gui-hud-e-bedrock-geyser)
- [13. Fase v0.9 — Emojis Avançados, Emotes e Texto](#13-fase-v09--emojis-avançados-emotes-e-texto)
- [14. Fase v1.0 — Performance, Estabilidade e Release](#14-fase-v10--performance-estabilidade-e-release)
- [15. Backlog (Pós-1.0 e Ideias)](#15-backlog-pós-10-e-ideias)
- [16. Cobertura de Features vs. Concorrentes](#16-cobertura-de-features-vs-concorrentes)
- [17. Arquitetura Alvo](#17-arquitetura-alvo)
- [18. Requisitos Não-Funcionais](#18-requisitos-não-funcionais)
- [19. Riscos e Mitigações](#19-riscos-e-mitigações)
- [20. Definition of Done (por fase)](#20-definition-of-done-por-fase)
- [21. Convenções de Desenvolvimento](#21-convenções-de-desenvolvimento)

---

## 1. Estado Atual do Projeto

### 1.1 O que existe hoje (código real)

| Área | Arquivo | Situação |
|------|---------|----------|
| Bootstrap | `Saphira.java` | ✅ Funcional |
| Config | `utils/ConfigManager.java` | ✅ Leitura básica de config |
| Emojis — modelo | `emoji/Emoji.java` | ✅ Completo |
| Emojis — registro | `emoji/EmojiRegistry.java` | ✅ Carrega/salva `emojis.yml` + 15 padrões |
| Emojis — lógica | `emoji/EmojiManager.java` | ✅ Por `Component`, com permissão e limite por mensagem |
| Emojis — PUA | `emoji/EmojiUtils.java` | ✅ Alocação determinista e persistida (0xE000+) |
| Resource Pack | `resource/ResourcePackGenerator.java` | ⚠️ Gera `pack.mcmeta`, fonte e texturas **placeholder** |
| Chat | `listener/ChatListener.java` | ✅ `AsyncChatEvent` (componentes preservados) |
| Placas | `listener/SignListener.java` | ✅ `signs-enabled` implementado |
| Livros | `listener/BookListener.java` | ✅ `books-enabled` implementado |
| GUI | `gui/EmojiGUI.java` + `EmojiGUIListener.java` | ⚠️ Funcional, detecção por título (frágil) |
| Comandos | `commands/SaphiraCommand.java` | ⚠️ `give`/`import`/`export` são stubs; `info` com indentação quebrada |
| API | `api/SaphiraApi.java` | ⚠️ Só expõe emojis |

### 1.2 O que **não** existe (apesar de documentado)

- ❌ Sistema de **itens** customizados (`items/`) — README marca como v0.2
- ❌ Sistema de **blocos** customizados (`blocks/`) — README marca como v0.3
- ❌ **Modelos 3D** (`models/`)
- ❌ **Texturas** gerenciadas (`textures/`)
- ❌ **Sons** customizados (`sounds/`)
- ❌ **Crafting** customizado (`recipe/`)
- ❌ `ItemBuilder` / `BlockBuilder` prometidos no README
- ❌ GUI Admin (`AdminGUI`)
- ❌ Raridade, sets, encantamentos customizados, habilidades
- ❌ Distribuição real do resource pack (apenas gera a pasta local)
- ❌ `/saphira give`, `/saphira import`, `/saphira export`
- ❌ Integração Geyser/Bedrock (apenas config sem código)

> ⚠️ O log de habilitação afirma `"emojis, itens e blocos carregados"` mesmo sem itens/blocos existirem. Corrigir na v0.1.1.

### 1.3 Dívida técnica conhecida

| # | Problema | Impacto | Status / Previsão |
|---|----------|---------|-------------------|
| D1 | `gradle-wrapper.jar` ausente (o `.gitignore` tinha `*.jar`) | `./gradlew` não rodava em clone novo | ✅ **Corrigido** (2026-09-13) |
| D2 | Pasta `.gradle/` versionada no git | Polui o repo, conflitos | ✅ **Corrigido** (2026-09-13) |
| D3 | `AsyncPlayerChatEvent` deprecado | Quebra em versões futuras | ✅ **Corrigido** (2026-09-13) |
| D4 | Detecção de GUI por string do título | Quebra com i18n/outros plugins | v0.1.1 |
| D5 | Cores `§` em componentes Adventure não renderizam | Textos sem cor em GUI/erros | v0.1.1 |
| D6 | `SaphiraCommand.emojiInfo` mal indentado | Legibilidade | v0.1.1 |
| D7 | `EmojiUtils` é estático + `reset()` | Race conditions em reload assíncrono | v0.2 |
| D8 | Favoritos de emoji não salvam | Feature incompleta | v0.9 |
| D9 | Sem testes automatizados | Regressões silenciosas | v0.1.1 |
| D10 | Sem CI | Builds manuais | v0.1.1 |
| D11 | `gradle` do sistema é 4.4.1 (wrapper aponta para 9.5.1) | Confusão no build | ✅ **Corrigido** (2026-09-13) |

> **Correções aplicadas (build/Gradle):** o `gradle-wrapper.jar` (45 KB, gerado pelo wrapper task) foi restaurado e é versionado; `.gradle/` foi removida do índice do git (`git rm -r --cached .gradle`) e passou a ser ignorada; o `.gitignore` ganhou a exceção `!gradle/wrapper/gradle-wrapper.jar`; e o build de referência passou a ser sempre o wrapper — `./gradlew clean build` verificado com **Gradle 9.5.1 + JDK 21 (BUILD SUCCESSFUL)**.
>
> **Correções aplicadas (sistema de emojis):** `ChatListener` migrado para `AsyncChatEvent` preservando os componentes da mensagem; `EmojiUtils` deixou de ter estado `static` mutável e o caractere da PUA passou a ser alocado uma única vez no carregamento e **persistido em `emojis.yml`** (mapeamento estável entre reloads); `EmojiRegistry` publica snapshots imutáveis com índice por código (busca O(1), sem `ConcurrentModificationException` na thread do chat); `EmojiManager` passou a respeitar `saphira.use` e `emoji.max-per-message`; `signs-enabled` e `books-enabled` ganharam implementação real (`SignListener` e `BookListener`); e o resource pack passou a ser escrito em **UTF-8** com escape unicode no `font/emojis.json` (antes quebrava em plataformas não-UTF-8).

### 1.4 Métricas atuais

| Métrica | Valor |
|---------|-------|
| Versão | `0.1` |
| Arquivos Java | 12 |
| Arquivos de recurso | 2 (`config.yml`, `plugin.yml`) |
| Features vs. concorrentes | **10 / 118** (8,5%) |
| Cobertura de testes | 0% |

---

## 2. Visão, Princípios e Escopo

### 2.1 Visão

Ser o **addon definitivo de conteúdo customizado** para a Wolf Network: itens, blocos, móveis, emojis, modelos e sons — **mais rápido, mais simples e com suporte nativo a Folia e Bedrock** do que ItemsAdder/Nexo/Oraxen.

### 2.2 Princípios de engenharia

1. **Config-first** — tudo é criável por YAML, sem tocar em Java.
2. **GUI-second** — GUI admin para quem não quer editar arquivo.
3. **API-third** — API pública estável para outros plugins.
4. **Zero-lag** — nada de trabalho pesado na main thread; carregamento assíncrono + cache.
5. **Folia-safe** — toda tarefa usa o scheduler/FoliaLib, nada de `Bukkit.getScheduler()` em código novo.
6. **Compatível por padrão** — se um plugin externo (Geyser, MythicMobs, PAPI) não estiver presente, o Saphira funciona normalmente com soft-depend.
7. **Um ID, uma verdade** — todo conteúdo tem um ID único e é resolvido por um registry central.

### 2.3 Fora de escopo (por decisão de projeto)

- Shaders customizados completos (core shaders) — fica em backlog experimental.
- Sistema de scripting JavaScript embutido — considerar apenas pós-1.0.
- Biomas customizados — experimental, só depois de blocos e worldgen estáveis.

---

## 3. Visão Geral das Fases

| Fase | Tema | Estado | Foco |
|------|------|--------|------|
| **v0.1** | Emojis | ✅ Concluída | Registry, pack, GUI, chat |
| **v0.1.1** | Higiene | 🔜 Próxima | Dívida técnica, testes, CI |
| **v0.2** | Itens | ⬜ | Registry, builder, CMD/PDC, tipos |
| **v0.3** | Blocos & Mundo | ⬜ | Blocos, minérios, worldgen |
| **v0.4** | Gameplay | ⬜ | Crafting, mecânicas, habilidades, sets |
| **v0.5** | Modelos & Texturas | ⬜ | 3D, animadas, emissivas, HD |
| **v0.6** | Furniture | ⬜ | Móveis estáticos/animados, assentos |
| **v0.7** | Mobs & Integrações | ⬜ | ModelEngine, MythicMobs, PAPI |
| **v0.8** | GUI/HUD & Bedrock | ⬜ | AdminGUI, HUD, forms Geyser |
| **v0.9** | Emojis Avançados & Emotes | ⬜ | Emotes, livros, placas, fontes |
| **v1.0** | Performance & Release | ⬜ | Benchmarks, docs, API congelada |

**Legenda:** ✅ concluída · 🔜 em andamento · ⬜ planejada

---

## 4. Fase v0.1 — Sistema de Emojis (✅ concluída)

**Entregue:**

- [x] Modelo `Emoji` (id, code, texture, size, category, animated, glow, permission)
- [x] `EmojiRegistry` com load/save em `emojis.yml`
- [x] 15 emojis padrão (racing, competition, actions, general)
- [x] Mapeamento Unicode PUA (`EmojiUtils`, início em `0xE000`)
- [x] `EmojiManager` com checagem de permissão e substituição no chat
- [x] `ResourcePackGenerator` (pack.mcmeta + `font/emojis.json` + PNGs placeholder)
- [x] `EmojiGUI` (menu de categorias + por categoria)
- [x] `EmojiGUIListener` (clique, voltar, cópia do código)
- [x] `ChatListener` substituindo `:code:` por caractere
- [x] Comandos `reload`, `list`, `info`, `categories`, `search`, `pack`, `gui`
- [x] `SaphiraApi` expondo emojis

**Pendências herdadas:** ver dívida técnica em [§1.3](#13-dívida-técnica-conhecida).

---

## 5. Fase v0.1.1 — Higiene, Estabilidade e Testes

> **Objetivo:** deixar a base sólida e reproduzível **antes** de construir features novas.
> **Duração estimada:** 1–2 dias.

### 5.1 Build e repositório

- [x] Adicionar `gradle/wrapper/gradle-wrapper.jar` ao versionamento (exceção `!gradle/wrapper/gradle-wrapper.jar` no `.gitignore`)
- [x] Remover `.gradle/` do índice do git (`git rm -r --cached .gradle`) e ignorá-la
- [x] Ignorar `build/`, `.idea/`, `*.iml`, `resource-pack/` (já ok) e adicionar `out/`, `bin/`
- [x] Fixar `distributionUrl` do wrapper na versão suportada (Gradle 9.5.1) e documentar Java 21
- [x] Adicionar seção **Build** no README com requisito de JDK 21 e uso obrigatório do wrapper
- [x] Garantir `./gradlew clean build` funcionando do zero em clone limpo
- [ ] Adicionar `shadowJar` (ou `jar` com relocação) apenas **quando** houver dependência externa — evitar dependências desnecessárias até v0.2

### 5.2 Qualidade de código

- [x] Migrar `ChatListener` para `io.papermc.paper.event.player.AsyncChatEvent` (Adventure)
- [ ] Substituir cores `§` por `Component`/`NamedTextColor` no `EmojiGUI`, `EmojiGUIListener` e `SaphiraCommand`
- [ ] Usar `InventoryHolder` próprio na GUI em vez de comparar título
- [ ] Corrigir indentação/estrutura de `SaphiraCommand.emojiInfo()` (D6)
- [ ] Corrigir mensagem de enable em `Saphira.java` (não anunciar itens/blocos inexistentes)
- [ ] Remover imports não usados e ativar `-Xlint:all` + `-Werror` opcional
- [ ] Centralizar mensagens em um `MessageManager` (base para i18n da v1.0)

### 5.3 Segurança e robustez

- [ ] Validar `config.yml` com fallback e log de chaves inválidas
- [ ] Sanitizar `id` de emoji (regex `[a-z0-9_]{1,32}`) ao registrar
- [ ] Tratar `IOException` do resource pack com mensagem clara ao admin
- [ ] Evitar `NullPointerException` quando `emojis.yml` está vazio/corrompido (backup + regenerate)
- [ ] Adicionar `/saphira reload` atômico (só troca o registry no fim, sem estado parcial)

### 5.4 Testes e CI

- [ ] Adicionar JUnit 5 + MockBukkit ao `build.gradle` (testImplementation)
- [ ] Testes: `EmojiUtils` (`id ↔ char`, reset, colisões), `EmojiRegistry` (load/save round-trip), `EmojiManager.processChatMessage` (permissão, códigos inválidos, `::`)
- [ ] Testes: geração do `font/emojis.json` (JSON válido, um provider por emoji)
- [ ] GitHub Actions: `./gradlew build` em push/PR (JDK 21)
- [ ] Badge de build no README

### 5.5 Aceite

- [ ] Clone limpo → `./gradlew build` → JAR gerado sem passos manuais
- [ ] `AsyncChatEvent` substituindo emojis sem lag perceptível
- [ ] 0 erros no console ao ligar/desligar/recarregar
- [ ] CI verde; cobertura mínima de 60% nos pacotes `emoji/` e `utils/`

---

## 6. Fase v0.2 — Núcleo: Itens Customizados

> **Objetivo:** o coração do plugin. Todo o resto (blocos, móveis, crafting) depende do registry de itens.
> **Duração estimada:** 1–2 semanas.

### 6.1 Registry e identificação

- [ ] `items/ItemRegistry` — registro central, `load()`, `reload()`, `get(id)`, `getAll()`, `getByCategory()`
- [ ] `items/ItemRegistry#loadFromYaml` — carrega `items/*.yml` (um arquivo por categoria/pack)
- [ ] Identidade do item via **PersistentDataContainer** (`NamespacedKey saphira:id`) — nunca só por display name
- [ ] `CustomItem` — modelo imutável (id, material, nome, lore, CMD, categoria, raridade, flags)
- [ ] `ItemUtils.isCustom(ItemStack)` / `getItemId(ItemStack)` / `getCustomItem(ItemStack)`
- [ ] Alocador de **Custom Model Data** automático (faixa configurável, `items.custom-model-data.start` / `end`)
- [ ] Detecção de colisão de CMD e de ID com warning no console

### 6.2 Builders

- [ ] `ItemBuilder` fluente (`id`, `name`, `material`, `lore`, `cmd`, `rarity`, `glow`, `unbreakable`…)
- [ ] `Saphira.itemBuilder()` exposto na API
- [ ] Suporte a **placeholders** em nome/lore (`%player%`, `%saphira_id%`, PlaceholderAPI se presente)
- [ ] Templates de item (herança: `template: base_sword`) com merge de propriedades
- [ ] Validação no `build()` com mensagens de erro claras

### 6.3 Componentes de item (1.20.6+)

- [ ] Nome com formatação (MiniMessage) e `italic=false` por padrão
- [ ] Lore dinâmica multi-linha
- [ ] Encantamentos vanilla (níveis > vanilla permitidos por config)
- [ ] `AttributeModifiers` (vida extra, velocidade, dano de ataque)
- [ ] `ItemFlag`s customizáveis por item
- [ ] `unbreakable` + durabilidade customizada
- [ ] Cor de `potion`/`leather` quando aplicável
- [ ] `food` component (nutrição, saturação, efeito ao comer, tempo de consumo)
- [ ] `tool` component (velocidade de mineração, dano, regra de bloco)
- [ ] `enchantment_glint_override`

### 6.4 Tipos de item (subpacotes em `items/types/`)

- [ ] `BasicItem` — material + nome + lore + CMD
- [ ] `ToolItem` — picaretas, machados, pás, enxadas, vassouras
- [ ] `WeaponItem` — espadas, arcos, bestas, tridentes, dardos (dano, alcance, efeitos)
- [ ] `ArmorItem` — elmo, peitoral, calças, botas (com modelagem 3D na v0.5)
- [ ] `FoodItem` — aplica efeito, toca som, aplica cooldown
- [ ] `MaterialItem` — ingredientes de craft (minerais, componentes)
- [ ] `BlockItem` — item que coloca bloco customizado (ponte para v0.3)

### 6.5 Comportamento em runtime

- [ ] `listener/ItemListener` — `ItemUseEvent`, `PlayerInteractEvent`, `EntityDamageByEntityEvent`
- [ ] Cooldown por item/habilidade (com ActionBar feedback)
- [ ] Aplicação de efeitos consumíveis ao usar
- [ ] Impermeabilidade a "item duplicado" (PDC + validação de material)

### 6.6 Resource pack para itens

- [ ] `textures/TextureManager` — cataloga texturas por item
- [ ] `ResourcePackGenerator` estendido: `assets/saphira/models/item/<id>.json` + `assets/minecraft/models/item/<vanilla>.json` override por CMD
- [ ] Geração do `.zip` do pack (não só a pasta)
- [ ] `pack.mcmeta` com `pack_format` correto para 1.21.8
- [ ] Hash SHA-1 do pack + `config.yml` (`resource-pack.hash`) para envio ao cliente

### 6.7 Comandos

- [ ] `/saphira give <id> [player] [qtd]` — implementação real (com permissão `saphira.give`)
- [ ] `/saphira item create <id>` — scaffold de YAML
- [ ] `/saphira item edit <id>` — abre GUI de edição (v0.8) ou imprime caminho do arquivo
- [ ] `/saphira list items [categoria]`, `/saphira info item <id>`, `/saphira search item <termo>`
- [ ] Tab-completion em todos os subcomandos

### 6.8 Config (`config.yml`)

```yaml
items:
  enabled: true
  custom-model-data:
    start: 10000
    end: 20000
  allow-duplicate-names: false
  max-lore-lines: 20
  default-italic: false
```

### 6.9 Aceite

- [ ] Criar `items/exemplo.yml` com 6 itens (um por tipo) e eles funcionarem via `/saphira give`
- [ ] Itens sobrevivem a restart, reload, morte e troca de mundo (PDC íntegro)
- [ ] Resource pack gerado é aceito pelo cliente 1.21.8 e o item aparece com a textura
- [ ] Testes unitários: registry, builder, serialização PDC, alocação de CMD

---

## 7. Fase v0.3 — Blocos Customizados e Geração de Mundo

> **Objetivo:** blocos decorativos, funcionais e minérios, com worldgen.
> **Duração estimada:** 2 semanas.

### 7.1 Núcleo de blocos

- [ ] `blocks/BlockRegistry` — registro e resolução por PDC (`saphira:block_id`)
- [ ] `blocks/CustomBlock` — id, material base (noteblock/barrier/real block), nome, CMD, hardness, resistência
- [ ] `BlockBuilder` + `Saphira.blockBuilder()`
- [ ] Persistência de blocos colocados (armazenar posição + id em `blocks.placed` / DB local)
- [ ] `listener/BlockListener` — place, break, interact, piston, explosion
- [ ] Drop correto ao quebrar (loot table customizada)
- [ ] Proteção contra quebra acidental por outro plugin

### 7.2 Propriedades de bloco

- [ ] `hardness` / `resistance` (determina tempo de quebra e ferramenta mínima)
- [ ] Loot tables customizadas (quantidade, chance, fortuna)
- [ ] Sons de passo (`StepSound`) e sons de quebra/coloca
- [ ] Emissão de luz (nível 0–15)
- [ ] Suporte a `waterlogged`, `direction`, `powered` quando aplicável
- [ ] Blocos animados (textura animável → depende de v0.5)
- [ ] Partículas ao quebrar/andar

### 7.3 Blocos funcionais

- [ ] Interativos: clique → abrir GUI, rodar comando, executar ação
- [ ] Blocos com **storage** (inventário próprio)
- [ ] Blocos com **assento** (montar em cadeira)
- [ ] Barrier blocks invisíveis (colisão sem textura)
- [ ] Portas, alavancas, botões e mesas com comportamento custom

### 7.4 Geração de mundo

- [ ] `blocks/WorldGenerator` — registro de features
- [ ] **Minérios**: altura (`min-y`/`max-y`), frequência, tamanho do veio, distribuição (uniform/triangle), mundos e biomas permitidos
- [ ] **Árvores** customizadas (tronco, folhas, formato, densidade)
- [ ] Decoração de superfície e de caverna
- [ ] Estruturas (ruínas, dungeons, edificações) com NBT
- [ ] Respeitar `blocks.world-generation: true/false`
- [ ] Integração com `LimitedRegion` (compatibilidade PluginChunkGenerator)
- [ ] Comando `/saphira block place <id>` para testar sem worldgen

### 7.5 Config

```yaml
blocks:
  enabled: true
  world-generation: true
  max-custom-blocks: 500
  persist-placed: true
  ores:
    enable: true
```

### 7.6 Aceite

- [ ] Minério customizado gera em mundo novo conforme config e dropa item custom
- [ ] Bloco colocado persiste após restart e é reconhecido como custom
- [ ] Bloco com storage/assento funciona em Paper **e** Folia
- [ ] Sem `ChunkLoad` lag: geração dentro do orçamento de 5ms/chunk

---

## 8. Fase v0.4 — Gameplay: Crafting, Mecânicas e Habilidades

> **Objetivo:** dar vida ao conteúdo — como se obtém, como se usa, o que faz.
> **Duração estimada:** 2 semanas.

### 8.1 Crafting

- [ ] `recipe/RecipeManager` — registro em massa, habilitar/desabilitar por config
- [ ] `recipe/CustomRecipe` — tipos: `SHAPED`, `SHAPELESS`, `FURNACE`, `BLASTING`, `SMOKING`, `CAMPFIRE`, `BREWING`, `SMITHING`, `STONECUTTING`
- [ ] Receitas YAML com ingredientes por id custom **ou** material vanilla
- [ ] Suporte a `exactChoice` e quantidade
- [ ] Auto-descoberta de receita no livro de receitas (opcional)
- [ ] Comando `/saphira recipe list|info|reload`
- [ ] Log de conflito (ex.: receita vanilla sobrescrita)

### 8.2 Mecânicas e triggers

- [ ] `mechanics/MechanicRegistry` — API para mecânicas plugáveis
- [ ] Triggers: `onPlace`, `onBreak`, `onUse`, `onInteract`, `onHit`, `onKill`, `onConsume`, `onCraft`, `onEquip`, `onUnequip`
- [ ] Ações: `run_command`, `give_item`, `spawn_particle`, `play_sound`, `apply_potion`, `teleport`, `message`, `title`
- [ ] Condições: permissão, mundo, bioma, tempo, chance, level
- [ ] Mecânicas prontas: `Lifesteal`, `Remember` (guardar estado), `ClickAction`, `EnchantGlow`, `Combustible`, `Smeltable`
- [ ] `Custom Mechanic API` — `Saphira.registerMechanic(id, MechanicFactory)`

### 8.3 Habilidades (abilities)

- [ ] Habilidades ativas (bind em tecla/uso) e passivas
- [ ] Cooldown, custo (mana/XP/item), tempo de conjuração
- [ ] Efeitos: projéteis, explosão, dash, escudo, invocação, buffs
- [ ] Tabela de habilidade por raridade
- [ ] `/saphira ability list|info|give`

### 8.4 Raridade, sets e encantamentos

- [ ] `Rarity` (COMUM, INCOMUM, RARO, ÉPICO, LENDÁRIO, MÍTICO) com cor + partícula
- [ ] **Sets**: bônus por peças (2/3/4), efeitos passivos, visual
- [ ] Encantamentos customizados com efeitos e `anvil` controlado
- [ ] Bloqueio de encantamento via bigorna (`disable-anvil-enchant`)
- [ ] Glow sem encantamento real (via `enchantment_glint_override`)

### 8.5 Áudio

- [ ] `sounds/SoundRegistry` + `SoundManager` (registro e reprodução posicional 3D)
- [ ] Sons por evento: uso, ataque, ambiente, UI (botão, abrir GUI, receber item), quebra
- [ ] Music discs customizados
- [ ] Jukebox customizado + hot-reload de disco
- [ ] `playSound` no resource pack (`assets/saphira/sounds.json`)
- [ ] Suporte a `.ogg` — validação e conversão avisada

### 8.6 Permissões por conteúdo

- [ ] `saphira.item.<id>` (use/craft/drop), default configurável em `permissions.default-use`
- [ ] `saphira.block.<id>` (place/break)
- [ ] Herança de `saphira.admin`
- [ ] Documentar todas as permissões no README automaticamente

### 8.7 Aceite

- [ ] Crafting das 9 categorias funcionando com itens custom
- [ ] Uma habilidade ativa + um set com bônus completos e testados
- [ ] Som 3D posicional audível com atenuação correta
- [ ] Testes unitários para parse de receitas e avaliador de condições

---

## 9. Fase v0.5 — Modelos 3D, Texturas e Recursos Visuais

> **Objetivo:** o que o jogador vê. Modelos, texturas HD/animated/emissivas.
> **Duração estimada:** 2–3 semanas.

### 9.1 Modelos

- [ ] `models/ModelManager` + `models/ModelLoader`
- [ ] Suporte a JSON de modelo vanilla (`elements`, `textures`, `display`)
- [ ] **ItemModel** (1.21.4+ `item_model` component) — sem depender de CMD onde disponível
- [ ] Retrocompatibilidade: gerar CMD + override quando `item_model` indisponível
- [ ] Modelos de **armadura** (camada custom por set)
- [ ] Modelos de **item na mão** (first/third person via `display`)
- [ ] Modelos via **Display Entities** (para móveis/animações, ponte com v0.6)

### 9.2 Texturas

- [ ] `textures/TextureManager` — catálogo, cache, resolução por id
- [ ] Resoluções 16x → 512x com validação de tamanho
- [ ] **Texturas animadas**: aceitar GIF/strip e gerar `.mcmeta` (`animation` com frametime/interpolate)
- [ ] **Texturas emissivas** — camada `_e` + suporte a shader de emissão conforme disponibilidade
- [ ] Conversão/otimização de PNG (strip de metadata, validação de canal alfa)
- [ ] Detecção de textura faltante → gera placeholder e avisa o admin

### 9.3 Custom fonts e glyphs

- [ ] `font/` com provider `bitmap` (gerado) e `ttf` (opcional)
- [ ] Recorte automático em `chars` sequenciais (evitar colisão de PUA)
- [ ] Verificação de limite de PUA e migração para plano suplementar se necessário

### 9.4 Resource pack industrial

- [ ] `ResourcePackGenerator` como pipeline: coletar → merge → zipar → hash
- [ ] `pack.mcmeta` com `supported_formats` (range) e `pack_format` 1.21.8
- [ ] Merge de packs parciais (MultiPack) — um pack por categoria/pack de conteúdo
- [ ] Zip final em `resource-pack/Saphira-RP.zip`
- [ ] Host: `self` (servir local) / `external` (URL) / `geyser` (v0.8)
- [ ] `pack.sha1` calculado e exposto para `Player#setResourcePack`
- [ ] Cache de geração (só regenera o que mudou)

### 9.5 Aceite

- [ ] Item com modelo 3D próprio renderiza no inventário, mão e chão
- [ ] Textura animada roda com frametime correto
- [ ] Pack de 256x é gerado, zipado e aplicado sem erro no cliente
- [ ] Tempo de geração do pack < 3s para 500 itens + 200 blocos

---

## 10. Fase v0.6 — Furniture (Móveis)

> **Objetivo:** sistema de móveis completo (estático, animado, assento, storage).
> **Duração estimada:** 1–2 semanas.

- [ ] `furniture/FurnitureRegistry` + `FurnitureManager`
- [ ] Móveis **estáticos** (ItemDisplay/BlockDisplay nos 3 eixos)
- [ ] Móveis **animados** (keyframes de transformação)
- [ ] Móveis com **assento** (entidade invisível + mount/dismount seguro)
- [ ] Móveis com **storage** (inventário persistente por posição)
- [ ] Móveis com **jukebox** integrado
- [ ] Móveis com **luz** (light block / glow)
- [ ] Rotação (45°/90°) e posicionamento preciso em relação ao jogador
- [ ] Colisão opcional (hitbox configurável)
- [ ] Drops customizados ao quebrar
- [ ] Persistência e restauração em restart/chunk reload
- [ ] `/saphira furniture give|place|remove|list`
- [ ] Limpeza de entidades órfãs (anti-duplicação)
- [ ] Compatibilidade Folia (entidades por região)

### Aceite
- [ ] Cadeira com assento funcional e drop correto
- [ ] Baú-móvel com storage persistente
- [ ] 100 móveis em um chunk sem queda de TPS

---

## 11. Fase v0.7 — Mobs, Entidades e Integrações

> **Objetivo:** conectar o Saphira ao ecossistema de plugins e expandir para mobs.
> **Duração estimada:** 1–2 semanas.

### 11.1 Integrações (soft-depend)

- [ ] `integration/` com detecção via `PluginManager`/`isPluginEnabled`
- [ ] **PlaceholderAPI** — placeholders `%saphira_item_id%`, `%saphira_emoji_count%`, `%saphira_rarity%`
- [ ] **ModelEngine** — modelos de mob customizados
- [ ] **MythicMobs** — drops, skills e itens cruzados
- [ ] **MythicCrucible** — itens cruzados
- [ ] **MMOItems** — conversão/migração bidirecional de itens
- [ ] **Geyser** — ponte para v0.8
- [ ] **Folia** — validação contínua de scheduler
- [ ] Anti-cheat: não quebrar registro de dano/interação (testar com plugins populares)
- [ ] `/saphira integrations` — mostra o que foi detectado

### 11.2 Mobs e entidades

- [ ] `entities/EntityRegistry` — mobs customizados (stats, drops, IA, nome, som)
- [ ] **Armadura customizada em mobs** (1.21.2+)
- [ ] **Bosses** customizados (barra de boss, fases, skills)
- [ ] Entidades animadas customizadas (via ModelEngine quando presente)
- [ ] Spawn controlado (bioma, luz, horário, taxa)
- [ ] `/saphira mob spawn <id>`

### 11.3 Emotes (mecânica de animação de jogador)

- [ ] Player emotes estilo Fortnite (sequências de pose/itens)
- [ ] `/emote <id>` + menu de emotes
- [ ] Permissões e cooldown

### Aceite
- [ ] Servidor com PAPI + MythicMobs + ModelEngine liga sem erro e as integrações aparecem em `/saphira integrations`
- [ ] Boss customizado spawna, tem fases e dropa item custom
- [ ] Emote reproduz animação e termina sozinho sem travar o jogador

---

## 12. Fase v0.8 — GUI, HUD e Bedrock (Geyser)

> **Objetivo:** interface de administração e experiência Bedrock nativa.
> **Duração estimada:** 2 semanas.

### 12.1 GUI

- [ ] `gui/AdminGUI` — hub com abas: Itens, Blocos, Móveis, Emojis, Receitas, Sons, Config
- [ ] CRUD completo por GUI (criar/editar/duplicar/deletar)
- [ ] Editor visual de nome/lore/material/CMD/raridade
- [ ] Pré-visualização do item renderizado
- [ ] `gui/ItemSelectorGUI` — para escolher item em receitas
- [ ] Paginação, busca e ordenação em todas as listas
- [ ] `gui/holder` próprio (InventoryHolder) para toda GUI (resolve D4 definitivamente)
- [ ] Ações de clique centralizadas (`ClickAction` handler)
- [ ] Inventário criativo customizado (opcional) com itens do Saphira
- [ ] `/saphira gui` abre o hub; `/saphira gui items` abre direto em itens

### 12.2 HUD

- [ ] `hud/HudManager` — overlays por jogador (barra de vida/mana/cooldown de habilidade)
- [ ] Uso de ActionBar/BossBar/Title conforme contexto
- [ ] Toggle por jogador (`/saphira hud on|off`) persistido
- [ ] Integração com habilidades da v0.4 (cooldown na tela)

### 12.3 Bedrock / Geyser

- [ ] Detecção de jogador Bedrock (via Geyser API ou UUID prefix `00000000-0000-0000-…`)
- [ ] **Formulários nativos** (`SimpleForm`, `CustomForm`, `ModalForm`) para GUI/HUD no Bedrock
- [ ] Fix de transparência para packs no Bedrock (`bedrock.fix-transparency`)
- [ ] Distribuição de resource pack via Geyser (`resource-pack.distribution: geyser`)
- [ ] Mapeamento de itens: garantir que CMD/`item_model` renderize no Bedrock (`mappings`)
- [ ] Aviso claro quando um recurso não é suportado no Bedrock

### Aceite
- [ ] Admin cria um item inteiro pela GUI, sem editar YAML
- [ ] Jogador Bedrock vê HUD e abre menus via formulário nativo
- [ ] Pack aplicado automaticamente para Bedrock e Java

---

## 13. Fase v0.9 — Emojis Avançados, Emotes e Texto

> **Objetivo:** fechar o sistema de emojis/chat e polir texto.
> **Duração estimada:** 1 semana.

- [x] **Emojis em placas** (`signs-enabled`) — quando habilitado no config
- [x] **Emojis em livros** (`books-enabled`)
- [ ] **Emojis em hologramas** (integração com plugin de holograma)
- [ ] **Emojis em nomes de bigorna**
- [ ] Emojis **animados** de verdade (`.mcmeta` + provider correto)
- [ ] Emojis com **glow** (camada emissiva)
- [ ] **Favoritos persistentes** por jogador (resolve D8) + GUI de favoritos
- [ ] **Anti-spam** real: limite por mensagem, cooldown, filtro de flood
- [x] Categorias personalizadas persistentes (criar/excluir/mover) e busca avançada por nome/id/`code:`/categoria (`/saphira search`)
- [x] Nomes personalizados por emoji (sem conflito com id/código/nome de outro emoji)
- [x] Emojis no TAB (`tab.enabled`, cabeçalho/rodapé configuráveis, `:codigo:` e `%img_<emoji>%`, Folia-safe)
- [x] Formatação de chat customizada e/ou integração com plugin de chat (nChat + PlaceholderAPI + `%img_%`)
- [ ] Migração segura de PUA: se passar do plano 0xE000–0xF8FF, usar plano suplementar 15
- [x] `/saphira emoji add|remove|name|category|uncategory` e `/saphira category create|delete|list` — CRUD de emoji por comando
- [ ] `/saphira emoji edit` (tamanho/ascent/glow/permissão) e `/saphira emoji import`/export JSON de packs de emojis

### Aceite
- [ ] `:checkered:` funciona no chat, placa, livro e bigorna
- [ ] 200 emojis sem colisão de caractere e com pack válido
- [ ] Favoritos sobrevivem a restart

---

## 14. Fase v1.0 — Performance, Estabilidade e Release

> **Objetivo:** versão de produção, estável, documentada e rápida.
> **Duração estimada:** 2 semanas.

### 14.1 Performance

- [ ] Carregamento **assíncrono** de itens/blocos/texturas (`performance.async-loading`)
- [ ] Cache de texturas e de item stacks (`performance.cache-textures`, `max-cache-size`)
- [ ] Cache de `CustomItem` → `ItemStack` (com invalidação em reload)
- [ ] Evitar recriar `ItemStack` em hot path (listener de inventário)
- [ ] Profiling com Spark: alvo de **< 1ms de impacto médio por tick**
- [ ] Teste de carga: 1000 itens, 500 blocos, 300 móveis, 20 jogadores
- [ ] Modo "lazy load" por categoria/mundo
- [ ] Benchmarks documentados no README

### 14.2 Estabilidade

- [ ] `/saphira reload` **hot reload completo** sem restart (itens, blocos, receitas, sons, pack, emojis)
- [ ] Reload transacional: em caso de erro, mantém o estado anterior
- [ ] Validação de schema de todo YAML com relatório de erros por arquivo/linha
- [ ] Backup automático de configs antes de reload
- [ ] Testes de integração com MockBukkit cobrindo os fluxos principais
- [ ] Cobertura de testes ≥ 70%
- [ ] Zero warnings de deprecation no build

### 14.3 Documentação

- [ ] `docs/` completa: instalação, config, itens, blocos, móveis, receitas, sons, emojis, API
- [ ] Javadoc publicado (GitHub Pages)
- [ ] Guia de integração para devs (`Saphira.itemBuilder()`, eventos, API)
- [ ] Exemplos prontos: `example-pack/` com itens, bloco, móvel, receita, emoji
- [ ] Wiki com FAQ e troubleshooting
- [ ] Vídeo/GIF de demonstração no README

### 14.4 Release

- [ ] Congelar API pública (`api/` versionada com `@ApiStatus.Internal` interno)
- [ ] SemVer a partir da 1.0
- [ ] `plugin.yml` com `api-version`, `folia-supported: true`, `softdepend` corretos
- [ ] Changelog (`CHANGELOG.md`) e tags no git
- [ ] Pipeline de release: build → testes → jar → GitHub Release
- [ ] Teste em Paper **e** Folia (mínimo 1.21.8), Java 21
- [ ] Checklist de segurança: sem `System.exit`, sem I/O em main thread, sem reflection frágil

### 14.5 Aceite final

- [ ] `./gradlew clean build` → JAR + javadoc + sources sem erro
- [ ] Nenhum erro/exception no console em ciclo completo (start → uso → reload → stop)
- [ ] `/saphira reload` reflete alteração de YAML em < 2s
- [ ] Todos os itens da matriz da [§16](#16-cobertura-de-features-vs-concorrentes) marcados como entregues ou explicitamente fora de escopo

---

## 15. Backlog (Pós-1.0 e Ideias)

Ordenado por valor/risco. Nada aqui entra antes da v1.0.

- [ ] **Líquidos customizados** (água/lava texturizada, física própria)
- [ ] **Fogo colorido** e fogos de artifício customizados
- [ ] **Wings / Hats** (cosméticos equipáveis)
- [ ] **Veículos customizados** (carro, avião, barco com física)
- [ ] **Combustível** para veículos/máquinas
- [ ] **Biomas customizados** (experimental)
- [ ] **Pisos e vasos/plantas decorativas** (environment)
- [ ] **Core Shaders support** (experimental, alto risco de quebra)
- [ ] **Scripting** JavaScript/Kotlin por conteúdo
- [ ] **VS Code extension** (schema de YAML + autocomplete)
- [ ] **MultiPack** granular por mundo/região
- [ ] **Dialogs / NPC conversations** e **Vendors**
- [ ] **Addons oficiais**: Scaffolding, Carpentry, Creative Inventory, BedrockGen
- [ ] **Default Pack** com conteúdo pronto (itens/blocos base)
- [ ] **API de eventos** para outros plugins reagirem a mudanças do registry
- [ ] **Dashboard web** de administração (opcional, longe)
- [ ] **Suporte a versões futuras** (1.22+) via camada de compat

---

## 16. Cobertura de Features vs. Concorrentes

Mapeamento direto com [`FEATURES_COMPARISON.md`](FEATURES_COMPARISON.md) (118 features de mercado; Saphira tem 10 hoje).

| Categoria | Itens de mercado | Saphira hoje | Meta v1.0 | Fase |
|-----------|:----------------:|:------------:|:---------:|------|
| Custom Items | 18 | 0 | 18 | v0.2 |
| Custom Blocks | 9 | 0 | 9 | v0.3 |
| Furniture | 8 | 0 | 8 | v0.6 |
| Mobs & Entities | 7 | 0 | 5 | v0.7 |
| Emotes & Emojis | 6 | 0 | 6 | v0.9 / v0.7 |
| Vehicles | 5 | 0 | 0 (backlog) | pós-1.0 |
| Audio & Sounds | 4 | 1 | 4 | v0.4 |
| Armor | 7 | 0 | 5 | v0.2 / v0.5 |
| GUI & HUD | 4 | 1 | 4 | v0.8 |
| World Generation | 4 | 0 | 3 | v0.3 |
| Efeitos Especiais | 4 | 1 | 2 | v0.5 |
| Mechanics | 8 | 0 | 8 | v0.4 |
| Glyphs & Text | 4 | 1 | 3 | v0.5 / v0.9 |
| Environment | 4 | 0 | 2 | v0.3 / v0.6 |
| Recipes | 5 | 0 | 5 | v0.4 |
| Compatibility | 7 | 2 | 7 | v0.7 / v0.8 |
| Developer Tools | 7 | 3 | 7 | v0.5 / v1.0 |
| Addons | 7 | 0 | 2 | pós-1.0 |
| **TOTAL** | **118** | **10** | **~100** | — |

**Diferenciais exclusivos da Saphira** (que os concorrentes não têm): sistema de **emojis nativo**, suporte **Folia**, **Bedrock nativo** via Geyser, e arquitetura **config-first + GUI + API** unificada.

---

## 17. Arquitetura Alvo

### 17.1 Estrutura de pacotes

```
dev.EfraGroup.saphira
├── Saphira.java                  # bootstrap, ciclo de vida, reload
├── api/                          # API pública estável (v1.0)
│   ├── SaphiraApi.java
│   ├── events/                   # SaphiraReloadEvent, SaphiraItemPreBuildEvent...
│   └── builder/                  # ItemBuilder, BlockBuilder, FurnitureBuilder
├── bootstrap/                    # carregamento, ordem de init, migrações
├── registry/                     # Registry<T> genérico + RegistryManager
├── content/                      # modelos de dados (records quando possível)
│   ├── item/       CustomItem, Rarity, ItemCategory, ItemType
│   ├── block/      CustomBlock, BlockProperty, LootTable
│   ├── furniture/  CustomFurniture, SeatSpec, StorageSpec
│   └── entity/     CustomMob, CustomBoss
├── items/          ItemRegistry, ItemFactory, types/
├── blocks/         BlockRegistry, BlockPlacementTracker, WorldGenerator
├── furniture/      FurnitureRegistry, FurnitureManager, FurnitureEntity
├── entities/       EntityRegistry, BossManager
├── mechanics/      MechanicRegistry, Mechanic, Trigger, Action, Condition
├── recipe/         RecipeManager, CustomRecipe, RecipeType
├── emoji/          EmojiRegistry, EmojiManager, EmojiUtils
├── resource/       ResourcePackGenerator, PackPipeline, PackHost
├── textures/       TextureManager, AnimatedTexture, EmissiveTexture
├── models/         ModelManager, ModelLoader, ItemModelResolver
├── sounds/         SoundRegistry, SoundManager
├── gui/            AdminGUI, ItemSelectorGUI, EmojiGUI, holder/, action/
├── hud/            HudManager, HudProvider
├── integration/    PlaceholderHook, MythicMobsHook, ModelEngineHook, GeyserHook
├── listener/       ChatListener, ItemListener, BlockListener, FurnitureListener
├── commands/       SaphiraCommand, subcommands/
├── config/         ConfigManager, Messages, ConfigValidator, migrations/
└── util/           ItemUtils, TextUtils, SchedulerUtils (Folia), Json/Yaml helpers
```

### 17.2 Fluxo de carga (v1.0)

```
onEnable
  └─ ConfigManager (valida + migra)
       └─ RegistryManager
            ├─ async: ItemRegistry.load()      ─┐
            ├─ async: BlockRegistry.load()      │  threads
            ├─ async: FurnitureRegistry.load()  │  separadas
            ├─ async: SoundRegistry.load()      │
            ├─ async: EmojiRegistry.load()     ─┘
            ├─ deps: resolve templates/refs entre registries
            ├─ TextureManager.scan()
            ├─ ModelManager.scan()
            ├─ RecipeManager.register()  (main thread)
            └─ ResourcePackGenerator.build()  (async) → zip + sha1
  └─ GUI / HUD / Listeners / Commands
  └─ Integration hooks (soft)
```

### 17.3 Principais decisões

| Decisão | Escolha | Motivo |
|---------|---------|--------|
| Identidade | PDC (`saphira:id`) + material | Sobrevive a rename, seguro |
| Serialização | YAML para conteúdo, PDC para itens em runtime | Editável + leve |
| Scheduler | `SchedulerUtils` abstraindo FoliaLib/Paper | Folia-safe por padrão |
| Pack | Zip único com merge + MultiPack opcional | Simples de hospedar |
| Texto | Adventure/MiniMessage | Moderno, sem cor legada |
| API | Interfaces + eventos, sem expor internos | SemVer estável |
| Config | Schema + validador + migração versionada | Upgrade sem quebrar servidor |

---

## 18. Requisitos Não-Funcionais

| Categoria | Requisito | Alvo | Verificação |
|-----------|-----------|------|-------------|
| **Performance** | Impacto por tick em servidor cheio | < 1 ms | Spark |
| Performance | Geração do resource pack (500 itens) | < 3 s | benchmark |
| Performance | Carregamento inicial de registries | < 2 s (async) | log/timer |
| Performance | Memória por 1000 itens em cache | < 50 MB | JVM profiler |
| **Escalabilidade** | Itens / blocos / móveis suportados | 2000 / 1000 / 500 | teste de carga |
| **Confiabilidade** | Reload sem erro em config inválida | 100% (mantém estado) | teste |
| Confiabilidade | Zero perda de dados de blocos/móveis colocados | 100% após restart | teste |
| **Compatibilidade** | Paper 1.21.8+, Folia 1.21.8+, Java 21 | ✅ | CI + teste manual |
| Compatibilidade | Bedrock via Geyser | ✅ | teste manual |
| Compatibilidade | Soft-depend sem erro quando ausente | ✅ | matrix de teste |
| **Segurança** | Sem I/O de disco na main thread (após load inicial) | 100% | code review |
| Segurança | IDs sanitizados, sem path traversal | ✅ | testes |
| **Usabilidade** | Criar item 100% via GUI sem YAML | ✅ | teste manual |
| Usabilidade | Mensagens em pt_BR (i18n preparada) | ✅ | review |
| **Manutenibilidade** | Cobertura de testes | ≥ 70% | CI |
| Manutenibilidade | Sem warnings de deprecation | 0 | build |
| **Documentação** | Toda feature documentada + exemplo | 100% | review |

---

## 19. Riscos e Mitigações

| # | Risco | Prob. | Impacto | Mitigação |
|---|-------|:-----:|:-------:|-----------|
| R1 | API do Paper muda entre versões (componentes de item, modelos) | Alta | Alto | Camada de compat + testes em múltiplas versões |
| R2 | Folia quebra código assíncrono/entidades | Média | Alto | `SchedulerUtils` obrigatório; testes contínuos em Folia |
| R3 | Resource pack grande demais / cliente rejeita | Média | Alto | MultiPack, compressão, validação de tamanho, cache |
| R4 | Colisão de caracteres PUA entre emojis/packs | Média | Médio | Alocador central de faixas + verificação |
| R5 | Colisão de Custom Model Data | Alta | Médio | Alocador com faixa configurável + detecção |
| R6 | Conflito com plugins que gerenciam inventário/integridade | Média | Médio | PDC, prioridade de evento, soft-depend |
| R7 | Escopo cresce demais (118 features) | Alta | Alto | Fases com escopo fechado; backlog explícito |
| R8 | Sem testes → regressões | Alta | Alto | v0.1.1 com JUnit/CI antes de features |
| R9 | Geyser não renderiza CMD/modelos | Média | Médio | Fallback (mappings + aviso), testar cedo na v0.8 |
| R10 | Dependência de ModelEngine/MythicMobs | Média | Baixo | Integração opcional, nunca obrigatória |
| R11 | Persistência de blocos/móveis em mundo grande | Média | Médio | Indexação por chunk + DB local (SQLite/JSON chunk-based) |
| R12 | Regressão de performance com caches mal invalidados | Média | Alto | Cache com versão de registry + teste de carga |

---

## 20. Definition of Done (por fase)

Uma fase só é considerada **concluída** quando:

1. ✅ **Todos** os itens do escopo estão implementados (não há "stub" ou `TODO` no código entregue).
2. ✅ `./gradlew clean build` passa sem erro e sem warnings de deprecation.
3. ✅ Testes unitários das novas classes passam e a cobertura não cai.
4. ✅ Funciona em **Paper 1.21.8** e **Folia 1.21.8** (ou a limitação é documentada).
5. ✅ `README.md` e `docs/` atualizados com o que foi entregue.
6. ✅ `config.yml` documentado com valores padrão e comentários.
7. ✅ Exemplo de uso adicionado (`example-pack/` ou YAML de exemplo).
8. ✅ Logs do plugin claros: sem warning/erro em ciclo ligar → usar → reload → desligar.
9. ✅ Sem I/O de disco bloqueante introduzido na main thread.
10. ✅ Entrada registrada em `CHANGELOG.md`.

---

## 21. Convenções de Desenvolvimento

### 21.1 Código

- Java 21; usar `record` para modelos imutáveis e `switch` com padrões quando ajudar.
- Pacote base: `dev.EfraGroup.saphira` (manter por compatibilidade, apesar do padrão não-idiomático).
- Nomes de classe/método em inglês; mensagens e comentários de usuário em pt-BR.
- Nada de `§` em código novo — usar Adventure/MiniMessage.
- Nada de `Bukkit.getScheduler()` direto em código novo — usar `SchedulerUtils`.
- Não expor classes internas na API pública.

### 21.2 Configs e dados

- Todo YAML de conteúdo tem `id` obrigatório e é validado contra schema.
- Todo arquivo de dados tem versão (`data-version`) para migração.
- IDs: `[a-z0-9_]{1,48}`, minúsculo, sem espaço.

### 21.3 Git

- Branches: `main` (estável) + `feat/*`, `fix/*`, `chore/*`.
- Commits no padrão `tipo: descrição` (`feat`, `fix`, `docs`, `refactor`, `test`, `chore`).
- PR com descrição, checklist da Definition of Done e screenshot/GIF quando for visual.
- CI obrigatória verde antes de merge.

### 21.4 Testes

- JUnit 5 + MockBukkit.
- Testar lógica pura (parsers, alocadores, avaliadores) com testes rápidos.
- Testes de integração para registrar/remover conteúdo e reload.
- Nenhum teste depende de rede ou servidor real.

---

## 📌 Próximos Passos Imediatos

Ordem recomendada de execução a partir de hoje:

1. **v0.1.1** — corrigir D1 (`gradle-wrapper.jar` + `.gitignore`), migrar para `AsyncChatEvent`, GUI via `InventoryHolder`, testes + CI.
2. **v0.2** — `ItemRegistry` + `ItemBuilder` + PDC + `ItemUtils` + `/saphira give` real.
3. **v0.2** — resource pack de itens (model override + zip + hash).
4. Testar o pack em cliente 1.21.8 real antes de seguir para blocos.

> Sempre concluir a **Definition of Done** da fase antes de abrir a próxima.

---

<div align="center">

**[Wolf Network](https://wolfnetwork.com.br)** • **[GitHub](https://github.com/EfraGamer300/Saphira)**

*Roadmap vivo — atualizar a cada fase concluída.*

</div>
