package model;

import java.util.ArrayList;
import java.util.List;

public class Utilizador {
    private String nome;
    private String email;
    private String password;
    private Animal animal; // Cada utilizador tem apenas um animal

    // Lista simples para guardar os utilizadores
    private static List<Utilizador> listaUtilizadores = new ArrayList<>();

    // Construtor com os campos necessários
    public Utilizador(String nome, String email, String password) {
        this.nome = nome;
        this.email = email;
        this.password = password;
        adicionarUtilizador(this);
    }

    // Getters e Setters
    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        
        this.nome = nome;
        
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Animal getAnimal() {
        return animal;
    }

    public void setAnimal(Animal animal) {
        this.animal = animal;
    }

    // Método para obter a lista de utilizadores
    public static List<Utilizador> getListaUtilizadores() {
        return listaUtilizadores;
    }

    // Método para adicionar um utilizador à lista
    public static void adicionarUtilizador(Utilizador utilizador) {
        listaUtilizadores.add(utilizador);
        System.out.println("Utilizador adicionado com sucesso!");
    }

    // Método para imprimir os dados do utilizador
    public String imprimirDadosUtilizador() {
        return "Utilizador:\n" +
               "  Nome: " + nome + "\n" +
               "  Email: " + email + "\n" +
               "  Password: " + password;
    }

    public static void carregarDadosUtilizadores() {
        // Criar um exemplo de utilizador
        Utilizador utilizador = new Utilizador("Diogo", "dfilipe.soares@gmail.com", "senha123");
        // Adicionar mais utilizadores
        Utilizador utilizador2 = new Utilizador("Maria Oliveira", "maria.oliveira@email.com", "senha456");
        Utilizador utilizador3 = new Utilizador("Carlos Santos", "carlos.santos@email.com", "senha789");
    }

    public static void imprimirListaUtilizadoresRegistados() {
        System.out.println("\n Impressao da lista de utilizadores registados: ");
        for (Utilizador utilizador : listaUtilizadores) {
            System.out.println(utilizador.imprimirDadosUtilizador());
        }
    }

    }
