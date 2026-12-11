package com.vitta.vittaBackend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.vitta.vittaBackend.enums.agendamento.AgendamentoStatus;
import com.vitta.vittaBackend.enums.AlertType;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "agendamento")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "agendamento_id")
    private Integer id;

    @Column(name = "agendamento_horario_do_agendamento")
    private LocalDateTime horarioDoAgendamento;

    @Column(name = "agendamento_tipo_de_alerta")
    private AlertType tipoDeAlerta;

    @Column(name = "agendamento_status")
    private AgendamentoStatus status = AgendamentoStatus.PENDENTE;

    //isso aki é para trazer a tabela MedicamentoHistorico
    @OneToOne(mappedBy = "agendamento", cascade = CascadeType.ALL)
    private MedicamentoHistorico medicamentoHistorico;

    @ManyToOne
    @JoinColumn(name = "treatment_id")
    @JsonIgnore
    private Treatment treatment;

    /**
     * O usuário ao qual este agendamento pertence.
     * Relacionamento Muitos-para-Um com a entidade User.
     */
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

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

    public MedicamentoHistorico getMedicamentoHistorico() {
        return medicamentoHistorico;
    }

    public void setMedicamentoHistorico(MedicamentoHistorico medicamentoHistorico) {
        this.medicamentoHistorico = medicamentoHistorico;
    }

    public Treatment getTreatment() {
        return treatment;
    }

    public void setTreatment(Treatment treatment) {
        this.treatment = treatment;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}
