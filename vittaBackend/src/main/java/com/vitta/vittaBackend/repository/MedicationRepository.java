package com.vitta.vittaBackend.repository;

import com.vitta.vittaBackend.entity.Medication;
import com.vitta.vittaBackend.enums.GeneralStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicationRepository extends JpaRepository<Medication, Integer> {

    /** Ordenada pelo nome sem diferenciar maiúsculas. */
    @Query("SELECT m FROM Medication m WHERE m.user.id = :userId AND m.status = :status ORDER BY lower(m.name), m.id")
    List<Medication> findAllByUserIdAndStatusOrderByName(@Param("userId") Integer userId, @Param("status") GeneralStatus status);

    Optional<Medication> findByIdAndUserIdAndStatus(Integer id, Integer userId, GeneralStatus status);

    boolean existsByUserIdAndStatusAndNameIgnoreCase(Integer userId, GeneralStatus status, String name);

    boolean existsByUserIdAndStatusAndNameIgnoreCaseAndIdNot(Integer userId, GeneralStatus status, String name, Integer id);
}
