# Diagrama de Classes — Cinema POO v2

> Diagramas Mermaid renderizados no GitHub.

## Domínio, serviço e persistência

```mermaid
classDiagram
    direction LR

    %% ---------------- Usuários (autenticação/autorização) ----------------
    class Usuario {
        -String nome
        -String email
        -TipoUsuario tipo
        -List~Genero~ generosPreferidos
        -String codigoAdmin
        +perfil() String
        +permissoes() Set~Permissao~
        +prefere(Filme) boolean
        +autenticar(senha) boolean
        +possui(Permissao) boolean
        +exigir(Permissao) void
    }
    class TipoUsuario {
        <<enumeration>>
        CLIENTE
        ADMIN
    }
    class Credencial {
        -String salt
        -String hash
        +criar(senha) Credencial$
        +restaurar(salt, hash) Credencial$
        +confere(senha) boolean
    }
    Usuario --> TipoUsuario : perfil
    Usuario "1" *-- "1" Credencial

    %% ---------------- Filmes e sessões ----------------
    class Filme {
        -int id
        -String titulo
        -Genero genero
        -int classificacao
        -int duracao
        -StatusFilme status
        +adicionarSessao(Sala) void
        +buscarSessao(id) Sala
        +alterarStatus(StatusFilme) void
        +exigirVendaPermitida() void
        +temSessaoEmAndamento(agora) boolean
        +setGenero(Genero) void
    }
    class Sala {
        -int id
        -int numero
        -int lugaresMax
        -int lugares
        -LocalTime horario
        -boolean tresD
        -TipoSala tipo
        -boolean comAtendimento
        +getTipo() TipoSala
        +precoIngresso() double
        +elegivelOfertaCombo() boolean
        +aceita(Genero) boolean
        +reservar(qtd) void
        +liberar(qtd) void
        +emAndamento(agora, duracao) boolean
        +conflitaCom(Sala, dur1, dur2) boolean
    }
    Sala --> TipoSala : tipo
    Filme "1" *-- "0..*" Sala : sessões

    %% ---------------- Compra (estado dinâmico) ----------------
    class Compra {
        -int id
        -LocalDateTime dataHora
        -double desconto
        -boolean ofertaAplicada
        -StatusCompra estado
        -double totalPago
        +adicionarIngresso(Ingresso) void
        +adicionarLanche(ItemLanchonete) void
        +aplicarDescontoOferta(valor) void
        +totalBase() double
        +aguardarPagamento() void
        +pagar(Pagamento) double
        +cancelar() void
        +estornar() void
    }
    class Ingresso {
        -int quantidade
        -double precoUnitario
        +subtotal() double
    }
    Compra "0..*" --> "1" Usuario : comprador
    Compra "1" *-- "0..*" Ingresso
    Compra "1" *-- "0..*" ItemLanchonete : cópias congeladas
    Compra "1" --> "0..1" Pagamento
    Ingresso "0..*" --> "1" Filme
    Ingresso "0..*" --> "1" Sala

    %% ---------------- Pagamento (polimorfismo) ----------------
    class Pagamento {
        <<abstract>>
        -double valorBase
        +forma() FormaPagamento*
        +calcularTotal() double*
        +descricao() String*
    }
    class PagamentoAVista {
        +double DESCONTO$
        +calcularTotal() double
    }
    class PagamentoCartao {
        -int parcelas
        +valorParcela() double
        +calcularTotal() double
    }
    Pagamento <|-- PagamentoAVista
    Pagamento <|-- PagamentoCartao

    %% ---------------- Lanchonete ----------------
    class Lanchonete {
        +buscar(Produto, Tamanho) ItemLanchonete
        +alterarPreco(Produto, Tamanho, preco) void
        +adicionarCombo(Combo) void
        +combosAtivos(LocalDate) List~Combo~
    }
    class ItemLanchonete {
        -Produto produto
        -Tamanho tamanho
        -double preco
        +copia() ItemLanchonete
    }
    class Combo {
        -String nome
        -double precoPromocional
        -LocalDate inicio
        -LocalDate fim
        +redefinirPromocao(preco, inicio, fim) void
        +estaAtivo(LocalDate) boolean
        +economia() double
    }
    Lanchonete "1" *-- "6" ItemLanchonete : cardápio
    Lanchonete "1" *-- "0..*" Combo
    Combo "0..*" --> "1" ItemLanchonete : pipoca
    Combo "0..*" --> "1" ItemLanchonete : refrigerante

    %% ---------------- Serviço, persistência e interface ----------------
    class Cinema {
        <<service>>
        -Clock relogio
        -BooleanSupplier sorteioOferta
        +cadastrarCliente(...) Usuario
        +login(email, senha) Usuario
        +cadastrarFilme(Usuario, ...) Filme
        +adicionarSessao(Usuario, idFilme, fabrica) Sala
        +adicionarIngressos(Compra, idFilme, idSala, qtd) Ingresso
        +ofertaCombo(Compra, Sala) Optional~Combo~
        +aplicarOfertaCombo(Compra, Combo, Ingresso) double
        +pagarCompra(Compra, Pagamento) double
        +cancelarCompra(Compra) void
        +estornarCompra(Usuario, idCompra) Compra
        +relatorioOcupacao(Usuario) List~String~
        +faturamento(Usuario) double
    }
    class Repositorio {
        <<repository>>
        +salvar(Cinema) void
        +carregar(Clock, BooleanSupplier) Cinema
    }
    class Aplicacao {
        <<controller>>
        +iniciar() void
    }
    class Console {
        +texto(rotulo) String
        +inteiro(rotulo) int
        +confirmar(rotulo) boolean
        +escolher(rotulo, valores) E
    }
    class Main
    Cinema "1" o-- "0..*" Usuario
    Cinema "1" o-- "0..*" Filme
    Cinema "1" *-- "1" Lanchonete
    Cinema "1" o-- "0..*" Compra : histórico
    Repositorio ..> Cinema : salva/carrega
    Aplicacao --> Cinema
    Aplicacao --> Repositorio
    Aplicacao --> Console
    Main ..> Aplicacao
```

## Enumerações

`TipoUsuario` aparece junto a `Usuario` no diagrama de classes. `TipoSala` é usado por `Sala` para calcular o preço do ingresso.

```mermaid
classDiagram
    direction LR
    class Genero {
        <<enumeration>>
        ACAO
        TERROR
        FICCAO_CIENTIFICA
        SUSPENSE
        AVENTURA
        FANTASIA
        COMEDIA
        DRAMA
        ROMANCE
        ANIMACAO
        MUSICAL
        DOCUMENTARIO
        +isIntenso() boolean
    }
    class StatusFilme {
        <<enumeration>>
        PREVENDA
        EXIBICAO
        FINALIZADO
        +podeMudarPara(StatusFilme) boolean
    }
    class StatusCompra {
        <<enumeration>>
        ABERTA
        AGUARDANDO_PAGAMENTO
        PAGA
        CANCELADA
        ESTORNADA
    }
    class Permissao {
        <<enumeration>>
        COMPRAR_INGRESSOS
        RECEBER_RECOMENDACOES
        GERENCIAR_FILMES
        GERENCIAR_SESSOES
        GERENCIAR_LANCHONETE
        VER_RELATORIOS
        ESTORNAR_QUALQUER_COMPRA
    }
    class Produto {
        <<enumeration>>
        PIPOCA
        REFRIGERANTE
    }
    class Tamanho {
        <<enumeration>>
        P
        M
        G
    }
    class TipoSala {
        <<enumeration>>
        NORMAL
        VIP
        DBOX
        +calcularPreco(base, matine, atendimento) double*
    }
    class FormaPagamento {
        <<enumeration>>
        A_VISTA
        CARTAO
    }
```

## Exceções personalizadas

```mermaid
classDiagram
    direction TB
    class RuntimeException
    class CinemaException
    RuntimeException <|-- CinemaException
    CinemaException <|-- DadosInvalidosException
    CinemaException <|-- EntidadeNaoEncontradaException
    CinemaException <|-- AutenticacaoException
    CinemaException <|-- AcessoNegadoException
    CinemaException <|-- TransicaoInvalidaException
    CinemaException <|-- LugaresInsuficientesException
    CinemaException <|-- SalaIncompativelException
    CinemaException <|-- ConflitoDeHorarioException
    CinemaException <|-- SessaoEmAndamentoException
    CinemaException <|-- FilmeIndisponivelException
    CinemaException <|-- OperacaoNaoPermitidaException
    CinemaException <|-- PersistenciaException
```

## Máquina de estados da Compra

```mermaid
stateDiagram-v2
    [*] --> ABERTA : iniciarCompra()
    ABERTA --> AGUARDANDO_PAGAMENTO : aguardarPagamento() [tem ao menos 1 item]
    ABERTA --> CANCELADA : cancelar() (libera assentos)
    AGUARDANDO_PAGAMENTO --> PAGA : pagar(Pagamento) [valor base confere com total base]
    AGUARDANDO_PAGAMENTO --> CANCELADA : cancelar() (libera assentos)
    PAGA --> ESTORNADA : estornarCompra() [dono ou autorizado, com ingresso, ≥ 30 min antes de cada sessão]
    CANCELADA --> [*]
    ESTORNADA --> [*]
```

`Cinema.estornarCompra()` verifica a autorização e as condições do estorno, chama `Compra.estornar()` para atualizar o estado e libera os assentos.
