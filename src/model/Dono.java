package model;

public class Dono {
    private String nome;
    private String nif;
    private String email;
    private String telemovel;
    private String morada;
    private String password;

    public Dono() {
    }

    public Dono(String nome, String nif, String email, String telemovel, String morada, String password) {
        this.nome = nome;
        this.nif = nif;
        this.email = email;
        this.telemovel = telemovel;
        this.morada = morada;
        this.password = password;
    }

    // Getters e Setters para Nome
    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    // Getters e Setters para NIF
    public String getNif() {
        return nif;
    }

    public void setNif(String nif) {
        this.nif = nif;
    }

    // Getters e Setters para Email
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    // Getters e Setters para Telemóvel
    public String getTelemovel() {
        return telemovel;
    }

    public void setTelemovel(String telemovel) {
        this.telemovel = telemovel;
    }

    // Getters e Setters para Morada
    public String getMorada() {
        return morada;
    }

    public void setMorada(String morada) {
        this.morada = morada;
    }

    // Getters e Setters para Password
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    
    // Dados do tutor

    public String toString() {
        return "Tutor:\n" +
                "  Nome: " + nome + "\n" +
                "  NIF: " + nif + "\n" +
                "  Email: " + email + "\n" +
                "  Telemóvel: " + telemovel + "\n" +
                "  Morada: " + morada;
    }
}