package cinema.excecoes;

/** Tipo de sala não aceita o filme (ex.: D-BOX só exibe filmes intensos). */
public class SalaIncompativelException extends CinemaException {
    public SalaIncompativelException(String mensagem) {
        super(mensagem);
    }
}
