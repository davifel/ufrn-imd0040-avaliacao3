package cinema;

import cinema.excecoes.CinemaException;
import cinema.persistencia.Repositorio;
import cinema.servico.Cinema;
import cinema.ui.Aplicacao;
import cinema.ui.Console;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * Ponto de entrada do Cinema POO: carrega os dados salvos (ou cria os
 * exemplos na primeira execução) e inicia o menu interativo.
 *
 * <p>Variáveis de ambiente opcionais (usadas na demonstração e no smoke test):</p>
 * <ul>
 *   <li>{@code CINEMA_DADOS} — pasta dos arquivos (padrão: {@code data});</li>
 *   <li>{@code CINEMA_AGORA} — fixa o horário do sistema, ex.: {@code 10:00};</li>
 *   <li>{@code CINEMA_OFERTA} — {@code sempre} ou {@code nunca} para a oferta de combo.</li>
 * </ul>
 */
public class Main {
    public static void main(String[] args) {
        Repositorio repo = new Repositorio(Path.of(env("CINEMA_DADOS", "data")));
        Console console = new Console(System.in, System.out);
        Cinema cinema;
        try {
            boolean primeiraExecucao = !repo.existemDados();
            cinema = repo.carregar(relogio(), sorteioOferta());
            if (primeiraExecucao) {
                cinema.carregarExemplos();
                repo.salvar(cinema);
            }
        } catch (CinemaException e) {
            console.escrever("Falha ao iniciar: " + e.getMessage());
            return;
        }
        try {
            new Aplicacao(cinema, repo, console).iniciar();
        } catch (NoSuchElementException e) { // fim da entrada (Ctrl+D ou roteiro)
            repo.salvar(cinema);
            console.escrever("\nEncerrado. Dados salvos.");
        }
    }

    private static Clock relogio() {
        String agora = System.getenv("CINEMA_AGORA");
        if (agora == null || agora.isBlank())
            return Clock.systemDefaultZone();
        ZoneId zona = ZoneId.systemDefault();
        return Clock.fixed(LocalDate.now().atTime(LocalTime.parse(agora)).atZone(zona).toInstant(), zona);
    }

    private static BooleanSupplier sorteioOferta() {
        return switch (env("CINEMA_OFERTA", "").toLowerCase()) {
            case "sempre" -> () -> true;
            case "nunca" -> () -> false;
            default -> new Random()::nextBoolean; // 50% de chance
        };
    }

    private static String env(String nome, String padrao) {
        String v = System.getenv(nome);
        return v == null || v.isBlank() ? padrao : v;
    }
}
