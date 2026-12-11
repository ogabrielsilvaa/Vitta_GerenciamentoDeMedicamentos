package com.vitta.vittaBackend.repository;

import com.vitta.vittaBackend.entity.Agendamento;
import com.vitta.vittaBackend.enums.AlertType;
import com.vitta.vittaBackend.enums.agendamento.AgendamentoStatus;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;


@Repository
public interface AgendamentoRepository extends JpaRepository<Agendamento, Integer> {

    /**
     * Retorna uma lista de agendamentos ativos de um usuário, opcionalmente filtrada por data.
     * A consulta busca por agendamentos, tratamento e medicamento correspondentes,
     * que pertencem ao usuário logado e o status é maior que 0.
     *
     * @param userId O ID do usuário dono dos agendamentos.
     * @param dataInicio A data/hora inicial do filtro (se nulo, não filtra por início).
     * @param dataFim A data/hora final do filtro, exclusiva (se nulo, não filtra por fim).
     * @return Uma lista de entidades {@link Agendamento} ativas para o usuário especificado.
     */
    @Query(
            "SELECT a FROM Agendamento a " +
                    "JOIN FETCH a.treatment t " +
                    "WHERE a.user.id = :userId AND a.status > 0 " +
                    "AND (cast(:dataInicio as LocalDateTime) IS NULL OR a.horarioDoAgendamento >= :dataInicio) " +
                    "AND (cast(:dataFim as LocalDateTime) IS NULL OR a.horarioDoAgendamento < :dataFim) " +
                    "ORDER BY a.horarioDoAgendamento ASC"
    )
    List<Agendamento> listarAgendamentosAtivos(
            @Param("userId") Integer userId,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );

    /**
     * Busca um agendamento específico pelo seu ID e pelo ID do usuário proprietário.
     * Garante que um usuário só possa acessar seus próprios agendamentos.
     *
     * @param agendamentoId O ID do agendamento a ser buscado.
     * @param userId O ID do usuário que deve ser o proprietário do agendamento.
     */
    @Query("SELECT a FROM Agendamento a WHERE a.id = :agendamentoId AND a.user.id = :userId AND a.status >= 0")
    Agendamento listarAgendamentoPorId(@Param("agendamentoId") Integer agendamentoId, @Param("userId") Integer userId);

    /**
     * Realiza a exclusão lógica de um agendamento, garantindo que pertença ao usuário correto.
     * Esta consulta de atualização (UPDATE) altera o status do agendamento para 0 (inativo).
     *
     * @param agendamentoId O ID do agendamento a ser desativado.
     * @param userId O ID do usuário proprietário do agendamento.
     */
    @Modifying
    @Transactional
    @Query("UPDATE Agendamento a SET a.status = 0 WHERE a.id = :agendamentoId AND a.user.id = :userId")
    void apagarLogicoAgendamento(@Param("agendamentoId") Integer agendamentoId, @Param("userId") Integer userId);

    /**
     * Encontra todos os agendamentos de um usuário específico que ocorrem dentro de um intervalo de tempo.
     *
     * @param userId O ID do usuário para o qual os agendamentos serão buscados.
     * @param inicioDoDia O timestamp inicial do período de busca.
     * @param fimDoDia O timestamp final do período de busca.
     * @return Uma lista de {@link Agendamento} que correspondem aos critérios.
     */
    @Query("SELECT a FROM Agendamento a WHERE a.user.id = :userId AND a.horarioDoAgendamento BETWEEN :inicioDoDia AND :fimDoDia")
    List<Agendamento> findAllByUserAndPeriodo(
            @Param("userId") Integer userId,
            @Param("inicioDoDia") LocalDateTime inicioDoDia,
            @Param("fimDoDia") LocalDateTime fimDoDia
    );

    @Query("SELECT a FROM Agendamento a WHERE a.treatment.id = :treatmentId AND a.user.id = :userId")
    List<Agendamento> findAllByTreatmentIdAndUserId(
            @Param("treatmentId") Integer treatmentId,
            @Param("userId") Integer userId);

    /** Pendentes depois de {@code after}; as que já têm histórico ligado ficam. */
    @Modifying
    @Query("DELETE FROM Agendamento a WHERE a.treatment.id = :treatmentId AND a.status = :status " +
            "AND a.horarioDoAgendamento > :after " +
            "AND NOT EXISTS (SELECT h FROM MedicamentoHistorico h WHERE h.agendamento = a)")
    int deleteByTreatmentIdAndStatusAfter(
            @Param("treatmentId") Integer treatmentId,
            @Param("status") AgendamentoStatus status,
            @Param("after") LocalDateTime after);

    @Modifying
    @Query("UPDATE Agendamento a SET a.tipoDeAlerta = :alertType WHERE a.treatment.id = :treatmentId " +
            "AND a.status = :status AND a.horarioDoAgendamento > :after")
    int updateAlertTypeByTreatmentIdAndStatusAfter(
            @Param("treatmentId") Integer treatmentId,
            @Param("alertType") AlertType alertType,
            @Param("status") AgendamentoStatus status,
            @Param("after") LocalDateTime after);

    @Query("SELECT COUNT(a) FROM Agendamento a WHERE a.treatment.id = :treatmentId AND a.status = :status " +
            "AND a.horarioDoAgendamento >= :from")
    long countByTreatmentIdAndStatusFrom(
            @Param("treatmentId") Integer treatmentId,
            @Param("status") AgendamentoStatus status,
            @Param("from") LocalDateTime from);

    @Query("SELECT a.horarioDoAgendamento FROM Agendamento a WHERE a.treatment.id = :treatmentId AND a.horarioDoAgendamento > :after")
    List<LocalDateTime> findTimesByTreatmentIdAfter(
            @Param("treatmentId") Integer treatmentId,
            @Param("after") LocalDateTime after);
}
