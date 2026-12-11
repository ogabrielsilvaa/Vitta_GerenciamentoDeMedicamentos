package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.medication.MedicationDTORequest;
import com.vitta.vittaBackend.dto.request.medication.MedicationUpdateDTORequest;
import com.vitta.vittaBackend.dto.response.medication.MedicationDTOResponse;
import com.vitta.vittaBackend.dto.response.medication.MedicationSummaryDTOResponse;
import com.vitta.vittaBackend.entity.Medication;
import com.vitta.vittaBackend.enums.GeneralStatus;
import com.vitta.vittaBackend.enums.tratamento.TratamentoStatus;
import com.vitta.vittaBackend.exception.ConflictException;
import com.vitta.vittaBackend.exception.ResourceNotFoundException;
import com.vitta.vittaBackend.repository.MedicationRepository;
import com.vitta.vittaBackend.repository.TratamentoRepository;
import com.vitta.vittaBackend.repository.UserRepository;
import com.vitta.vittaBackend.service.storage.PastaImagem;
import com.vitta.vittaBackend.service.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Regras da biblioteca de medicamentos do usuário: cadastro, edição, exclusão lógica e foto.
 * Todas as operações por id atuam só sobre medicamento {@code ACTIVE} do próprio usuário.
 */
@Service
public class MedicationService {

    private static final Logger log = LoggerFactory.getLogger(MedicationService.class);

    private final MedicationRepository medicationRepository;
    private final TratamentoRepository tratamentoRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;

    public MedicationService(
            MedicationRepository medicationRepository,
            TratamentoRepository tratamentoRepository,
            UserRepository userRepository,
            StorageService storageService) {
        this.medicationRepository = medicationRepository;
        this.tratamentoRepository = tratamentoRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
    }

    public List<MedicationDTOResponse> list(Integer userId) {
        return medicationRepository.findAllByUserIdAndStatusOrderByName(userId, GeneralStatus.ACTIVE)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public MedicationDTOResponse get(Integer medicationId, Integer userId) {
        return toResponse(findActive(medicationId, userId));
    }

    /** @throws ConflictException se o usuário já tiver um medicamento ativo com o mesmo nome */
    public MedicationDTOResponse create(Integer userId, MedicationDTORequest request) {
        String name = request.name().trim();
        if (medicationRepository.existsByUserIdAndStatusAndNameIgnoreCase(userId, GeneralStatus.ACTIVE, name)) {
            throw nameInUse();
        }

        Medication medication = new Medication();
        medication.setName(name);
        medication.setActiveIngredient(trimToNull(request.activeIngredient()));
        medication.setManufacturer(trimToNull(request.manufacturer()));
        medication.setUnitOfMeasure(request.unitOfMeasure());
        medication.setUser(userRepository.getReferenceById(userId));

        return toResponse(medicationRepository.save(medication));
    }

    /**
     * Atualização parcial: só altera os campos enviados (não nulos).
     *
     * @throws ConflictException se o novo nome já for de outro medicamento ativo do usuário
     */
    public MedicationDTOResponse update(Integer medicationId, Integer userId, MedicationUpdateDTORequest request) {
        Medication medication = findActive(medicationId, userId);

        if (request.name() != null) {
            String name = request.name().trim();
            if (medicationRepository.existsByUserIdAndStatusAndNameIgnoreCaseAndIdNot(
                    userId, GeneralStatus.ACTIVE, name, medicationId)) {
                throw nameInUse();
            }
            medication.setName(name);
        }
        if (request.activeIngredient() != null) {
            medication.setActiveIngredient(trimToNull(request.activeIngredient()));
        }
        if (request.manufacturer() != null) {
            medication.setManufacturer(trimToNull(request.manufacturer()));
        }
        if (request.unitOfMeasure() != null) {
            medication.setUnitOfMeasure(request.unitOfMeasure());
        }

        return toResponse(medicationRepository.save(medication));
    }

    /**
     * Exclusão lógica: o medicamento fica {@code INACTIVE} e mantém a foto.
     *
     * @throws ConflictException se o medicamento estiver num tratamento ativo
     */
    public void delete(Integer medicationId, Integer userId) {
        Medication medication = findActive(medicationId, userId);

        if (tratamentoRepository.existsByMedicationIdAndStatus(medicationId, TratamentoStatus.ATIVO)) {
            throw new ConflictException("Este medicamento está em um tratamento ativo. Encerre ou exclua o tratamento antes de excluir o medicamento.");
        }

        medication.setStatus(GeneralStatus.INACTIVE);
        medicationRepository.save(medication);
    }

    /**
     * Envia a nova foto, salva o novo {@code public_id} e só então apaga a antiga do Cloudinary.
     * Se salvar falhar, a foto recém-enviada é apagada; falha ao apagar a antiga só gera log.
     */
    public MedicationDTOResponse updatePhoto(Integer medicationId, Integer userId, MultipartFile photo) {
        Medication medication = findActive(medicationId, userId);
        String oldPublicId = medication.getPhotoPublicId();

        String newPublicId = storageService.enviarImagem(photo, PastaImagem.MEDICATIONS);
        medication.setPhotoPublicId(newPublicId);
        try {
            medicationRepository.save(medication);
        } catch (RuntimeException e) {
            deleteImageQuietly(newPublicId);
            throw e;
        }

        if (oldPublicId != null) {
            deleteImageQuietly(oldPublicId);
        }
        return toResponse(medication);
    }

    /** Remove a foto e a apaga do Cloudinary. Sem foto, não faz nada. */
    public void removePhoto(Integer medicationId, Integer userId) {
        Medication medication = findActive(medicationId, userId);
        String publicId = medication.getPhotoPublicId();
        if (publicId == null) {
            return;
        }

        medication.setPhotoPublicId(null);
        medicationRepository.save(medication);
        deleteImageQuietly(publicId);
    }

    /** Resumo para as respostas de outras entidades; {@code null} se não houver medicamento. */
    public MedicationSummaryDTOResponse toSummary(Medication medication) {
        if (medication == null) {
            return null;
        }
        return MedicationSummaryDTOResponse.of(medication, photoUrl(medication));
    }

    private MedicationDTOResponse toResponse(Medication medication) {
        return MedicationDTOResponse.of(medication, photoUrl(medication));
    }

    /** URL assinada gerada a cada resposta (nunca guardada). */
    private String photoUrl(Medication medication) {
        return medication.getPhotoPublicId() != null
                ? storageService.gerarUrlExibicao(medication.getPhotoPublicId())
                : null;
    }

    private Medication findActive(Integer medicationId, Integer userId) {
        return medicationRepository.findByIdAndUserIdAndStatus(medicationId, userId, GeneralStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Medicamento não encontrado."));
    }

    private static ConflictException nameInUse() {
        return new ConflictException("Você já tem um medicamento com este nome.");
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void deleteImageQuietly(String publicId) {
        try {
            storageService.excluirImagem(publicId);
        } catch (RuntimeException e) {
            log.warn("Não foi possível excluir a imagem {} do Cloudinary", publicId, e);
        }
    }
}
