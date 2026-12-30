# aSell

Plugin de venda rápida de minérios e plantações para servidores **Paper 1.21+**, no estilo visual do **aCore** (Small Caps + degradês MiniMessage), integrado ao **aEconomy**, **aFarm** e **aCompactar**.

---

## Funcionalidades

- **Comando único `/vender`:** vende todos os minérios e plantações elegíveis do inventário em um único comando, com valores formatados via `MoneyFormat` (`1.5K`, `2M`, etc.).
- **Menu interativo (`/vender menu`):** interface GUI de 27 slots com 3 opções:
  - **Vender Automático:** vende itens automaticamente ao coletar do chão (`EntityPickupItemEvent`) **e** em checagem periódica do inventário (ideal para itens entregues direto pelo `aFarm`), exibindo o ganho na action bar.
  - **Vender Agora:** exibe prévia ao vivo da quantidade de itens vendáveis, valor estimado e multiplicador ativo; clique para vender tudo na hora.
  - **Vender com Shift:** vende todo o inventário automaticamente ao agachar (modo silencioso quando não há itens para vender).
- **Multiplicadores por permissão:** configure bônus de venda em `config.yml` (ex.: `asell.mult.vip: 1.25`, `asell.mult.mvp: 1.5`, `asell.mult.elite: 2.0`) — o plugin aplica automaticamente o maior multiplicador que o jogador possuir.
- **100% configurável (`config.yml` e `messages.yml`):** preços, moeda do `aEconomy`, multiplicadores, Small Caps e todas as mensagens (incluindo o menu) recarregáveis com `/asell reload`.
- **Integração nativa com `aFarm` e `aCompactar` (via PDC):**
  - Vende itens especiais colhidos no `aFarm` (`afarm:crop_item`).
  - Vende itens compactados do `aCompactar` multiplicando o preço unitário por `acompactar:amount` (ex.: 1 item com `2304x` vende tudo de uma vez).
  - **Proteção automática:** nunca vende sementes (`afarm:seeds`), ferramentas (`afarm:tool_id`) nem livros de encantamento (`afarm:book_enchant`) do `aFarm`.

---

## Requisitos

- **Java:** 21+
- **Servidor:** Paper 1.21+
- **Obrigatório:** [aEconomy](https://github.com/airton-web/aEconomy) (`depend`)
- **Compatível (opcional):** [aFarm](https://github.com/airton-web/aFarm), [aCompactar](https://github.com/airton-web/aCompactar)

---

## Comandos e Permissões

| Comando | Aliases | Uso | Permissão | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `/vender` | `/sell`, `/vendas` | `/vender` | `asell.vender` | Vende todos os itens vendáveis do inventário. |
| `/vender menu` | `/sell menu` | `/vender menu` | `asell.vender` | Abre o menu interativo de venda (Auto-Sell, Vender Agora e Shift-Sell). |
| `/asell reload` | — | `/asell reload` | `asell.admin` | Recarrega `config.yml`, `messages.yml`, preços e multiplicadores. |

> `asell.vender` vem habilitada por padrão (`default: true`); `asell.admin` tem `default: op`.

---

## Configuração (`config.yml`)

- **`small-caps.enabled`:** ativa ou desativa a fonte Small Caps.
- **`options.currency`:** moeda do `aEconomy` usada nos pagamentos (padrão: `coins`).
- **`options.auto-interval-ticks`:** intervalo da checagem do Vender Automático no inventário (padrão: `40` = 2s).
- **`multipliers`:** permissões e multiplicadores de venda.
- **`prices`:** preço unitário de cada `Material` (minérios e plantações).

---

## Como compilar

Instale o `aEconomy` no repositório Maven local (`mvn clean install` no projeto `aEconomy`) e execute:

```bash
mvn clean package
```

O JAR gerado ficará em `target/aSell.jar`.

---

## Estrutura do Projeto

```text
src/main/java/io/github/airtonweb/asell/
├── aSell.java          # Classe principal, /asell reload e integração com aEconomy
├── Messages.java       # Leitor de messages.yml com merge automático de defaults
├── Prices.java         # Tabela de preços e multiplicadores por permissão
├── SellMenu.java       # Menu GUI, Auto-Sell, Shift-Sell e leitura PDC (aFarm/aCompactar)
├── TextUtil.java       # Small Caps + MiniMessage + Hex/Legado
└── VenderCommand.java  # Executor e TabCompleter do /vender
```
