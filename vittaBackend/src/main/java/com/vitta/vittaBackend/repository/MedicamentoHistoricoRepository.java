package com.vitta.vittaBackend.repository;

import com.vitta.vittaBackend.entity.MedicamentoHistorico;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MedicamentoHistoricoRepository extends JpaRepository<MedicamentoHistorico, Integer> {

    /**
     * Retorna uma lista de todos os registros de histórico ativos de um usuário específico.
     * A consulta navega de MedicamentoHistorico -> Medicamento -> User para filtrar pelo ID do usuário.
     *
     * @param userId O ID do usuário para o qual o histórico será listado.
     * @return Uma lista de entidades {@link MedicamentoHistorico} ativas para o usuário especificado.
     */
    @Query("SELECT m FROM MedicamentoHistorico m WHERE m.user.id = :userId AND m.historicoStatus = com.vitta.vittaBackend.enums.GeneralStatus.ACTIVE")
    List<MedicamentoHistorico> listarMedicamentosHistoricos(@Param("userId") Integer userId);

    /**
     * Busca um registro de histórico específico pelo seu ID e pelo ID do usuário proprietário.
     * Garante que um usuário só possa acessar seus próprios registros de histórico.
     *
     * @param historicoId O ID do registro de histórico a ser buscado.
     * @param userId O ID do usuário que deve ser o proprietário do medicamento associado.
     */
    @Query("SELECT m FROM MedicamentoHistorico m WHERE m.id = :historicoId AND m.user.id = :userId AND m.historicoStatus = com.vitta.vittaBackend.enums.GeneralStatus.ACTIVE")
    MedicamentoHistorico listarMedicamentoHistoricoPorId(@Param("historicoId") Integer historicoId, @Param("userId") Integer userId);

    /**
     * Realiza a exclusão lógica de um registro de histórico, garantindo que ele pertença ao usuário correto.
     * Esta consulta de atualização (UPDATE) altera o status do histórico para INACTIVE.
     *
     * @param historicoId O ID do registro de histórico a ser desativado.
     * @param userId O ID do usuário proprietário do medicamento associado.
     */
    @Modifying
    @Transactional
    @Query("UPDATE MedicamentoHistorico m SET m.historicoStatus = com.vitta.vittaBackend.enums.GeneralStatus.INACTIVE WHERE m.id = :historicoId AND m.user.id = :userId")
    void apagarLogicoMedicamentoHistorico(@Param("historicoId") Integer historicoId, @Param("userId") Integer userId);

    /**
     * Recupera a lista de históricos de uso de medicamentos de um usuário dentro de um período específico.
     * <p>
     * A consulta filtra os registros pelo ID do usuário e pelo intervalo de datas fornecido (início inclusivo, término exclusivo).
     * Os resultados são ordenados de forma decrescente pela hora do uso (do mais recente para o mais antigo),
     * ideal para visualização em relatórios cronológicos.
     *
     * @param userId  O ID do usuário proprietário dos históricos.
     * @param dataInicio A data e hora de início do período de busca.
     * @param dataFim    A data e hora de término do período de busca (exclusiva).
     * @return Uma lista de entidades {@link MedicamentoHistorico} encontradas no intervalo especificado.
     */
    @Query("SELECT mh FROM MedicamentoHistorico mh " +
            "WHERE mh.user.id = :userId " +
            "AND mh.horaDoUso >= :dataInicio AND mh.horaDoUso < :dataFim " +
            "ORDER BY mh.horaDoUso DESC")
    List<MedicamentoHistorico> listarHistoricoPorPeriodo(Integer userId, LocalDateTime dataInicio, LocalDateTime dataFim);
}
