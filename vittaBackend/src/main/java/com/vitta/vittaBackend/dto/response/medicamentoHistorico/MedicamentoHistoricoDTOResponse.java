package com.vitta.vittaBackend.dto.response.medicamentoHistorico;

import com.vitta.vittaBackend.dto.response.agendamento.AgendamentoResumoDTOResponse;
import com.vitta.vittaBackend.dto.response.medication.MedicationSummaryDTOResponse;
import com.vitta.vittaBackend.dto.response.treatment.TreatmentSummaryDTOResponse;
import com.vitta.vittaBackend.entity.Medication;
import com.vitta.vittaBackend.entity.MedicamentoHistorico;
import com.vitta.vittaBackend.enums.GeneralStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.function.Function;

public class MedicamentoHistoricoDTOResponse {
    private Integer id;
    private LocalDateTime horaDoUso;
    private BigDecimal doseTomada;
    private String observacao;
    private GeneralStatus historicoStatus;
    private TreatmentSummaryDTOResponse treatment;
    private AgendamentoResumoDTOResponse agendamento;
    private MedicationSummaryDTOResponse medication;

    private String nomeTratamento;
    private String nomeMedicamento;

    public MedicamentoHistoricoDTOResponse() {
    }

    public MedicamentoHistoricoDTOResponse(MedicamentoHistorico historicoEntity, Function<Medication, MedicationSummaryDTOResponse> toMedicationSummary) {
        this.id = historicoEntity.getId();
        this.horaDoUso = historicoEntity.getHoraDoUso();
        this.doseTomada = historicoEntity.getDoseTomada();
        this.observacao = historicoEntity.getObservacao();
        this.historicoStatus = historicoEntity.getHistoricoStatus();

        if (historicoEntity.getAgendamento() != null) {
            this.agendamento = new AgendamentoResumoDTOResponse(historicoEntity.getAgendamento());

            if (historicoEntity.getAgendamento().getTreatment() != null) {
                this.treatment = TreatmentSummaryDTOResponse.of(historicoEntity.getAgendamento().getTreatment(), toMedicationSummary.apply(historicoEntity.getAgendamento().getTreatment().getMedication()));

                if (historicoEntity.getAgendamento().getTreatment().getMedication() != null) {
                    this.medication = toMedicationSummary.apply(historicoEntity.getAgendamento().getTreatment().getMedication());
                }
            }
        }

        if (historicoEntity.getAgendamento() != null && historicoEntity.getAgendamento().getTreatment() != null) {
            this.nomeTratamento = historicoEntity.getAgendamento().getTreatment().getName();

            if (historicoEntity.getAgendamento().getTreatment().getMedication() != null) {
                this.nomeMedicamento = historicoEntity.getAgendamento().getTreatment().getMedication().getName();
            } else {
                this.nomeMedicamento = "Medicamento Excluído";
            }
        } else {
            this.nomeTratamento = "Tratamento Excluído";
            this.nomeMedicamento = "-";
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDateTime getHoraDoUso() {
        return horaDoUso;
    }

    public void setHoraDoUso(LocalDateTime horaDoUso) {
        this.horaDoUso = horaDoUso;
    }

    public BigDecimal getDoseTomada() {
        return doseTomada;
    }

    public void setDoseTomada(BigDecimal doseTomada) {
        this.doseTomada = doseTomada;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public GeneralStatus getHistoricoStatus() {
        return historicoStatus;
    }

    public void setHistoricoStatus(GeneralStatus historicoStatus) {
        this.historicoStatus = historicoStatus;
    }

    public TreatmentSummaryDTOResponse getTreatment() {
        return treatment;
    }

    public void setTreatment(TreatmentSummaryDTOResponse treatment) {
        this.treatment = treatment;
    }

    public AgendamentoResumoDTOResponse getAgendamento() {
        return agendamento;
    }

    public void setAgendamento(AgendamentoResumoDTOResponse agendamento) {
        this.agendamento = agendamento;
    }

    public MedicationSummaryDTOResponse getMedication() {
        return medication;
    }

    public void setMedication(MedicationSummaryDTOResponse medication) {
        this.medication = medication;
    }

    public String getNomeTratamento() {
        return nomeTratamento;
    }

    public void setNomeTratamento(String nomeTratamento) {
        this.nomeTratamento = nomeTratamento;
    }

    public String getNomeMedicamento() {
        return nomeMedicamento;
    }

    public void setNomeMedicamento(String nomeMedicamento) {
        this.nomeMedicamento = nomeMedicamento;
    }
}
