# Diagrama UML — Sistema de Cinema

Este diretório contém uma versão revisada do diagrama de classes do sistema de cinema implementado em Java.

## Arquivos

- `diagrama.puml` — fonte PlantUML do diagrama de classes.
- `diagrama.md` — este documento, com a descrição da organização e das relações representadas.

## Escopo representado

O diagrama foi elaborado a partir das classes Java do projeto e está organizado em cinco áreas:

1. **Usuários e autenticação** — `Usuario`, `Cliente`, `Admin`, `Autenticacao`, `Senhas` e os enums `Papel` e `Permissao`.
2. **Catálogo e sessões** — `Filme`, `Sala` e suas especializações (`SalaNormal`, `SalaVIP` e `SalaDBOX`), `Bilheteria`, `RepositorioFilmes` e enums de domínio.
3. **Compra e pagamento** — `Compra`, `Ingresso`, `Pagamento`, `PagamentoAVista`, `PagamentoCartao` e `RepositorioCompras`.
4. **Lanchonete e promoções** — `Lanchonete`, `ItemLanchonete`, `Combo` e enums de produto/tamanho.
5. **Aplicação** — `Main`, responsável por iniciar o sistema e coordenar os serviços usados pelo menu.

## Principais relações

- `Cliente` herda de `Usuario`; `Admin` herda de `Cliente`, conforme a implementação Java.
- `Filme` compõe zero ou mais salas. `Sala` é abstrata e possui três especializações.
- `Bilheteria` mantém o catálogo de filmes e delega a persistência a `RepositorioFilmes`.
- `Compra` referencia um comprador, contém ingressos, pode conter itens de lanchonete e pode possuir um pagamento.
- `PagamentoAVista` e `PagamentoCartao` especializam `Pagamento`.
- `Lanchonete` mantém o catálogo de seis combinações de produto/tamanho e uma coleção de combos promocionais.
- `Combo` referencia um item de pipoca e um item de refrigerante.
- `RepositorioCompras` registra compras cujo estado já é `PAGA`.
- `Main` coordena os componentes de autenticação, bilheteria, lanchonete e histórico de compras.

## Regras de domínio destacadas

- Uma compra percorre os estados `INICIADA`, `AGUARDANDO_PAGAMENTO`, `PAGA` ou `CANCELADA`.
- A compra precisa ter ao menos um ingresso ou lanche antes de avançar para pagamento.
- Pagamento à vista aplica desconto de 10%.
- Pagamento com cartão aceita de uma a seis parcelas e aplica acréscimo de 3% quando há parcelamento.
- Uma sala D-BOX só aceita filmes considerados intensos pelo gênero.
- Combos são compostos por pipoca e refrigerante e possuem intervalo de validade.
- A reserva de ingressos reduz a quantidade de lugares disponíveis na sala.

## Observações de fidelidade ao código

O diagrama representa a estrutura encontrada nos arquivos Java, não funcionalidades desejáveis que ainda não estão implementadas. Em particular:

- `Papel` e `Permissao` existem no código, mas não aparecem associados a uma política de autorização efetivamente aplicada às operações.
- `SessaoEmAndamentoException` está presente no projeto, mas a implementação atual de `Bilheteria.removerSala` não a lança.
- A classe `Main` concentra parte do fluxo de interface e coordenação do sistema.
- O diagrama não representa como implementadas as regras listadas no README como não implementadas.

## Como renderizar

É necessário ter o PlantUML instalado ou usar uma extensão PlantUML no editor.

Exemplo com o executável PlantUML:

```bash
plantuml -tpng diagrama.puml
```

Para gerar SVG:

```bash
plantuml -tsvg diagrama.puml
```

O arquivo `.puml` é a fonte editável; as imagens PNG/SVG são apenas saídas renderizadas.
