package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.agendamento.AgendamentoAtualizarDTORequest;
import com.vitta.vittaBackend.dto.request.agendamento.AgendamentoDTORequest;
import com.vitta.vittaBackend.dto.request.medicamentoHistorico.RegistrarUsoDTORequest;
import com.vitta.vittaBackend.dto.response.agenda.AgendaDoDiaDTOResponse;
import com.vitta.vittaBackend.dto.response.agendamento.AgendamentoDTOResponse;
import com.vitta.vittaBackend.dto.response.agendamento.AgendamentoResumoDTOResponse;
import com.vitta.vittaBackend.dto.response.medicamentoHistorico.MedicamentoHistoricoDTOResponse;
import com.vitta.vittaBackend.entity.Agendamento;
import com.vitta.vittaBackend.entity.MedicamentoHistorico;
import com.vitta.vittaBackend.entity.Treatment;
import com.vitta.vittaBackend.entity.User;
import com.vitta.vittaBackend.enums.agendamento.AgendamentoStatus;
import com.vitta.vittaBackend.enums.treatment.TreatmentStatus;
import com.vitta.vittaBackend.repository.AgendamentoRepository;
import com.vitta.vittaBackend.repository.TreatmentRepository;
import com.vitta.vittaBackend.repository.UserRepository;
import com.vitta.vittaBackend.exception.BusinessRuleException;
import com.vitta.vittaBackend.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AgendamentoService {

    private final AgendamentoRepository agendamentoRepository;
    private final UserRepository userRepository;
    private final TreatmentRepository treatmentRepository;
    private final TreatmentService treatmentService;
    private final MedicationService medicationService;

    public AgendamentoService(
            AgendamentoRepository agendamentoRepository,
            UserRepository userRepository,
            TreatmentRepository treatmentRepository,
            TreatmentService treatmentService,
            MedicationService medicationService
    ) {
        this.agendamentoRepository = agendamentoRepository;
        this.userRepository = userRepository;
        this.treatmentRepository = treatmentRepository;
        this.treatmentService = treatmentService;
        this.medicationService = medicationService;
    }

    /**
     * Lista os agendamentos ativos de um usuário, com filtros opcionais de data.
     * @param userId O ID do usuário autenticado.
     * @param dataInicio Data inicial (opcional) para o filtro.
     * @param dataFim Data final (opcional) para o filtro.
     * @return Uma lista de AgendamentosDTOResponse
     */
    public List<AgendamentoDTOResponse> listarAgendamentosDoUser(
            Integer userId, LocalDate dataInicio, LocalDate dataFim
    ) {
        LocalDateTime inicioIntervalo = (dataInicio != null) ? dataInicio.atStartOfDay() : null;

        LocalDateTime fimIntervalo = (dataFim != null) ? dataFim.plusDays(1).atStartOfDay() : null;

        return agendamentoRepository.listarAgendamentosAtivos(userId, inicioIntervalo, fimIntervalo)
                .stream()
                .map(agendamento -> new AgendamentoDTOResponse(agendamento, medicationService::toSummary))
                .collect(Collectors.toList());
    }

    /**
     * Busca um único agendamento pelo seu ID, garantindo que ele pertença ao usuário.
     * @param agendamentoId O ID do agendamento a ser buscado.
     * @param userId O ID do usuário autenticado.
     * @return O AgendamentoDTOResponse correspondente.
     */
    public AgendamentoDTOResponse listarAgendamentoPorId(Integer agendamentoId, Integer userId) {
        Agendamento agendamento = validarAgendamento(agendamentoId, userId);
        return new AgendamentoDTOResponse(agendamento, medicationService::toSummary);
    }

    /**
     * Busca e retorna uma lista detalhada de agendamentos para um tratamento específico.
     * <p>
     * A consulta valida se o tratamento pertence ao usuário informado, garantindo a segurança dos dados.
     *
     * @param treatmentId O ID do tratamento a ser consultado.
     * @param userId    O ID do usuário para verificação de permissão.
     * @return Lista com os detalhes dos agendamentos do tratamento, ou uma lista vazia se não houver nenhum.
     * @throws ResourceNotFoundException se o tratamento não existir ou não pertencer ao usuário.
     */
    public List<AgendamentoDTOResponse> listarAgendamentosDoTratamento(Integer treatmentId, Integer userId) {
        boolean tratamentoValido = treatmentRepository.existsByIdAndUserId(treatmentId, userId);

        if (!tratamentoValido) {
            throw new ResourceNotFoundException("Tratamento não encontrado.");
        }

        List<Agendamento> agendamentosDoTratamento = agendamentoRepository.findAllByTreatmentIdAndUserId(treatmentId, userId);

        return agendamentosDoTratamento.stream()
                .map(agendamento -> new AgendamentoDTOResponse(agendamento, medicationService::toSummary))
                .collect(Collectors.toList());
    }

    /**
     * Cria um novo agendamento para o usuário autenticado.
     * O ID do usuário é obtido do contexto de segurança, não do DTO.
     * @param agendamentoDTORequest DTO com os dados do novo agendamento.
     * @param userId O ID do usuário autenticado.
     * @return O AgendamentoDTOResponse do novo agendamento.
     */
    @Transactional
    public AgendamentoDTOResponse criarAgendamento(AgendamentoDTORequest agendamentoDTORequest, Integer userId) {
        User user = userRepository.getReferenceById(userId);

        Treatment treatment = treatmentRepository.findByIdAndUserIdAndStatusIn(
                        agendamentoDTORequest.getTreatmentId(), userId, List.of(TreatmentStatus.ACTIVE, TreatmentStatus.COMPLETED))
                .orElseThrow(() -> new ResourceNotFoundException("Tratamento não encontrado."));
        // fazer as verificações de regra de negócio para garantir
        // que não crie agendamentos associados a tratamentos inválidos
        if (treatment.getStatus() != TreatmentStatus.ACTIVE) {
            throw new BusinessRuleException("Não é possível criar um agendamento para um tratamento que não está ativo.");
        }
        LocalDate dataInicioTratamento = treatment.getStartDate();
        LocalDate dataTerminoTratamento = treatment.getEndDate();

        // conversão para LocalDateTime para poder usar as
        // funções necessários para validar as condicionais
        LocalDateTime inicioTratamento = dataInicioTratamento.atStartOfDay();

        if (agendamentoDTORequest.getHorarioDoAgendamento().isBefore(inicioTratamento)) {
            throw new BusinessRuleException("A data do agendamento não pode ser antes do início do tratamento.");
        }
        if (dataTerminoTratamento != null) {
            LocalDateTime fimTratamento = dataTerminoTratamento.atTime(LocalTime.MAX);
            if (agendamentoDTORequest.getHorarioDoAgendamento().isAfter(fimTratamento)) {
                throw new BusinessRuleException("A data do agendamento não pode ser depois do fim do tratamento.");
            }
        }

        Agendamento agendamento = new Agendamento();

        agendamento.setHorarioDoAgendamento(agendamentoDTORequest.getHorarioDoAgendamento());

        agendamento.setTipoDeAlerta(agendamentoDTORequest.getTipoDeAlerta() != null
                ? agendamentoDTORequest.getTipoDeAlerta()
                : treatment.getAlertType());

        agendamento.setTreatment(treatment);
        agendamento.setUser(user);

        Agendamento agendamentoSalvo = agendamentoRepository.save(agendamento);
        return new AgendamentoDTOResponse(agendamentoSalvo, medicationService::toSummary);
    }

    /**
     * Atualiza um agendamento existente, garantindo que ele pertença ao usuário.
     * @param agendamentoId O ID do agendamento a ser atualizado.
     * @param userId O ID do usuário autenticado.
     * @param agendamentoAtualizarDTORequest DTO com os dados de atualização.
     * @return O AgendamentoDTOResponse atualizado.
     */
    @Transactional
    public AgendamentoDTOResponse atualizarAgendamento(Integer agendamentoId, Integer userId, AgendamentoAtualizarDTORequest agendamentoAtualizarDTORequest) {
        Agendamento agendamentoBuscado = validarAgendamento(agendamentoId, userId);

            agendamentoBuscado.setHorarioDoAgendamento(agendamentoAtualizarDTORequest.getHorarioDoAgendamento());

            if (agendamentoAtualizarDTORequest.getTipoDeAlerta() != null) {
                agendamentoBuscado.setTipoDeAlerta(agendamentoAtualizarDTORequest.getTipoDeAlerta());
            }

            // converte o Integer que vem do AtualizarDTORequest para o Enum AgendamentoStatus
            if (agendamentoAtualizarDTORequest.getStatus() != null) {
                agendamentoBuscado.setStatus(
                        AgendamentoStatus.fromCodigo(agendamentoAtualizarDTORequest.getStatus())
                );
            }

            Agendamento agendamentoRecebido = agendamentoRepository.save(agendamentoBuscado);
            return new AgendamentoDTOResponse(agendamentoRecebido, medicationService::toSummary);
    }

    /**
     * Realiza a exclusão lógica de um agendamento, garantindo que ele pertença ao usuário.
     * @param agendamentoId O ID do agendamento a ser deletado.
     * @param userId O ID do usuário autenticado.
     */
    @Transactional
    public void deletarAgendamento(Integer agendamentoId, Integer userId) { agendamentoRepository.apagarLogicoAgendamento(agendamentoId, userId); }


    /**
     * Valida a existência de um agendamento e a sua posse pelo usuário especificado.
     * <p>
     * Este é um método auxiliar privado que busca um agendamento no repositório
     * usando tanto o ID do agendamento quanto o ID do usuário. Ele serve como uma
     * verificação de segurança e existência antes de qualquer operação de atualização ou exclusão.
     *
     * @param agendamentoId O ID do agendamento a ser validado e buscado.
     * @param userId O ID do usuário que deve ser o proprietário do agendamento.
     * @return A entidade {@link Agendamento} encontrada, caso seja válida e pertença ao usuário.
     * @throws ResourceNotFoundException se o agendamento não for encontrado ou não pertencer ao usuário especificado.
     */
    public Agendamento validarAgendamento(Integer agendamentoId, Integer userId) {
        Agendamento agendamento = agendamentoRepository.listarAgendamentoPorId(agendamentoId, userId);
        if (agendamento == null) {
            throw new ResourceNotFoundException("Agendamento não encontrado.");
        }
        return agendamento;
    }

    /**
     * Conclui um agendamento de medicamento, alterando seu status para TOMADO e registrando o histórico do uso.
     * <p>
     * Este método orquestra a lógica de negócio para confirmar a toma de um medicamento. Ele primeiro valida
     * se o agendamento alvo existe e se está com o status PENDENTE. Se as condições forem atendidas,
     * o status do agendamento é atualizado e um novo registro {@link MedicamentoHistorico} é criado com os
     * detalhes fornecidos e associado ao usuário que realizou a ação.
     * <p>
     *
     * @param registroDoUso DTO contendo os dados da conclusão.
     * @param userId     O ID do usuário autenticado que está realizando a operação.
     * @return Um {@link MedicamentoHistoricoDTOResponse} representando o novo registro de histórico que foi criado.
     * @throws ResourceNotFoundException se o agendamento com o ID fornecido não for encontrado.
     * @throws BusinessRuleException se o agendamento já foi concluído ou cancelado (não está com status PENDENTE).
     */
    @Transactional
    public MedicamentoHistoricoDTOResponse concluirAgendamento(Integer agendamentoId, RegistrarUsoDTORequest registroDoUso, Integer userId) {

        User user = userRepository.getReferenceById(userId);

        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Agendamento não encontrado."));

        if (!agendamento.getTreatment().getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Agendamento não encontrado.");
        }

        if (agendamento.getStatus() != AgendamentoStatus.PENDENTE) {
            throw new BusinessRuleException("Este agendamento já foi concluído ou cancelado.");
        }

        MedicamentoHistorico novoHistorico = new MedicamentoHistorico();
        novoHistorico.setAgendamento(agendamento);
        novoHistorico.setHoraDoUso(registroDoUso.getHoraDoUso());
        novoHistorico.setDoseTomada(registroDoUso.getDoseTomada());
        novoHistorico.setObservacao(registroDoUso.getObservacao());
        novoHistorico.setUser(user);

        agendamento.setMedicamentoHistorico(novoHistorico);
        agendamento.setStatus(AgendamentoStatus.TOMADO);

        Agendamento agendamentoSalvo = agendamentoRepository.save(agendamento);

        treatmentService.completeIfNoUpcomingDoses(agendamento.getTreatment());

        return converterHistoricoParaDTO(agendamentoSalvo.getMedicamentoHistorico());
    }


    /**
     * Converte uma entidade {@link MedicamentoHistorico} em seu respectivo DTO de resposta, {@link MedicamentoHistoricoDTOResponse}.
     * <p>
     * Este método atua como um mapeador, transformando o objeto do domínio (entidade JPA) em um
     * Objeto de Transferência de Dados (DTO) seguro para ser exposto na API. Ele seleciona os campos
     * relevantes do histórico e também converte entidades aninhadas, como {@link Agendamento} e {@link Medicamento},
     * para seus respectivos DTOs de resumo.
     * <p>
     * Se o objeto de histórico fornecido for nulo, o método retornará nulo.
     *
     * @param historico A entidade {@link MedicamentoHistorico} a ser convertida.
     * @return O {@link MedicamentoHistoricoDTOResponse} correspondente, ou null se a entrada for nula.
     */
    private MedicamentoHistoricoDTOResponse converterHistoricoParaDTO(MedicamentoHistorico historico) {
        if (historico == null) {
            return null;
        }

        MedicamentoHistoricoDTOResponse dto = new MedicamentoHistoricoDTOResponse();
        dto.setId(historico.getId());
        dto.setHoraDoUso(historico.getHoraDoUso());
        dto.setDoseTomada(historico.getDoseTomada());
        dto.setObservacao(historico.getObservacao());
        dto.setHistoricoStatus(historico.getHistoricoStatus());

        if (historico.getAgendamento() != null) {
            dto.setAgendamento(new AgendamentoResumoDTOResponse(historico.getAgendamento()));
        }

        if (historico.getAgendamento() != null && historico.getAgendamento().getTreatment().getMedication() != null) {
            dto.setMedication(medicationService.toSummary(historico.getAgendamento().getTreatment().getMedication()));
        }

        return dto;
    }

    private AgendaDoDiaDTOResponse converterParaResponseDTO(Agendamento agendamento) {
        AgendaDoDiaDTOResponse agendaDoDiaDTOResponse = new AgendaDoDiaDTOResponse();

        agendaDoDiaDTOResponse.setAgendamentoId(agendamento.getId());
        agendaDoDiaDTOResponse.setHorario(agendamento.getHorarioDoAgendamento());
        agendaDoDiaDTOResponse.setStatusDoAgendamento(agendamento.getStatus());

        agendaDoDiaDTOResponse.setNomeMedicamento(agendamento.getTreatment().getMedication().getName());
        agendaDoDiaDTOResponse.setDosagem(agendamento.getTreatment().getDosage());
        agendaDoDiaDTOResponse.setInstrucoes(agendamento.getTreatment().getInstructions());

        if (agendamento.getMedicamentoHistorico() != null) {
            agendaDoDiaDTOResponse.setHistorico(new MedicamentoHistoricoDTOResponse(agendamento.getMedicamentoHistorico(), medicationService::toSummary));
        }

        return agendaDoDiaDTOResponse;
    }

}
