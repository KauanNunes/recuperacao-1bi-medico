import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Scanner;
import java.util.Set;

/** Pessoa cadastrada na fila. */
class Pessoa {
    private final String nome;
    private final String cpf;
    private final String telefone;
    private final LocalDate dataNascimento;
    private final String senha;
    private final long ordemChegada;

    Pessoa(String nome, String cpf, String telefone, LocalDate dataNascimento,
           String senha, long ordemChegada) {
        this.nome = nome;
        this.cpf = cpf;
        this.telefone = telefone;
        this.dataNascimento = dataNascimento;
        this.senha = senha;
        this.ordemChegada = ordemChegada;
    }

    public String getNome() { return nome; }
    public String getCpf() { return cpf; }
    public String getTelefone() { return telefone; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public String getSenha() { return senha; }
    public long getOrdemChegada() { return ordemChegada; }

    public int getIdade() {
        return java.time.Period.between(dataNascimento, LocalDate.now()).getYears();
    }

    @Override
    public String toString() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        return String.format("Senha %s | %s | CPF %s | Tel %s | Nasc. %s (%d anos)",
                senha, nome, cpf, telefone, dataNascimento.format(f), getIdade());
    }
}

/** Regras da fila: CPF único, senha única e prioridade por maior idade. */
class Fila {
    private final PriorityQueue<Pessoa> fila;
    private final Set<String> cpfsNaFila = new HashSet<>();
    private int proximaSenha = 1;
    private long proximaOrdem = 1;

    Fila() {
        // Mais velho primeiro (data de nascimento mais antiga).
        // Empate na data: quem chegou primeiro é chamado primeiro.
        fila = new PriorityQueue<>(
                Comparator.comparing(Pessoa::getDataNascimento)
                          .thenComparingLong(Pessoa::getOrdemChegada));
    }

    public Pessoa cadastrar(String nome, String cpf, String telefone, LocalDate nascimento) {
        if (nome == null || nome.isBlank())
            throw new IllegalArgumentException("Nome não pode ser vazio.");
        if (telefone == null || telefone.isBlank())
            throw new IllegalArgumentException("Telefone não pode ser vazio.");
        if (nascimento == null || nascimento.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Data de nascimento inválida.");

        String cpfLimpo = normalizarCpf(cpf);
        if (!cpfValido(cpfLimpo))
            throw new IllegalArgumentException("CPF inválido.");
        if (cpfsNaFila.contains(cpfLimpo))
            throw new IllegalArgumentException("Já existe uma pessoa cadastrada com esse CPF.");

        String senha = String.format("S%04d", proximaSenha++);
        Pessoa p = new Pessoa(nome.trim(), cpfLimpo, telefone.trim(), nascimento,
                senha, proximaOrdem++);
        fila.add(p);
        cpfsNaFila.add(cpfLimpo);
        return p;
    }

    /** Chama (remove) a pessoa de maior prioridade. Retorna null se a fila estiver vazia. */
    public Pessoa chamarProximo() {
        Pessoa p = fila.poll();
        if (p != null) cpfsNaFila.remove(p.getCpf());
        return p;
    }

    /** Lista as pessoas na ordem em que serão chamadas, sem alterar a fila. */
    public List<Pessoa> listarOrdemDeChamada() {
        return fila.stream()
                .sorted(fila.comparator())
                .toList();
    }

    public boolean estaVazia() { return fila.isEmpty(); }

    public int tamanho() { return fila.size(); }

    private static String normalizarCpf(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    private static boolean cpfValido(String cpf) {
        if (cpf.length() != 11 || cpf.chars().distinct().count() == 1) return false;
        for (int t = 9; t <= 10; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++)
                soma += (cpf.charAt(i) - '0') * (t + 1 - i);
            int digito = (soma * 10) % 11 % 10;
            if (digito != cpf.charAt(t) - '0') return false;
        }
        return true;
    }
}

/** Interface de console. */
public class FilaAtendimento {
    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public static void main(String[] args) {
        Fila fila = new Fila();
        Scanner in = new Scanner(System.in);
        int opcao;

        do {
            System.out.println("\n===== FILA DE ATENDIMENTO =====");
            System.out.println("1 - Cadastrar pessoa na fila");
            System.out.println("2 - Chamar próximo");
            System.out.println("3 - Listar fila (ordem de chamada)");
            System.out.println("0 - Sair");
            System.out.print("Opção: ");

            try {
                opcao = Integer.parseInt(in.nextLine().trim());
            } catch (NumberFormatException e) {
                opcao = -1;
            }

            switch (opcao) {
                case 1 -> cadastrar(fila, in);
                case 2 -> chamar(fila);
                case 3 -> listar(fila);
                case 0 -> System.out.println("Encerrando...");
                default -> System.out.println("Opção inválida.");
            }
        } while (opcao != 0);
    }

    private static void cadastrar(Fila fila, Scanner in) {
        try {
            System.out.print("Nome: ");
            String nome = in.nextLine();
            System.out.print("CPF: ");
            String cpf = in.nextLine();
            System.out.print("Telefone: ");
            String telefone = in.nextLine();
            System.out.print("Data de nascimento (dd/MM/aaaa): ");
            LocalDate nasc = LocalDate.parse(in.nextLine().trim(), FORMATO_DATA);

            Pessoa p = fila.cadastrar(nome, cpf, telefone, nasc);
            System.out.println("Cadastrado com sucesso! Sua senha é: " + p.getSenha());
        } catch (DateTimeParseException e) {
            System.out.println("Erro: data inválida. Use o formato dd/MM/aaaa.");
        } catch (IllegalArgumentException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    private static void chamar(Fila fila) {
        Pessoa p = fila.chamarProximo();
        if (p == null) {
            System.out.println("Não há ninguém aguardando.");
        } else {
            System.out.println(">>> Chamando: senha " + p.getSenha() + " - " + p.getNome());
        }
    }

    private static void listar(Fila fila) {
        if (fila.estaVazia()) {
            System.out.println("A fila está vazia.");
            return;
        }
        System.out.println("Aguardando (" + fila.tamanho() + "):");
        int pos = 1;
        for (Pessoa p : fila.listarOrdemDeChamada()) {
            System.out.println(pos++ + "º - " + p);
        }
    }
}
