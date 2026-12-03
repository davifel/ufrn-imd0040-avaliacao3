# Cinema POO

| Nome | Matrícula |
|------|-----------|
| Davi Andrade Trindade | 20250033320 |
| Davi Felipe de Macedo Pinheiro | 20240001420 |
| Gabriel Bruno dos Santos Borges | 20240001331 |

**Repositório:** https://github.com/davifel/ufrn-imd0040-avaliacao3/tree/main

Trabalho da **Unidade 03** de Linguagem de Programação II (IMD0040) — UFRN.
Aplicação de console que gerencia um cinema (filmes, sessões, venda de
ingressos, lanchonete, combos e compras) com foco em **Programação Orientada a
Objetos**.

> Linguagem: **Java 17+** (somente biblioteca padrão, sem dependências externas).

## Como executar

Requer JDK 17 ou superior (testado no 21).

```bash
make run          # compila em out/ e inicia o menu
```

Sem `make`:

```bash
javac -encoding UTF-8 -d out $(find src -name '*.java')
java -cp out cinema.Main
```

Na primeira execução são criados filmes, sessões e um combo de exemplo. Os
dados são salvos em `data/*.txt` após cada operação e recarregados
automaticamente na próxima execução.

**Acesso administrativo predefinido:** `admin@cinema.com` / `admin123`.
Clientes se cadastram pelo menu inicial.

Funcionou apenas selecionar a pasta dentro do IntelliJ para criar o ambiente de testes.

### Testes e demonstração

```bash
make test         # 19 testes das regras de negócio (tests/cinema/TesteRegras.java)
make smoke        # E2E da apresentação: roda o roteiro inteiro e confere 27 marcos
make demo         # executa o roteiro automaticamente (saída no terminal)
```

Variáveis de ambiente opcionais, úteis na apresentação:

| Variável | Efeito |
|---|---|
| `CINEMA_AGORA=18:30` | fixa o horário do sistema (ex.: para mostrar "sessão em andamento") |
| `CINEMA_OFERTA=sempre` / `nunca` | força a oferta de combo (o padrão é 50% de chance) |
| `CINEMA_DADOS=pasta` | usa outra pasta de dados (padrão `data`) |

### Apresentação

- `docs/ROTEIRO_DEMO.md` — passo a passo da demo ao vivo.
- `scripts/demo_inputs.txt` — sequência de teclas usada pelo `make smoke`/`demo`.

### Limpar dados salvos

```bash
make clean
```

## Estrutura

```
cinema-poo/
├── Makefile                     # build / run / test / smoke / demo / clean
├── src/cinema/
│   ├── Main.java                # ponto de entrada
│   ├── enums/                   # Genero, StatusFilme, StatusCompra, Permissao, Produto, Tamanho, FormaPagamento
│   ├── excecoes/                # hierarquia de exceções (base CinemaException)
│   ├── dominio/                 # entidades: usuários, filmes, salas, compra, pagamento, lanchonete
│   ├── servico/Cinema.java      # agregado raiz: regras que envolvem várias classes
│   ├── persistencia/            # Repositorio: arquivos de texto em data/
│   └── ui/                      # Console (E/S tipada) e Aplicacao (menus)
├── data/                        # arquivos gerados em runtime
├── docs/
│   ├── diagrama_uml.md          # diagrama de classes (Mermaid — abre no GitHub)
│   ├── diagrama_uml.puml        # mesmo diagrama em PlantUML
│   └── ROTEIRO_DEMO.md
├── scripts/                     # roteiro da demo + smoke test
└── tests/cinema/TesteRegras.java
```

## Como o sistema atende aos requisitos

| Requisito do enunciado | Onde |
|---|---|
| Mín. 10 classes (sem enums/serviço/controller/repositório) | 11 classes de domínio em `dominio/` (ver lista abaixo) |
| (a) Encapsulamento | todos os atributos `private`; alteração só por métodos que validam |
| (b) Polimorfismo (≥2 situações) | `TipoSala` (preço por constante) e `Pagamento` (total por subclasse) |
| (c) ≥10 regras de negócio | 25 regras (abaixo) |
| (d) Regras não implementadas | seção própria abaixo |
| (e) Operações entre múltiplas classes | `Cinema.adicionarIngressos`, `aplicarOfertaCombo`, `estornarCompra`, `adicionarSessao` |
| (f) Exceções personalizadas + validação | `excecoes/` (12 exceções) + `ui/Console` (entrada tipada) |
| (g) Diagrama de classes UML | `docs/diagrama_uml.md` / `.puml` |
| (h) Salvar em arquivo + carregar no início | `persistencia/Repositorio.java` |
| (i) Classe com estado dinâmico | `Compra` (ABERTA → AGUARDANDO_PAGAMENTO → PAGA → ESTORNADA / CANCELADA); também `Filme` (PREVENDA → EXIBICAO → FINALIZADO) |
| (j) Autenticação e autorização (≥2 perfis) | `Credencial` (hash + salt), `Usuario` com perfis `CLIENTE` e `ADMIN` |
| (k) 5 situações de risco | seção própria abaixo |
| (l) ≥15 funcionalidades, ≥7 além do CRUD | 25 funcionalidades, 13 além do CRUD |
| Interação via terminal | `ui/Aplicacao.java` |

**Classes de domínio contabilizadas (11)**

`Usuario`, `Credencial`, `Filme`, `Sala`, `Ingresso`, `Compra`,
`ItemLanchonete`, `Combo`, `Pagamento`, `PagamentoAVista` e
`PagamentoCartao`. A contagem exclui `Lanchonete` (catálogo), enums,
exceções, serviços, persistência e interface.

## Polimorfismo

- **Salas.** `Sala` é concreta e delega o preço a `TipoSala`. A constante
  `NORMAL` aplica 20% de desconto antes das 17h. `VIP` acrescenta R$ 15
  e mais R$ 8 com atendimento na poltrona. `DBOX` acrescenta R$ 10.
  `Sala` aplica as regras de gênero e oferta de combo pelo tipo.
- **Pagamentos.** `PagamentoAVista` dá 10% de desconto. `PagamentoCartao`
  aceita de 1 a 6 parcelas e acrescenta 3% em compras parceladas.

## Regras de negócio implementadas

| # | Regra | Onde |
|---|---|---|
| 1 | O e-mail de cliente é único no sistema. | `Cinema.cadastrarCliente` |
| 2 | Cliente escolhe no máximo 2 gêneros favoritos, sem repetição. | `Cliente` |
| 3 | Cada operação exige a permissão do perfil (autorização). | `Usuario.exigir` |
| 4 | Só filmes **em exibição** vendem ingressos. | `Filme.exigirVendaPermitida` |
| 5 | O status do filme só avança: PREVENDA → EXIBICAO → FINALIZADO. | `StatusFilme`, `Filme.alterarStatus` |
| 6 | Filme finalizado não recebe novas sessões. | `Filme.adicionarSessao` |
| 7 | Não pode haver dois filmes com o mesmo título. | `Cinema.exigirTituloUnico` |
| 8 | Sala D-BOX só exibe filmes de gênero intenso. | `Sala.aceita` |
| 9 | Não se troca o gênero de um filme se isso deixar uma sessão incompatível. | `Filme.setGenero` |
| 10 | Duas sessões na mesma sala física não se sobrepõem (duração do filme + 15 min de limpeza), inclusive ao alterar a duração. | `Sala.conflitaCom`, `Cinema.adicionarSessao` |
| 11 | Não se vende acima dos lugares livres nem quantidade ≤ 0. | `Sala.reservar` |
| 12 | Não se vende ingresso para sessão em andamento. | `Cinema.adicionarIngressos` |
| 13 | Sessão em andamento não pode ser removida; filme com sessão em andamento também não. | `Cinema.removerSessao`, `removerFilme` |
| 14 | Sessões e filmes referenciados no histórico de compras são preservados, inclusive após estornos. Filmes podem ser finalizados. | idem |
| 15 | Preço do ingresso varia por tipo de sala, 3D e matinê. | `Sala.precoIngresso`, `TipoSala.calcularPreco` |
| 16 | A compra segue a máquina de estados; transições inválidas lançam exceção. | `Compra` |
| 17 | Compra sem nenhum item não segue para pagamento. | `Compra.aguardarPagamento` |
| 18 | O pagamento deve cobrir exatamente o total da compra. | `Compra.pagar` |
| 19 | Desistir/cancelar uma compra devolve os assentos reservados. | `Cinema.cancelarCompra` |
| 20 | Estorno: só o comprador (ou admin), até 30 min antes da sessão, nunca para compra só de lanches; devolve os assentos. | `Cinema.estornarCompra` |
| 21 | À vista tem 10% de desconto; cartão de 1 a 6x, com 3% a mais se parcelado. | `PagamentoAVista`, `PagamentoCartao` |
| 22 | Combo tem pipoca + refrigerante, período válido, nome único e **preço menor que os itens avulsos**. | `Combo`, `Lanchonete.adicionarCombo` |
| 23 | Oferta "ingresso + combo": só em VIP/D-BOX, com combo vigente, 50% de chance, uma vez por compra; desconto = economia do combo + 10% sobre ingressos e combo. | `Cinema.ofertaCombo`, `aplicarOfertaCombo` |
| 24 | Os preços da lanchonete respeitam a escala de tamanhos (P ≤ M ≤ G). | `Lanchonete.alterarPreco` |
| 25 | A compra congela os preços: ingresso guarda o preço unitário e lanches são copiados. | `Ingresso`, `ItemLanchonete.copia` |

## Funcionalidades

**CRUD básico:** (1) cadastrar cliente; (2) login; (3) listar filmes em cartaz;
(4) buscar filme por título; (5) cadastrar filme; (6) listar todos os filmes;
(7) alterar filme; (8) remover filme; (9) adicionar sessão; (10) remover
sessão; (11) alterar preço de lanche; (12) cadastrar combo.

**Além do CRUD (regras de negócio / várias classes):**
(13) comprar ingressos com reserva de assentos; (14) oferta aleatória de
ingresso + combo; (15) adicionar lanches à compra; (16) comprar lanche
avulso; (17) pagar à vista ou no cartão parcelado; (18) desistir da compra
liberando assentos; (19) estornar compra paga; (20) recomendações por gênero
favorito; (21) alterar status do filme (máquina de estados); (22) redefinir
promoção de combo; (23) histórico de compras (admin) e "minhas compras"
(cliente); (24) relatório de ocupação das sessões e faturamento; (25)
salvar/carregar todos os dados em arquivo.

## Situações de risco (situação → problema → impacto → mitigação)

1. **Dois atendentes abrem o sistema ao mesmo tempo (dois terminais apontando
   para a mesma pasta `data/`) e vendem os últimos lugares da mesma sessão.**
   **Problema:** cada processo carregou sua própria cópia; `Sala.reservar()`
   confere `qtd > lugares` só na memória local, e `Repositorio.salvar()`
   sobrescreve os arquivos inteiros: a última gravação vence. **Impacto:** a
   sessão é vendida acima da capacidade e uma das compras some de
   `compras.txt`, mesmo com o cliente tendo pago. **Mitigação:** número de
   versão em `filmes.txt` (lock otimista). `Repositorio.salvar()` recusa a
   gravação se a versão em disco mudou desde o carregamento, recarrega e
   repete a reserva, lançando `LugaresInsuficientesException` se não houver
   mais lugares. Alternativa: `FileChannel.lock()` na pasta de dados.
   *Classes: `Sala`, `Cinema`, `Repositorio`.*

2. **O sistema cai no meio de `Repositorio.salvar()`.** **Problema:** cada
   arquivo é gravado de forma atômica (temporário + `move`), mas os quatro
   arquivos são gravados em sequência. Se a queda vier depois de `filmes.txt`
   (lugares já descontados) e antes de `compras.txt`, os assentos ficam
   ocupados sem nenhuma compra registrada. **Impacto:** assentos "fantasmas"
   que ninguém consegue estornar, e o relatório de ocupação deixa de bater
   com o faturamento. **Mitigação:** tratar `compras.txt` como fonte da
   verdade e recalcular `Sala.lugares` a partir das compras PAGA ao carregar,
   ou gravar todos os arquivos numa pasta temporária e trocá-la de uma vez.
   *Classes: `Repositorio`, `Sala`, `Compra`.*

3. **Um cliente compra às 23h um ingresso para a sessão das 20h30.**
   **Problema:** `Sala` guarda só `LocalTime` (sessões diárias, sem data).
   Depois que a sessão termina, `Cinema.adicionarIngressos()` aceita a venda
   (entendida como "amanhã"), mas `Cinema.estornarCompra()` calcula
   `minutosAteInicio()` sobre o relógio de hoje e obtém um valor negativo.
   **Impacto:** o cliente compra um ingresso que nunca consegue estornar,
   embora falte quase um dia para a sessão. **Mitigação:** guardar
   `LocalDateTime` em `Sala` e no `Ingresso`, recusar a venda de sessões
   passadas e calcular o prazo de estorno sobre a data e hora reais.
   *Classes: `Sala`, `Ingresso`, `Cinema`.*

4. **O administrador baixa o preço da pipoca M depois de criar o "Combo
   Clássico".** **Problema:** `Combo.redefinirPromocao()` exige preço menor
   que os itens avulsos, mas `Lanchonete.alterarPreco()` não reavalia os
   combos que usam o item. **Impacto:** o combo anunciado a R$ 22,00 pode
   ficar mais caro que os itens avulsos. `Combo.economia()` passa a valer 0 e
   a "oferta" entrega só os 10% adicionais, enquanto a tela continua
   mostrando o preço promocional. **Mitigação:** `Lanchonete.alterarPreco()`
   percorre os combos que usam o item e recusa a alteração com
   `OperacaoNaoPermitidaException` (ou suspende o combo até ser redefinido).
   *Classes: `Lanchonete`, `Combo`, `ItemLanchonete`.*

5. **Pagamento de R$ 100,00 em 3x no cartão.** **Problema:** os valores
   monetários são `double`. `PagamentoCartao.valorParcela()` divide o total
   e exibe R$ 34,33, mas 3 × 34,33 = R$ 102,99, e o total cobrado é
   R$ 103,00. O arredondamento para centavos em `Pagamento.centavos()` e
   `Compra.totalBase()` reduz o resíduo, mas não o elimina na soma das
   parcelas nem no somatório de `Cinema.faturamento()`. **Impacto:**
   divergência de centavos entre fatura, parcelas e relatório financeiro.
   **Mitigação:** usar `BigDecimal` com `RoundingMode.HALF_EVEN` em
   `Pagamento`/`Compra` e fazer a última parcela absorver a diferença.
   *Classes: `PagamentoCartao`, `Pagamento`, `Compra`, `Cinema`.*

## Regras identificadas, mas não implementadas

- Datas específicas por sessão (hoje as sessões são diárias, só com horário). Ver risco 3.
- Assentos numerados e bloqueio temporário durante o checkout.
- Meia-entrada (estudante, idoso, PcD) com comprovação na entrada.
- Validar a classificação indicativa pela idade do cliente (exige data de nascimento).
- Bloquear a conta após N tentativas de login erradas e permitir recuperação de senha.
- Limite de ingressos por compra/cliente para evitar cambistas.
- Estorno parcial (só parte dos ingressos) e taxa de conveniência.
- Integração com gateway real de pagamento e estorno no cartão.
- Reavaliar os combos quando o preço de um item muda (ver risco 4).
- Programa de fidelidade com pontos por compra.
- Perfil "Funcionário/bilheteiro" para venda no balcão, com permissões intermediárias.
- Concorrência segura entre várias instâncias do programa (ver risco 1).

## Diagrama UML

`docs/diagrama_uml.md` (Mermaid, renderiza no GitHub) e
`docs/diagrama_uml.puml` (PlantUML) trazem todas as classes, heranças,
associações, composições, multiplicidades, enums, exceções e a máquina de
estados da `Compra`.
