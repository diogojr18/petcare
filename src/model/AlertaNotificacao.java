package model;

public class AlertaNotificacao {
    private String vacinas;
    private String idAlerta;
    private String tipoAlerta;
    private String dataAgendada;
    private String estado;
    private String metodoEnvio;

    public AlertaNotificacao() {
    }

    public AlertaNotificacao(String vacinas, String idAlerta, String tipoAlerta, String dataAgendada, String estado,
            String metodoEnvio) {
        this.vacinas = vacinas;
        this.idAlerta = idAlerta;
        this.tipoAlerta = tipoAlerta;
        this.dataAgendada = dataAgendada;
        this.estado = estado;
        this.metodoEnvio = metodoEnvio;
    }

    // Getters e Setters para Vacinas
    public String getVacinas() {
        return vacinas;
    }

    public void setVacinas(String vacinas) {
        this.vacinas = vacinas;
    }

    // Getters e Setters para ID do Alerta
    public String getIdAlerta() {
        return idAlerta;
    }

    public void setIdAlerta(String idAlerta) {
        this.idAlerta = idAlerta;
    }

    // Getters e Setters para Tipo de Alerta
    public String getTipoAlerta() {
        return tipoAlerta;
    }

    public void setTipoAlerta(String tipoAlerta) {
        this.tipoAlerta = tipoAlerta;
    }

    // Getters e Setters para Data Agendada
    public String getDataAgendada() {
        return dataAgendada;
    }

    public void setDataAgendada(String dataAgendada) {
        this.dataAgendada = dataAgendada;
    }

    // Getters e Setters para Estado
    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    // Getters e Setters para Método de Envio
    public String getMetodoEnvio() {
        return metodoEnvio;
    }

    public void setMetodoEnvio(String metodoEnvio) {
        this.metodoEnvio = metodoEnvio;
    }

    // Representação legível do objeto
    @Override
    public String toString() {
        return "Alerta de Notificação:\n" +
                "  Vacinas: " + vacinas + "\n" +
                "  ID do Alerta: " + idAlerta + "\n" +
                "  Tipo: " + tipoAlerta + "\n" +
                "  Data Agendada: " + dataAgendada + "\n" +
                "  Estado: " + estado + "\n" +
                "  Método de Envio: " + metodoEnvio;
    }

    // Método para adicionar o alerta ao trabalho
    public void adicionarAoTrabalho() {
        if (this.estado == null || this.estado.isEmpty()) {
            this.estado = "Ativo";
        }
        System.out.println("Alerta de notificação adicionado ao trabalho com sucesso!");
        System.out.println(this.toString());
    }

    // Método para remover o alerta do trabalho
    public void removerDoTrabalho() {
        this.estado = "Removido";
        System.out.println("Alerta de notificação removido do trabalho.");
    }
}
