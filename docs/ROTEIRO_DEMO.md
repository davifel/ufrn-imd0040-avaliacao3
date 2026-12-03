# Roteiro da demonstração ao vivo

Ordem pedida no enunciado: **Diagrama → Sistema funcionando → Situações de risco → Código**.

Antes de começar (dados limpos, horário e oferta previsíveis):

```bash
make clean
CINEMA_AGORA=10:00 CINEMA_OFERTA=sempre make run
```

> O mesmo roteiro roda sozinho com `make demo`; `make smoke` confere cada marco.

## 1. Diagrama (≈2 min)
Abrir `docs/diagrama_uml.md` no GitHub e mostrar as três hierarquias
(`Usuario`, `Sala`, `Pagamento`), a composição `Filme 1 — 0..* Sala`, a
`Compra` no centro e a máquina de estados no fim do arquivo.

## 2. Sistema funcionando

| Passo | Entrada | O que mostrar |
|---|---|---|
| Cadastro com senha curta | `1`, nome, e-mail, `12`, `0` | `DadosInvalidosException`: validação com exceção |
| Cadastro válido | `1`, Maria Silva, maria@email.com, maria123, `1`, `3` | até 2 gêneros |
| Login errado / certo | `2` … | `AutenticacaoException`; perfil Cliente |
| Recomendações | `3` | filtra pelos gêneros favoritos (polimorfismo de `Usuario`) |
| Cliente tenta administrar | `9` | `AcessoNegadoException` (autorização) |
| Comprar 50 na D-BOX | `4`, `1`, `2`, `50` | `LugaresInsuficientesException` e compra cancelada |
| Comprar 2 na D-BOX | `4`, `1`, `2`, `2`, `s`, `s`, refri P, `0`, cartão 3x | oferta de combo, preço polimórfico, cartão +3% |
| Estornar | `8`, id | transição PAGA → ESTORNADA, assentos devolvidos |
| VIP à vista + lanche avulso | `4` … / `5` … | VIP c/ atendimento, à vista −10% |
| Admin | logout, `2`, admin@cinema.com, admin123, `9` | menu de administração |
| D-BOX para Drama | `6` … tipo 3 | `SalaIncompativelException` |
| Sessão às 19:00 na sala 1 | `6` … | `ConflitoDeHorarioException` (duração + limpeza) |
| Voltar status | `4`, `1`, `1` | `TransicaoInvalidaException` |
| Remover sessão vendida | `7`, `2`, `3` | regra de sessão com vendas |
| Combo caro / combo válido | `9` … | combo precisa ser vantajoso |
| Relatório | `13` | ocupação + faturamento |
| Persistência | sair e rodar `make run` de novo | dados recarregados de `data/` |

Extra, para mostrar a **sessão em andamento**:

```bash
CINEMA_AGORA=18:30 make run   # admin → 9 → 7 → filme 1, sessão 1  ⇒ SessaoEmAndamentoException
```

## 3. Situações de risco
Seguir a seção do README. Para cada uma, abrir o método citado
(`Sala.reservar`, `Repositorio.salvar`, `Cinema.estornarCompra`,
`Lanchonete.alterarPreco`, `PagamentoCartao.valorParcela`).

## 4. Código
- `Compra`: tabela `TRANSICOES` (estado dinâmico).
- `Sala` e subclasses: `precoIngresso()`, `aceita()`, `elegivelOfertaCombo()`.
- `Cinema.estornarCompra`: interação entre `Usuario`, `Compra`, `Ingresso` e `Sala`.
- `Aplicacao.executar`: tratamento único de `CinemaException`.
- `make test`: 18 testes de regras.
