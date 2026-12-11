package com.vitta.vittaBackend.dto.request.agendamento;

import com.vitta.vittaBackend.enums.AlertType;
import java.time.LocalDateTime;

public class AgendamentoDTORequest {

    private LocalDateTime horarioDoAgendamento;
    private AlertType tipoDeAlerta;
    private Integer treatmentId;

    public LocalDateTime getHorarioDoAgendamento() {
        return horarioDoAgendamento;
    }

    public void setHorarioDoAgendamento(LocalDateTime horarioDoAgendamento) {
        this.horarioDoAgendamento = horarioDoAgendamento;
    }

    public AlertType getTipoDeAlerta() {
        return tipoDeAlerta;
    }

    public void setTipoDeAlerta(AlertType tipoDeAlerta) {
        this.tipoDeAlerta = tipoDeAlerta;
    }

    public Integer getTreatmentId() {
        return treatmentId;
    }

    public void setTreatmentId(Integer treatmentId) {
        this.treatmentId = treatmentId;
    }

}
