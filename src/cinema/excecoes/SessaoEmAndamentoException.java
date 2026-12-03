package cinema.excecoes;

/** Operação bloqueada porque a sessão (ou uma sessão do filme) está em andamento. */
public class SessaoEmAndamentoException extends CinemaException {
    public SessaoEmAndamentoException(String mensagem) {
        super(mensagem);
    }
}
