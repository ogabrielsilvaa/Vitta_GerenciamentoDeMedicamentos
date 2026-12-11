package com.vitta.vittaBackend.dto.response.agendamento;

import com.vitta.vittaBackend.dto.response.medicamentoHistorico.MedicamentoHistoricoResumoDTOResponse;
import com.vitta.vittaBackend.dto.response.treatment.TreatmentSummaryDTOResponse;
import com.vitta.vittaBackend.dto.response.user.UserSummaryDTOResponse;
import com.vitta.vittaBackend.dto.response.medication.MedicationSummaryDTOResponse;
import com.vitta.vittaBackend.entity.Agendamento;
import com.vitta.vittaBackend.entity.Medication;
import com.vitta.vittaBackend.enums.agendamento.AgendamentoStatus;
import com.vitta.vittaBackend.enums.AlertType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.function.Function;

public class AgendamentoDTOResponse {

    private Integer id;
    private LocalDateTime horarioDoAgendamento;
    private AlertType tipoDeAlerta;
    private AgendamentoStatus status;
    private UserSummaryDTOResponse user;
    private TreatmentSummaryDTOResponse treatment;
    private MedicamentoHistoricoResumoDTOResponse historicoDoMedicamentoTomado;

    public AgendamentoDTOResponse() {
    }

    /**
     * Construtor de mapeamento a partir da entidade Agendamento.
     * @param agendamentoEntity A entidade vinda do banco de dados.
     * @param toMedicationSummary Monta o resumo do medicamento (com a URL assinada da foto).
     */
    public AgendamentoDTOResponse(Agendamento agendamentoEntity, Function<Medication, MedicationSummaryDTOResponse> toMedicationSummary) {
        this.id = agendamentoEntity.getId();
        this.horarioDoAgendamento = agendamentoEntity.getHorarioDoAgendamento();
        this.tipoDeAlerta = agendamentoEntity.getTipoDeAlerta();
        this.status = agendamentoEntity.getStatus();

        if (agendamentoEntity.getUser() != null) {
            this.user = UserSummaryDTOResponse.of(agendamentoEntity.getUser());
        }

        if (agendamentoEntity.getTreatment() != null) {
            this.treatment = TreatmentSummaryDTOResponse.of(agendamentoEntity.getTreatment(), toMedicationSummary.apply(agendamentoEntity.getTreatment().getMedication()));
        }

        if (agendamentoEntity.getMedicamentoHistorico() != null) {
            this.historicoDoMedicamentoTomado = new MedicamentoHistoricoResumoDTOResponse(agendamentoEntity.getMedicamentoHistorico());
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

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

    public AgendamentoStatus getStatus() {
        return status;
    }

    public void setStatus(AgendamentoStatus status) {
        this.status = status;
    }

    public UserSummaryDTOResponse getUser() {
        return user;
    }

    public void setUser(UserSummaryDTOResponse user) {
        this.user = user;
    }

    public TreatmentSummaryDTOResponse getTreatment() {
        return treatment;
    }

    public void setTreatment(TreatmentSummaryDTOResponse treatment) {
        this.treatment = treatment;
    }

    public MedicamentoHistoricoResumoDTOResponse getHistoricoDoMedicamentoTomado() {
        return historicoDoMedicamentoTomado;
    }

    public void setHistoricoDoMedicamentoTomado(MedicamentoHistoricoResumoDTOResponse historicoDoMedicamentoTomado) {
        this.historicoDoMedicamentoTomado = historicoDoMedicamentoTomado;
    }
}
