package cinema.ui;

import cinema.excecoes.DadosInvalidosException;

import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.Scanner;

/**
 * E/S de terminal. Os métodos de leitura tipada validam a entrada e lançam
 * {@link DadosInvalidosException} — a validação de dados é feita com exceções,
 * tratadas num único ponto pela {@link Aplicacao}.
 */
public class Console {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final Scanner entrada;
    private final PrintStream saida;

    public Console(InputStream in, PrintStream out) {
        this.entrada = new Scanner(in, StandardCharsets.UTF_8);
        this.saida = out;
    }

    // --- escrita ---

    public Console escrever(Object obj) {
        saida.println(obj);
        return this;
    }

    public void listar(Collection<?> itens, String mensagemVazio) {
        if (itens.isEmpty())
            escrever(mensagemVazio);
        else
            itens.forEach(this::escrever);
    }

    // --- leitura tipada ---

    /** Lê uma linha (pode ser vazia). Lança NoSuchElementException no fim da entrada. */
    public String linha(String rotulo) {
        saida.print(rotulo + ": ");
        saida.flush();
        return entrada.nextLine().trim();
    }

    public String texto(String rotulo) {
        String valor = linha(rotulo);
        if (valor.isEmpty())
            throw new DadosInvalidosException("'" + rotulo + "' não pode ser vazio.");
        return valor;
    }

    public int inteiro(String rotulo) {
        String bruto = linha(rotulo);
        try {
            return Integer.parseInt(bruto);
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("'" + rotulo + "' deve ser um número inteiro.");
        }
    }

    public int inteiro(String rotulo, int minimo, int maximo) {
        int v = inteiro(rotulo);
        if (v < minimo || v > maximo)
            throw new DadosInvalidosException("'" + rotulo + "' deve estar entre " + minimo + " e " + maximo + ".");
        return v;
    }

    public double decimal(String rotulo) {
        String bruto = linha(rotulo).replace(',', '.');
        try {
            return Double.parseDouble(bruto);
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("'" + rotulo + "' deve ser um número.");
        }
    }

    public boolean confirmar(String rotulo) {
        String r = linha(rotulo + " (s/n)").toLowerCase();
        if (r.equals("s") || r.equals("sim"))
            return true;
        if (r.equals("n") || r.equals("nao") || r.equals("não"))
            return false;
        throw new DadosInvalidosException("Responda s ou n.");
    }

    public LocalDate data(String rotulo) {
        String bruto = linha(rotulo + " (dd/mm/aaaa)");
        try {
            return LocalDate.parse(bruto, DATA);
        } catch (DateTimeParseException e) {
            throw new DadosInvalidosException("Data inválida: use dd/mm/aaaa.");
        }
    }

    public LocalTime hora(String rotulo) {
        String bruto = linha(rotulo + " (HH:mm)");
        try {
            return LocalTime.parse(bruto);
        } catch (DateTimeParseException e) {
            throw new DadosInvalidosException("Horário inválido: use HH:mm.");
        }
    }

    /** Mostra as constantes numeradas e devolve a escolhida. */
    public <E extends Enum<E>> E escolher(String rotulo, E[] valores) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.length; i++)
            sb.append(i + 1).append(") ").append(valores[i]).append(i % 4 == 3 ? "\n" : "   ");
        escrever(sb.toString().stripTrailing());
        return valores[inteiro(rotulo, 1, valores.length) - 1];
    }
}
