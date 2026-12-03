#!/usr/bin/env bash
# Smoke test E2E da apresentação.
# Roda o roteiro completo (scripts/demo_inputs.txt) e confere os marcos que
# serão demonstrados ao vivo, incluindo a persistência (reabrir o app).
# Horário fixo (10:00) e oferta de combo sempre ativa tornam a saída determinística.
set -u
cd "$(dirname "$0")/.."

JAVA=${JAVA:-java}
DADOS=$(mktemp -d)
export CINEMA_DADOS="$DADOS" CINEMA_AGORA=10:00 CINEMA_OFERTA=sempre
RODAR="$JAVA -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp out cinema.Main"
fail=0

# checar <arquivo> <marcador> <descricao>
checar() {
  if grep -Fq -- "$2" "$1"; then
    echo "  ok    $3"
  else
    echo "  FALHA $3   (esperava encontrar: $2)"
    fail=1
  fi
}

echo "== Fase 1: executando o roteiro completo =="
out1=$(mktemp)
$RODAR < scripts/demo_inputs.txt > "$out1" 2>&1

checar "$out1" 'A senha deve ter ao menos 4'                      'validação de senha com exceção'
checar "$out1" 'Cliente cadastrado'                               'cadastro de cliente com gêneros'
checar "$out1" 'E-mail ou senha incorretos'                       'autenticação rejeita senha errada'
checar "$out1" 'Perfil: Cliente'                                  'login do cliente'
checar "$out1" 'Acesso negado: o perfil Cliente'                  'autorização: cliente não acessa administração'
checar "$out1" 'tem apenas 40 lugar(es) livre(s)'                 'lotação da sessão'
checar "$out1" 'assentos liberados'                               'compra cancelada devolve assentos'
checar "$out1" 'Oferta aplicada: desconto de R$ 12.70'            'oferta de combo em sala D-BOX'
checar "$out1" 'Total pago: R$ 92.49'                             'pagamento no cartão 3x (+3%)'
checar "$out1" 'estornada (R$ 92.49 devolvidos)'                  'estorno de compra paga'
checar "$out1" 'Total pago: R$ 86.40'                             'pagamento à vista (-10%) em sala VIP'
checar "$out1" 'Total pago: R$ 18.00'                             'compra de lanche avulso'
checar "$out1" 'Perfil: Admin'                                    'login do administrador'
checar "$out1" 'Filme cadastrado'                                 'cadastro de filme'
checar "$out1" 'não aceita filmes de Drama'                       'D-BOX recusa filme não intenso'
checar "$out1" 'já está ocupada por "Velozes e Furiosos"'         'conflito de horário na sala física'
checar "$out1" 'Sessão criada'                                    'criação de sessão'
checar "$out1" 'de Em exibição para Pré-venda'                    'transição inválida de status do filme'
checar "$out1" 'ingresso(s) vendido(s).'               'sessão com vendas não é removida'
checar "$out1" 'Filme removido'                                   'remoção de filme'
checar "$out1" 'Combo deve custar menos'                          'combo precisa ser vantajoso'
checar "$out1" 'Combo cadastrado'                                 'cadastro de combo'
checar "$out1" 'não pode custar mais que o tamanho M'             'escala de preços P <= M <= G'
checar "$out1" 'Faturamento (compras pagas): R$ 104.40'           'relatório de faturamento'

echo "== Fase 2: reabrindo o app para conferir persistência =="
out2=$(mktemp)
printf '2\nadmin@cinema.com\nadmin123\n9\n13\n0\n0\n0\n' | $RODAR > "$out2" 2>&1
checar "$out2" 'Faturamento (compras pagas): R$ 104.40'           'dados recarregados dos arquivos ao reiniciar'
checar "$out2" 'Ainda Estou Aqui'                                 'filme/sessão novos persistidos'
printf '2\nmaria@email.com\nmaria123\n7\n0\n0\n' | $RODAR > "$out2" 2>&1
checar "$out2" 'Estornada'                                        'histórico do cliente persistido (senha via hash)'

rm -rf "$DADOS" "$out1" "$out2"
if [ "$fail" -eq 0 ]; then
  echo "RESULTADO: smoke E2E da apresentação PASSOU"
else
  echo "RESULTADO: smoke E2E da apresentação FALHOU"
fi
exit "$fail"
