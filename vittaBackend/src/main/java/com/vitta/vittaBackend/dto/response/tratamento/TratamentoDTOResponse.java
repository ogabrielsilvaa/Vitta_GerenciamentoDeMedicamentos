package com.vitta.vittaBackend.dto.response.tratamento;

import com.vitta.vittaBackend.dto.response.agendamento.AgendamentoResumoDTOResponse;
import com.vitta.vittaBackend.dto.response.medication.MedicationSummaryDTOResponse;
import com.vitta.vittaBackend.entity.Medication;
import com.vitta.vittaBackend.dto.response.user.UserSummaryDTOResponse;
import com.vitta.vittaBackend.entity.Tratamento;
import com.vitta.vittaBackend.enums.TipoFrequencia;
import com.vitta.vittaBackend.enums.agendamento.TipoDeAlerta;
import com.vitta.vittaBackend.enums.tratamento.TratamentoStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class TratamentoDTOResponse {

    /**
     * O ID único do tratamento.
     */
    private Integer id;

    /**
     * Nome do tratamento.
     */
    private String nome;

    /**
     * A dosagem a ser administrada em cada toma.
     */
    private BigDecimal dosagem;

    /**
     * Instruções de uso em formato de texto livre.
     */
    private String instrucoes;

    /**
     * A data de início do tratamento.
     */
    private LocalDate dataDeInicio;

    /**
     * A data de término do tratamento.
     */
    private LocalDate dataDeTermino;

    /**
     * O tipo de regra para a frequência das tomas (ex: INTERVALO_HORAS).
     */
    private TipoFrequencia tipoDeFrequencia;

    /**
     * O intervalo em horas entre as doses (aplicável apenas se o tipo de frequência for INTERVALO_HORAS).
     */
    private Integer intervaloEmHoras;

    /**
     * A lista de horários específicos (ex: "08:00,16:00").
     */
    private String horariosEspecificos;

    /**
     * O status atual do tratamento (ex: ATIVO, CONCLUIDO).
     */
    private TratamentoStatus status;

    /**
     * Tipo de alerta do tratamento que usa da classe Enum.
     */
    private TipoDeAlerta tipoDeAlerta;

    /**
     * A lista de agendamentos gerados a partir deste tratamento.
     */
    private List<AgendamentoResumoDTOResponse> agendamentos;

    /**
     * DTO resumido do usuário ao qual este tratamento pertence.
     */
    private UserSummaryDTOResponse user;

    /**
     * DTO resumido do medicamento que faz parte deste tratamento.
     */
    private MedicationSummaryDTOResponse medication;

    /**

     * Construtor vazio.
     */
    public TratamentoDTOResponse() {
    }

    /**
     * Construtor de mapeamento a partir da entidade Tratamento.
     * Facilita a conversão da entidade e suas relações para este DTO.
     * @param tratamentoEntity A entidade vinda do banco de dados.
     * @param toMedicationSummary Monta o resumo do medicamento (com a URL assinada da foto).
     */
    public TratamentoDTOResponse(Tratamento tratamentoEntity, Function<Medication, MedicationSummaryDTOResponse> toMedicationSummary) {
        this.id = tratamentoEntity.getId();
        this.nome = tratamentoEntity.getNome();
        this.dosagem = tratamentoEntity.getDosagem();
        this.instrucoes = tratamentoEntity.getInstrucoes();
        this.dataDeInicio = tratamentoEntity.getDataDeInicio();
        this.dataDeTermino = tratamentoEntity.getDataDeTermino();
        this.tipoDeFrequencia = tratamentoEntity.getTipoDeFrequencia();
        this.intervaloEmHoras = tratamentoEntity.getIntervaloEmHoras();
        this.horariosEspecificos = tratamentoEntity.getHorariosEspecificos();
        this.status = tratamentoEntity.getStatus();

        if (tratamentoEntity.getAgendamentos() != null) {
            this.agendamentos = tratamentoEntity.getAgendamentos().stream()
                    .map(agendamentoEntity -> new AgendamentoResumoDTOResponse(agendamentoEntity))
                    .collect(Collectors.toList());
        } else {
            this.agendamentos = Collections.emptyList();
        }

        if (tratamentoEntity.getUser() != null) {
            this.user = UserSummaryDTOResponse.of(tratamentoEntity.getUser());
        }

        if (tratamentoEntity.getMedication() != null) {
            this.medication = toMedicationSummary.apply(tratamentoEntity.getMedication());
        }

        if (tratamentoEntity.getAgendamentos() != null && !tratamentoEntity.getAgendamentos().isEmpty()) {
            this.tipoDeAlerta = tratamentoEntity.getAgendamentos().get(0).getTipoDeAlerta();
        } else {
            this.tipoDeAlerta = null;
        }

    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getDosagem() {
        return dosagem;
    }

    public void setDosagem(BigDecimal dosagem) {
        this.dosagem = dosagem;
    }

    public String getInstrucoes() {
        return instrucoes;
    }

    public void setInstrucoes(String instrucoes) {
        this.instrucoes = instrucoes;
    }

    public LocalDate getDataDeInicio() {
        return dataDeInicio;
    }

    public void setDataDeInicio(LocalDate dataDeInicio) {
        this.dataDeInicio = dataDeInicio;
    }

    public LocalDate getDataDeTermino() {
        return dataDeTermino;
    }

    public void setDataDeTermino(LocalDate dataDeTermino) {
        this.dataDeTermino = dataDeTermino;
    }

    public TipoFrequencia getTipoDeFrequencia() {
        return tipoDeFrequencia;
    }

    public void setTipoDeFrequencia(TipoFrequencia tipoDeFrequencia) {
        this.tipoDeFrequencia = tipoDeFrequencia;
    }

    public Integer getIntervaloEmHoras() {
        return intervaloEmHoras;
    }

    public void setIntervaloEmHoras(Integer intervaloEmHoras) {
        this.intervaloEmHoras = intervaloEmHoras;
    }

    public String getHorariosEspecificos() {
        return horariosEspecificos;
    }

    public void setHorariosEspecificos(String horariosEspecificos) {
        this.horariosEspecificos = horariosEspecificos;
    }

    public TratamentoStatus getStatus() {
        return status;
    }

    public void setStatus(TratamentoStatus status) {
        this.status = status;
    }

    public TipoDeAlerta getTipoDeAlerta() {
        return tipoDeAlerta;
    }

    public void setTipoDeAlerta(TipoDeAlerta tipoDeAlerta) {
        this.tipoDeAlerta = tipoDeAlerta;
    }

    public List<AgendamentoResumoDTOResponse> getAgendamentos() {
        return agendamentos;
    }

    public void setAgendamentos(List<AgendamentoResumoDTOResponse> agendamentos) {
        this.agendamentos = agendamentos;
    }

    public UserSummaryDTOResponse getUser() {
        return user;
    }

    public void setUser(UserSummaryDTOResponse user) {
        this.user = user;
    }

    public MedicationSummaryDTOResponse getMedication() {
        return medication;
    }

    public void setMedication(MedicationSummaryDTOResponse medication) {
        this.medication = medication;
    }
}
