package model;

import java.util.Scanner;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Animal {
    static Scanner ler = new Scanner(System.in);
    private static final String DATABASE_URL = System.getenv().getOrDefault(
            "PETCARE_DB_URL",
            "jdbc:mysql://localhost:3306/petcare?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC");
    private static final String DATABASE_USER = System.getenv().getOrDefault("PETCARE_DB_USER", "root");
    private static final String DATABASE_PASSWORD = System.getenv().getOrDefault("PETCARE_DB_PASSWORD", "");

    private String numeroMicrochip;
    private String especie;
    private String raca;
    private String sexo;
    private String dataNascimento;
    private String foto;
    private String estado;
    private Utilizador dono; // Cada animal tem um dono
    private String nome; // Nome do animal

    // Guarda o animal diretamente na base de dados.
    public static void adicionarAnimal(Animal animal) {
        if (animal == null || animal.especie == null
                || (!animal.especie.equalsIgnoreCase("Cão")
                && !animal.especie.equalsIgnoreCase("Gato"))) {
            System.out.println("A PetCare aceita apenas cães e gatos.");
            return;
        }
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO animais "
                     + "(id_utilizador, nome, especie, raca, sexo, data_nascimento, fotografia, estado) "
                     + "VALUES ((SELECT id_utilizador FROM utilizadores ORDER BY id_utilizador LIMIT 1), "
                     + "?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, animal.nome);
            statement.setString(2, animal.especie.equalsIgnoreCase("Gato") ? "gato" : "cao");
            statement.setString(3, animal.raca);
            statement.setString(4, databaseSex(animal.sexo));
            statement.setDate(5, databaseDate(animal.dataNascimento));
            statement.setString(6, animal.foto);
            statement.setString(7, animal.estado == null ? "ativo" : animal.estado.toLowerCase());
            statement.executeUpdate();
            System.out.println("Animal guardado na base de dados.");
        } catch (SQLException exception) {
            throw new IllegalStateException("Não foi possível guardar o animal na base de dados.", exception);
        }
    }

    // Método para imprimir os dados do animal
    public String imprimirDadosAnimal() {
        return "Animal:\n" +
               "  Nome: " + nome + "\n" + // Adicionado o nome do animal
               "  Número Microchip: " + numeroMicrochip + "\n" +
               "  Espécie: " + especie + "\n" +
               "  Raça: " + raca + "\n" +
               "  Sexo: " + sexo + "\n" +
               "  Data de Nascimento: " + dataNascimento + "\n" +
               "  Foto: " + foto + "\n" +
               "  Estado: " + estado;
    }

    // Método para imprimir o nome do animal
    public void imprimirNomeAnimal() {
        if (this.nome != null && !this.nome.isEmpty()) {
            System.out.println("Nome do animal: " + this.nome);
        } else {
            System.out.println("O animal não possui um nome definido.");
        }
    }

    // Métodos setters para os atributos
    public void setNumeroMicrochip(String numeroMicrochip) {
        this.numeroMicrochip = numeroMicrochip;
    }

    public void setEspecie(String especie) {
        this.especie = especie;
    }

    public void setRaca(String raca) {
        this.raca = raca;
    }

    public void setSexo(String sexo) {
        this.sexo = sexo;
    }

    public void setDataNascimento(String dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Utilizador getDono() {
        return dono;
    }

    public void setDono(Utilizador dono) {
        this.dono = dono;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public static void carregarDadosAnimais() {
        // Os animais existentes são lidos da base de dados quando necessário.
    }

    public static void imprimirListaAnimaisRegistados() {
        boolean continua = true;
        do{
        imprimirMenuAnimais();

            System.out.println("Escolha uma opção para filtrar os animais (1-5): ");
            int opcao = ler.nextInt();
            switch (opcao) {
                case 1:
                    // Filtrar por caes
                    imprimirAnimaisPorEspecie("Cão");
                break;
                case 2:
                    // Filtrar por gatos
                    imprimirAnimaisPorEspecie("Gato");
                    break;
                case 3:
                    // Mostrar todos os animais
                    imprimirAnimaisPorEspecie(null);
                    break;
                    case 0:
                    // Voltar ao menu principal
                    continua = false;
                    break;
                default:
                    System.out.println("Opção inválida!");
            }

        }while (continua);

    }

    private static void imprimirAnimaisPorEspecie(String especie) {
        boolean encontrado = false;
        String sql = "SELECT a.nome, a.especie, a.raca, a.sexo, a.data_nascimento, "
                + "a.fotografia, a.estado, m.numero AS microchip "
                + "FROM animais a LEFT JOIN microchips m ON m.id_animal = a.id_animal";
        if (especie != null) {
            sql += " WHERE a.especie = ?";
        }
        sql += " ORDER BY a.nome";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (especie != null) {
                statement.setString(1, especie.equalsIgnoreCase("Gato") ? "gato" : "cao");
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    encontrado = true;
                    System.out.println(formatDatabaseAnimal(result));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Não foi possível consultar os animais na base de dados.", exception);
        }
        if (!encontrado) {
            System.out.println("Não existem animais registados nessa categoria.");
        }
    }

    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DATABASE_URL, DATABASE_USER, DATABASE_PASSWORD);
    }

    private static String databaseSex(String sex) {
        if ("Macho".equalsIgnoreCase(sex)) return "macho";
        if ("Fêmea".equalsIgnoreCase(sex)) return "femea";
        return "desconhecido";
    }

    private static Date databaseDate(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        String normalized = value.trim();
        if (normalized.matches("\\d{2}/\\d{2}/\\d{4}")) {
            String[] parts = normalized.split("/");
            normalized = parts[2] + "-" + parts[1] + "-" + parts[0];
        }
        try {
            return Date.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Data de nascimento inválida: " + value, exception);
        }
    }

    private static String formatDatabaseAnimal(ResultSet result) throws SQLException {
        return "Animal:\n"
                + "  Nome: " + result.getString("nome") + "\n"
                + "  Número Microchip: " + valueOrDefault(result.getString("microchip"), "Por atribuir") + "\n"
                + "  Espécie: " + displaySpecies(result.getString("especie")) + "\n"
                + "  Raça: " + result.getString("raca") + "\n"
                + "  Sexo: " + displaySex(result.getString("sexo")) + "\n"
                + "  Data de Nascimento: " + valueOrDefault(result.getString("data_nascimento"), "Não indicada") + "\n"
                + "  Foto: " + valueOrDefault(result.getString("fotografia"), "Não indicada") + "\n"
                + "  Estado: " + result.getString("estado");
    }

    private static String displaySpecies(String species) {
        return "gato".equals(species) ? "Gato" : "cao".equals(species) ? "Cão" : species;
    }

    private static String displaySex(String sex) {
        return "macho".equals(sex) ? "Macho" : "femea".equals(sex) ? "Fêmea" : "Desconhecido";
    }

    private static String valueOrDefault(String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static void imprimirMenuAnimais() {
        System.out.println("\n +++ Lista de Animais Registrados: +++");
        System.out.println("1. Caes");
        System.out.println("2. Gatos");
        System.out.println("3. Todos");
        System.out.println("0. Voltar ao Menu Principal");
        System.out.println("-----------------------------");
    }
}
