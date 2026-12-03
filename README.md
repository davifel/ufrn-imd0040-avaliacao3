# Sistema para Cinema — POO

Trabalho da Unidade 03 de Linguagem de Programação II (IMD0040) — UFRN. Aplicação de console que gerencia um cinema (CRUD de filmes, ingressos, lanchonete e clientes) com foco em Programação Orientada a Objetos.

Link Repositório: https://github.com/davifel/ufrn-imd0040-avaliacao3

## Componentes

| Nome | Matrícula |
|------|-----------|
| Davi Andrade Trindade | 20250033320 |
| Davi Felipe de Macedo Pinheiro | 20240001420 |
| Gabriel Bruno dos Santos Borges | 20240001331 |

## Requisitos
- Java 17 ou superior.
- Não utiliza bibliotecas externas.

## Como executar
No terminal, dentro desta pasta:

```bash
javac -encoding UTF-8 *.java
java Main
```

Na primeira execução são criados exemplos de filmes e sessões. Os arquivos de dados são gerados na pasta de execução:
- `bilheteria.txt`: filmes e salas/sessões;
- `usuarios.txt`: contas de clientes;
- `lanchonete.txt`: preços e combos;\n- `compras.txt`: histórico de compras pagas.

## Acesso administrativo predefinido
- E-mail: `admin@cinema.com`
- Senha: `admin123`

O administrador não realiza cadastro. Clientes podem se cadastrar pelo menu inicial e informar até dois gêneros preferidos. O login do cliente/admin permite comprar ingressos e lanches. A opção de administração só é liberada ao perfil Admin.

> Observação acadêmica: a persistência de senha nesta versão é simplificada para facilitar a demonstração em sala. Em produção, deve-se armazenar somente hash forte com salt, nunca senha em texto puro.

## Fluxo de compra
Cadastro (cliente) / Login → selecionar filme → selecionar sessão → quantidade de ingressos → oferta de combo (quando aplicável) → lanches opcionais → forma de pagamento → confirmação.

A oferta de combo é apresentada aleatoriamente (50% de chance) em sessões VIP ou D-BOX. O desconto aplicado combina o preço promocional do combo com 10% adicionais sobre ingressos + combo. A lista de filmes recomendados é filtrada pelos gêneros preferidos cadastrados.

## Classes e modelagem
- `Usuario`: classe concreta com dados e autenticação comuns.
- `Cliente`: especializa Usuario e mantém até dois gêneros favoritos.
- `Admin`: especializa Cliente, acrescenta código administrativo e sobrescreve `isAdmin`; assim herda a capacidade de compra e ganha autorização administrativa.
- `Filme`, `Sala`, `SalaNormal`, `SalaVIP`, `SalaDBOX`: base original preservada.
- `Ingresso`, `Compra`: representam itens vendidos e ciclo de vida de uma compra.
- `Lanchonete`, `ItemLanchonete`, `Combo`: catálogo, tamanhos, preços e datas promocionais.
- `Pagamento`, `PagamentoAVista`, `PagamentoCartao`: cálculo polimórfico do total.
- `Bilheteria`, `Autenticacao`, `RepositorioFilmes`: serviços/repositórios (não contabilizados na quantidade mínima de entidades).

## Polimorfismo
1. `Pagamento.calcularTotal()` é sobrescrito por `PagamentoAVista` (10% de desconto) e `PagamentoCartao` (acréscimo de 3% quando parcelado).
2. `Sala.getTipo()` é implementado pelas salas Normal, VIP e D-BOX; além disso, a política de preço de ingresso diferencia VIP, D-BOX e 3D.
3. `Usuario.isAdmin()` é sobrescrito em `Admin`, permitindo autorização baseada no tipo real do usuário.

## Regras de negócio implementadas
1. Cadastro exige nome, e-mail com formato básico e senha mínima de quatro caracteres.
2. E-mail de cliente não pode ser cadastrado duas vezes.
3. Cliente escolhe no máximo dois gêneros favoritos, sem repetição.
4. Somente filmes em exibição podem ter ingressos vendidos.
5. Não é permitido vender quantidade maior que os assentos disponíveis.
6. Não é permitido reservar zero ou quantidade negativa de assentos.
7. Uma sala D-BOX só pode ser associada a filme de gênero intenso.
8. Não se pode alterar um filme para gênero não intenso enquanto possuir sala D-BOX.
9. Uma sala não pode ser cadastrada no mesmo horário de outra sessão da mesma numeração de sala.
10. Uma sessão em andamento não pode ser removida; a operação lança `SessaoEmAndamentoException`.
11. Um filme com sessão em andamento também não pode ser removido.
12. A compra só avança para pagamento se possuir ao menos um ingresso ou lanche.
13. A compra só pode ser paga quando estiver em `AGUARDANDO_PAGAMENTO`.
14. Compra paga não pode ser cancelada pela operação simples de cancelamento.
15. Pagamento à vista concede 10% de desconto.
16. Cartão aceita de 1 a 6 parcelas e acrescenta 3% quando parcelado.
17. Combos exigem pipoca e refrigerante e têm período inicial/final válido.
18. Combo só é ofertado quando a data atual estiver dentro da promoção.
19. Ações administrativas exigem perfil Admin.
20. O preço de ingresso varia por tipo de sala e suporte a 3D.

## Funcionalidades (mais de 15)
1. Cadastro de cliente.
2. Login de cliente.
3. Login administrativo predefinido.
4. Listar filmes em cartaz.
5. Listar todos os filmes (Admin).
6. Buscar filme por nome (método de domínio).
7. Recomendar filmes por gênero preferido.
8. Comprar ingressos.
9. Consultar disponibilidade e validar assentos.
10. Comprar lanches avulsos.
11. Listar pipoca e refrigerante por tamanho P/M/G.
12. Consultar combos ativos.
13. Aplicar oferta aleatória de combo + ingresso.
14. Pagar à vista ou cartão parcelado.
15. Cadastrar filme (Admin).
16. Alterar filme (Admin).
17. Remover filme (Admin).
18. Adicionar sessão/sala (Admin).
19. Remover sessão/sala (Admin).
20. Alterar preços da lanchonete (Admin).
21. Cadastrar combo (Admin).
22. Redefinir preço e datas promocionais (Admin).
23. Remover combo (Admin).
24. Salvar e carregar filmes, salas, clientes, preços e combos em arquivos.\n25. Registrar e carregar histórico de compras pagas.

## Situações de risco (situação → problema → impacto → mitigação)
1. **Duas compras simultâneas tentam ocupar os últimos assentos.** Problema: a verificação de lugares e a redução da capacidade em `Sala.reservar()` não são protegidas por sincronização. Impacto: em execução concorrente, pode haver venda acima da capacidade. Mitigação: tornar a reserva atômica com lock/transação e persistir a alteração antes de confirmar a venda. Classes: `Sala`, `Bilheteria`, `Compra`.
2. **Uma sessão começa enquanto o administrador tenta removê-la.** Problema: o horário pode passar entre a verificação e a remoção em `Bilheteria.removerSala()`. Impacto: sessão em andamento desaparece da programação. Mitigação: executar validação e remoção sob o mesmo lock/transação e usar `SessaoEmAndamentoException`. Classes: `Bilheteria`, `Sala`, `SessaoEmAndamentoException`.
3. **Arquivo de persistência é interrompido durante gravação.** Problema: gravação direta de `usuarios.txt` ou `lanchonete.txt` pode deixar dados incompletos. Impacto: contas, preços ou promoções podem não carregar. Mitigação: gravar em arquivo temporário, validar e substituir atomicamente, como já ocorre em `RepositorioFilmes`. Classes: `Autenticacao`, `Lanchonete`, `RepositorioFilmes`.
4. **Credenciais de cliente são expostas caso `usuarios.txt` seja copiado.** Problema: senha armazenada em texto puro nesta versão didática. Impacto: acesso indevido às contas. Mitigação: armazenar hash forte com salt (ex.: Argon2/bcrypt), restringir permissões do arquivo e nunca registrar senha em logs. Classes: `Usuario`, `Autenticacao`.
5. **Promoção é alterada enquanto um cliente está finalizando uma compra.** Problema: o preço pode mudar entre a exibição da oferta e a confirmação. Impacto: cobrança diferente da apresentada. Mitigação: congelar o preço e a regra de desconto no objeto `Compra` no momento em que a oferta é aceita e registrar a versão da promoção. Classes: `Combo`, `Lanchonete`, `Compra`, `Pagamento`.

## Regras identificadas, mas não implementadas
- Seleção de assentos numerados e bloqueio temporário durante o checkout.
- Reembolso automático e estorno quando o pagamento falhar.
- Validação de classificação indicativa pela idade do cliente/responsável.
- Integração com gateway real de pagamento.
- Criptografia/hash com salt para senhas e recuperação de senha.
- Datas específicas por sessão (a base original registra somente horário).
- Relatórios financeiros, fechamento de caixa e histórico completo de compras.
- Concorrência segura entre múltiplas instâncias do programa.

## Diagrama UML
O arquivo `diagrama.puml` contém o diagrama PlantUML com classes, heranças, associações e multiplicidades.
