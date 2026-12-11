package com.vitta.vittaBackend.repository;

import com.vitta.vittaBackend.entity.Treatment;
import com.vitta.vittaBackend.enums.treatment.TreatmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TreatmentRepository extends JpaRepository<Treatment, Integer> {

    List<Treatment> findAllByUserIdAndStatusInOrderByStartDateAscIdAsc(Integer userId, Collection<TreatmentStatus> statuses);

    Optional<Treatment> findByIdAndUserIdAndStatusIn(Integer id, Integer userId, Collection<TreatmentStatus> statuses);

    boolean existsByIdAndUserId(Integer id, Integer userId);

    boolean existsByMedicationIdAndStatus(Integer medicationId, TreatmentStatus status);
}
