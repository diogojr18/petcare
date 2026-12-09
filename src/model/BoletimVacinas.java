package model;

public class BoletimVacinas {
    private String vacinas;
    private String tipoDeVacina;
    private String dataAdministracao;
    private String validade;
    private String dataProximaDose;

    public BoletimVacinas() {
    }

    public BoletimVacinas(String vacinas, String tipoDeVacina, String dataAdministracao, String validade,
            String dataProximaDose) {
        this.vacinas = vacinas;
        this.tipoDeVacina = tipoDeVacina;
        this.dataAdministracao = dataAdministracao;
        this.validade = validade;
        this.dataProximaDose = dataProximaDose;
    }

    public void registarAdministracao() {
        System.out.println("Administração registada em " + dataAdministracao + " para a vacina " + tipoDeVacina);
    }

    public String calcularProximaDose() {
        return dataProximaDose;
    }

    public void gerarAlerta() {
        System.out.println("Alerta de vacina gerado para " + tipoDeVacina);
    }

    public void exportarPDF() {
        System.out.println("Boletim de vacinas exportado como PDF.");
    }

    public String getVacinas() {
        return vacinas;
    }

    public String getTipoDeVacina() {
        return tipoDeVacina;
    }

    public String getDataAdministracao() {
        return dataAdministracao;
    }

    public String getValidade() {
        return validade;
    }

    public String getDataProximaDose() {
        return dataProximaDose;
    }

}
