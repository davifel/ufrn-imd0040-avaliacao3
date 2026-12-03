package cinema.excecoes;

/** Perfil do usuário não tem a permissão exigida pela operação (autorização). */
public class AcessoNegadoException extends CinemaException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
