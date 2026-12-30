# aSell

Plugin de venda rápida de minérios e plantações para servidores **Paper 1.21+**, integrado ao **aEconomy**, **aFarm** e **aCompactar**.

---

## Funcionalidades

- **Comando único `/vender`:** vende todos os minérios e plantações elegíveis do inventário em um único comando.
- **Menu interativo (`/vender menu`):** interface GUI com dois modos alternáveis:
  - **Vender Automático:** vende itens elegíveis instantaneamente ao coletá-los do chão, exibindo o ganho na action bar (`+$valor (Qx)`).
  - **Vender com Shift:** vende todo o inventário automaticamente ao agachar (modo silencioso quando não há itens para vender).
- **Integração nativa com `aFarm` e `aCompactar` (via PDC):**
  - Vende itens especiais colhidos no `aFarm` (`afarm:crop_item`).
  - Vende itens compactados do `aCompactar` multiplicando o preço unitário pelo valor armazenado em `acompactar:amount` (ex.: 1 item com `2304x` vende tudo de uma vez).
  - **Proteção automática:** nunca vende sementes customizadas (`afarm:seeds`) nem ferramentas de farm (`afarm:tool_id`).

---

## Requisitos

- **Java:** 21+
- **Servidor:** Paper 1.21+
- **Obrigatório:** [aEconomy](https://github.com/airton-web/aEconomy) (`depend`)
- **Compatível (opcional):** `aFarm`, `aCompactar`

---

## Comandos e Permissões

| Comando | Aliases | Uso | Permissão | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `/vender` | `/sell`, `/vendas` | `/vender` | `asell.vender` | Vende todos os itens vendáveis do inventário. |
| `/vender menu` | `/sell menu` | `/vender menu` | `asell.vender` | Abre o menu para ativar/desativar Vender Automático e Vender com Shift. |

> A permissão `asell.vender` vem habilitada por padrão (`default: true`).

---

## Tabela de Preços Padrão (`Prices.java`)

### Minérios
| Item | Preço (coins) |
| :--- | ---: |
| `COAL` | 1.0 |
| `COPPER_INGOT` | 5.0 |
| `IRON_INGOT` | 10.0 |
| `GOLD_INGOT` | 20.0 |
| `LAPIS_LAZULI` | 30.0 |
| `REDSTONE` | 40.0 |
| `QUARTZ` | 50.0 |
| `AMETHYST_SHARD` | 60.0 |
| `DIAMOND` | 70.0 |
| `EMERALD` | 80.0 |
| `NETHERITE_INGOT` | 90.0 |

### Plantações
| Item | Preço (coins) |
| :--- | ---: |
| `WHEAT`, `CARROT`, `POTATO`, `BEETROOT`, `CACTUS` | 1.0 |
| `MELON_SLICE`, `BAMBOO` | 0.5 |
| `SUGAR_CANE` | 1.5 |
| `PUMPKIN`, `COCOA_BEANS` | 2.0 |
| `NETHER_WART` | 3.0 |

---

## Como compilar

Certifique-se de ter o `aEconomy` instalado no seu repositório Maven local (`mvn install` no projeto `aEconomy`), então execute:

```bash
mvn clean package
```

O JAR gerado ficará em `target/aSell.jar`.

---

## Estrutura do Projeto

```text
src/main/java/io/github/airtonweb/asell/
├── aSell.java          # Classe principal e integração com aEconomy
├── Prices.java         # Tabela de preços de minérios e plantações
├── SellMenu.java       # Menu GUI, Auto-Sell, Shift-Sell e leitura PDC (aFarm/aCompactar)
└── VenderCommand.java  # Executor e TabCompleter do /vender
```
