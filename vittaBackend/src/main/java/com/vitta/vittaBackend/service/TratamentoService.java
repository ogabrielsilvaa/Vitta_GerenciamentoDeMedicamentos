package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.tratamento.TratamentoAtualizarDTORequest;
import com.vitta.vittaBackend.dto.request.tratamento.TratamentoDTORequest;
import com.vitta.vittaBackend.dto.response.tratamento.TratamentoDTOResponse;
import com.vitta.vittaBackend.entity.Agendamento;
import com.vitta.vittaBackend.entity.Medication;
import com.vitta.vittaBackend.enums.GeneralStatus;
import com.vitta.vittaBackend.entity.Tratamento;
import com.vitta.vittaBackend.entity.User;
import com.vitta.vittaBackend.enums.TipoFrequencia;
import com.vitta.vittaBackend.enums.tratamento.TratamentoStatus;
import com.vitta.vittaBackend.enums.agendamento.AgendamentoStatus;
import com.vitta.vittaBackend.enums.agendamento.TipoDeAlerta;
import com.vitta.vittaBackend.repository.AgendamentoRepository;
import com.vitta.vittaBackend.repository.MedicationRepository;
import com.vitta.vittaBackend.repository.TratamentoRepository;
import com.vitta.vittaBackend.repository.UserRepository;
import com.vitta.vittaBackend.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Camada de serviço para gerenciar a lógica de negócio dos Tratamentos.
 * Responsável por criar tratamentos e gerar os agendamentos correspondentes.
 */
@Service
public class TratamentoService {

    private final TratamentoRepository tratamentoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final MedicationRepository medicationRepository;
    private final MedicationService medicationService;
    private final UserRepository userRepository;
    private final AgendamentoService agendamentoService;

    public TratamentoService(
            TratamentoRepository tratamentoRepository,
            AgendamentoRepository agendamentoRepository,
            MedicationRepository medicationRepository,
            MedicationService medicationService,
            UserRepository userRepository,
            AgendamentoService agendamentoService
    ) {
        this.tratamentoRepository = tratamentoRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.medicationRepository = medicationRepository;
        this.medicationService = medicationService;
        this.userRepository = userRepository;
        this.agendamentoService = agendamentoService;
    }

    /**
     * Retorna uma lista de todos os tratamentos ativos de um usuário específico.
     * @param userId O ID do usuário autenticado.
     * @return Uma lista de {@link TratamentoDTOResponse}.
     */
    public List<TratamentoDTOResponse> listarTratamentos(Integer userId) {
        return tratamentoRepository.listarTratamentos(userId)
                .stream()
                .map(tratamento -> new TratamentoDTOResponse(tratamento, medicationService::toSummary))
                .collect(Collectors.toList());
    }

    /**
     * Busca um tratamento pelo seu ID, garantindo que pertença ao usuário.
     * @param tratamentoId O ID do tratamento a ser buscado.
     * @param userId O ID do usuário autenticado.
     * @return O {@link TratamentoDTOResponse} correspondente ao ID.
     */
    public TratamentoDTOResponse listarTratamentoPorId(Integer tratamentoId, Integer userId) {
        Tratamento tratamento = validarTratamento(tratamentoId, userId);
        return new TratamentoDTOResponse(tratamento, medicationService::toSummary);
    }

    /**
     * Cadastra um novo tratamento e gera os agendamentos correspondentes para o usuário autenticado.
     * @param tratamentoDTORequest O DTO contendo os dados do novo tratamento.
     * @param userId O ID do usuário autenticado (vindo do token).
     * @return O {@link TratamentoDTOResponse} do tratamento recém-criado.
     */
    @Transactional
    public TratamentoDTOResponse cadastrarTratamento(TratamentoDTORequest tratamentoDTORequest, Integer userId) {

        Medication medication = medicationRepository.findByIdAndUserIdAndStatus(
                        tratamentoDTORequest.getMedicationId(), userId, GeneralStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Medicamento não encontrado."));

        User user = userRepository.getReferenceById(userId);

        Tratamento tratamento = new Tratamento();

        tratamento.setMedication(medication);
        tratamento.setNome(tratamentoDTORequest.getNome());
        tratamento.setDosagem(tratamentoDTORequest.getDosagem());
        tratamento.setInstrucoes(tratamentoDTORequest.getInstrucoes());
        tratamento.setDataDeInicio(tratamentoDTORequest.getDataDeInicio());
        tratamento.setDataDeTermino(tratamentoDTORequest.getDataDeTermino());

        tratamento.setUser(user);

        if (tratamentoDTORequest.getTipoDeFrequencia() != null) {
            tratamento.setTipoDeFrequencia(
                    TipoFrequencia.fromCodigo(tratamentoDTORequest.getTipoDeFrequencia())
            );
        }

        tratamento.setIntervaloEmHoras(tratamentoDTORequest.getIntervaloEmHoras());
        tratamento.setHorariosEspecificos(tratamentoDTORequest.getHorariosEspecificos());


        //guardar o tipoDeAlerta em uma variável local para ser usada como parâmetro em outro método
        TipoDeAlerta tipoDeAlertaEscolhido;
        if (tratamentoDTORequest.getTipoDeAlerta() != null) {
            tipoDeAlertaEscolhido = TipoDeAlerta.fromCodigo(tratamentoDTORequest.getTipoDeAlerta());
        } else {
            //se nenhum código for enviado, usa um enum padrão
            tipoDeAlertaEscolhido = TipoDeAlerta.NOTIFICACAO_PUSH;
        }

        // gerar e salvar os agendamentos
        List<Agendamento> agendamentos = agendamentoService.gerarAgendamentosParaTratamento(tratamento, tipoDeAlertaEscolhido);
        if (agendamentos != null && !agendamentos.isEmpty()) {
            tratamento.setAgendamentos(agendamentos);
        }

        Tratamento tratamentoSalvo = tratamentoRepository.save(tratamento);
        return new TratamentoDTOResponse(tratamentoSalvo, medicationService::toSummary);
    }

    /**
     * Atualiza um tratamento existente e re-gera os agendamentos futuros se necessário.
     * @param tratamentoId O ID do tratamento a ser atualizado.
     * @param userId O ID do usuário autenticado.
     * @param tratamentoAtualizarDTORequest O DTO com os novos dados.
     * @return O {@link TratamentoDTOResponse} da entidade atualizada.
     */
    @Transactional
    public TratamentoDTOResponse atualizarTratamento(Integer tratamentoId, Integer userId, TratamentoAtualizarDTORequest tratamentoAtualizarDTORequest) {
        Tratamento tratamentoExistente = validarTratamento(tratamentoId, userId);

        boolean regerarAgendamentos = false;
        TipoDeAlerta tipoDeAlertaParaRegeracao = null;

        if (tratamentoAtualizarDTORequest.getNome() != null) {
            tratamentoExistente.setNome(tratamentoAtualizarDTORequest.getNome());
        }
        if (tratamentoAtualizarDTORequest.getDosagem() != null) {
            tratamentoExistente.setDosagem(tratamentoAtualizarDTORequest.getDosagem());
        }
        if (tratamentoAtualizarDTORequest.getInstrucoes() != null) {
            tratamentoExistente.setInstrucoes(tratamentoAtualizarDTORequest.getInstrucoes());
        }

        if (tratamentoAtualizarDTORequest.getDataDeInicio() != null && !tratamentoAtualizarDTORequest.getDataDeInicio().equals(tratamentoExistente.getDataDeInicio())) {
            tratamentoExistente.setDataDeInicio(tratamentoAtualizarDTORequest.getDataDeInicio());
            regerarAgendamentos = true;
        }
        if (tratamentoAtualizarDTORequest.getDataDeTermino() != null && !tratamentoAtualizarDTORequest.getDataDeTermino().equals(tratamentoExistente.getDataDeTermino())) {
            tratamentoExistente.setDataDeTermino(tratamentoAtualizarDTORequest.getDataDeTermino());
            regerarAgendamentos = true;
        }

        if (tratamentoAtualizarDTORequest.getTipoDeFrequencia() != null) {
            TipoFrequencia novaFrequencia = TipoFrequencia.fromCodigo(tratamentoAtualizarDTORequest.getTipoDeFrequencia());

            if (novaFrequencia != tratamentoExistente.getTipoDeFrequencia()) {
                tratamentoExistente.setTipoDeFrequencia(novaFrequencia);
                regerarAgendamentos = true;
            }

            if (tratamentoAtualizarDTORequest.getIntervaloEmHoras() != null &&
                    !tratamentoAtualizarDTORequest.getIntervaloEmHoras().equals(tratamentoExistente.getIntervaloEmHoras())) {
                tratamentoExistente.setIntervaloEmHoras(tratamentoAtualizarDTORequest.getIntervaloEmHoras());
                regerarAgendamentos = true;
            }

            if (tratamentoAtualizarDTORequest.getHorariosEspecificos() != null &&
                    !tratamentoAtualizarDTORequest.getHorariosEspecificos().equals(tratamentoExistente.getHorariosEspecificos())) {
                tratamentoExistente.setHorariosEspecificos(tratamentoAtualizarDTORequest.getHorariosEspecificos());
                regerarAgendamentos = true;
            }
        }

        if (tratamentoAtualizarDTORequest.getTipoDeAlerta() != null) {
            TipoDeAlerta novoAlerta = TipoDeAlerta.fromCodigo(tratamentoAtualizarDTORequest.getTipoDeAlerta());

            tipoDeAlertaParaRegeracao = novoAlerta;
            regerarAgendamentos = true;

        } else if (regerarAgendamentos) {
            tipoDeAlertaParaRegeracao = tratamentoExistente.getAgendamentos().stream()
                    .findFirst()
                    .map(Agendamento::getTipoDeAlerta)
                    .orElse(TipoDeAlerta.NOTIFICACAO_PUSH);
        }

        if (regerarAgendamentos) {
            tratamentoExistente.getAgendamentos().removeIf(agendamento ->
                    agendamento.getStatus() == AgendamentoStatus.PENDENTE
            );

            List<Agendamento> novosAgendamentos = agendamentoService.gerarAgendamentosFuturos(tratamentoExistente, tipoDeAlertaParaRegeracao);

            if (novosAgendamentos != null && !novosAgendamentos.isEmpty()) {
                tratamentoExistente.getAgendamentos().addAll(novosAgendamentos);
            }
        }

        Tratamento tratamentoAtualizado = tratamentoRepository.save(tratamentoExistente);
        return new TratamentoDTOResponse(tratamentoAtualizado, medicationService::toSummary);
    }

    /**
     * Realiza a exclusão lógica de um tratamento, garantindo que ele pertença ao usuário.
     * @param tratamentoId O ID do tratamento a ser desativado.
     * @param userId O ID do usuário autenticado.
     */
    @Transactional
    public void deletarLogico(Integer tratamentoId, Integer userId) {
        Tratamento tratamento = validarTratamento(tratamentoId, userId);

        //isso aki apaga todos os agendamentos com status 'PENDENTE'que haviam
        // sido gerados para o Tratamento que está sendo apagado
        tratamento.getAgendamentos().removeIf(agendamento ->
                agendamento.getStatus() == AgendamentoStatus.PENDENTE);

        tratamento.setStatus(TratamentoStatus.CANCELADO);
        tratamentoRepository.save(tratamento);
    }

    /**
     * Valida a existência de um tratamento e sua posse pelo usuário.
     * @param tratamentoId o ID do tratamento a ser validado.
     * @param userId O ID do usuário que deve ser o proprietário.
     * @return A entidade {@link Tratamento} encontrada.
     * @throws ResourceNotFoundException se o tratamento não for encontrado ou não pertencer ao usuário.
     */
    private Tratamento validarTratamento(Integer tratamentoId, Integer userId) {
        Tratamento tratamento = tratamentoRepository.listarTratamentoPorId(tratamentoId, userId);

        if (tratamento == null) {
            throw new ResourceNotFoundException("Tratamento não encontrado.");
        }

        return tratamento;
    }

    /**
     * Verifica o status de um tratamento e o atualiza para CONCLUIDO se todos os seus
     * agendamentos já foram finalizados (não estão PENDENTES).
     * Este método deve ser chamado sempre que um agendamento for concluído.
     *
     * @param tratamentoId O ID do tratamento a ser verificado.
     */
    @Transactional
    public void verificarEConcluirTratamento(Integer tratamentoId, Integer userId) {
        Tratamento tratamento = validarTratamento(tratamentoId, userId);

        if (tratamento.getStatus() != TratamentoStatus.ATIVO) {
            return;
        }

        long agendamentosPendentes = agendamentoRepository.countByTratamentoIdAndStatus(
                tratamentoId, AgendamentoStatus.PENDENTE);

        if (agendamentosPendentes == 0) {
            tratamento.setStatus(TratamentoStatus.CONCLUIDO);
            tratamentoRepository.save(tratamento);
        }
    }

    /**
     * Encerra um tratamento manualmente, removendo agendamentos futuros
     * e marcando como CONCLUÍDO (para fins de histórico).
     */
    @Transactional
    public void encerrarTratamento(Integer tratamentoId, Integer userId) {
        Tratamento tratamento = validarTratamento(tratamentoId, userId);

        tratamento.getAgendamentos().removeIf(agendamento ->
                agendamento.getStatus() == AgendamentoStatus.PENDENTE);

        tratamento.setStatus(TratamentoStatus.CONCLUIDO);

        tratamentoRepository.save(tratamento);
    }

}
