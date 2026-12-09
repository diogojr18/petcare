package app;

import model.Animal;
import model.Utilizador;

public class Main {
    public static void main(String[] args) throws Exception {
        Animal.carregarDadosAnimais();
        Utilizador.carregarDadosUtilizadores();
        // imprimir lista animais registados
        Animal.imprimirListaAnimaisRegistados(); 
        // imprimir lista utilizadores registados
        Utilizador.imprimirListaUtilizadoresRegistados();
    }
}
