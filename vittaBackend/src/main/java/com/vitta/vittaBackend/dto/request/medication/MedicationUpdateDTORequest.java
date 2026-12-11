package com.vitta.vittaBackend.dto.request.medication;

import com.vitta.vittaBackend.enums.medication.UnitOfMeasure;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Atualização parcial: campo {@code null} mantém o valor atual. O nome não pode ficar em branco;
 * princípio ativo e laboratório enviados em branco são apagados.
 */
public record MedicationUpdateDTORequest(
        @Schema(example = "Losartana")
        @Pattern(regexp = MedicationValidation.NOT_BLANK_PATTERN, message = MedicationValidation.NAME_BLANK)
        @Size(max = MedicationValidation.TEXT_MAX, message = MedicationValidation.NAME_SIZE)
        String name,

        @Schema(example = "Losartana potássica", description = "Em branco apaga o valor.")
        @Size(max = MedicationValidation.TEXT_MAX, message = MedicationValidation.ACTIVE_INGREDIENT_SIZE)
        String activeIngredient,

        @Schema(example = "EMS", description = "Em branco apaga o valor.")
        @Size(max = MedicationValidation.TEXT_MAX, message = MedicationValidation.MANUFACTURER_SIZE)
        String manufacturer,

        @Schema(example = "TABLETS")
        UnitOfMeasure unitOfMeasure
) {
}
