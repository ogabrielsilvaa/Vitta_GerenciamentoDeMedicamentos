package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.agendamento.AgendamentoAtualizarDTORequest;
import com.vitta.vittaBackend.dto.request.agendamento.AgendamentoDTORequest;
import com.vitta.vittaBackend.dto.request.medicamentoHistorico.RegistrarUsoDTORequest;
import com.vitta.vittaBackend.dto.response.agendamento.AgendamentoDTOResponse;
import com.vitta.vittaBackend.dto.response.medicamentoHistorico.MedicamentoHistoricoDTOResponse;
import com.vitta.vittaBackend.entity.*;
import com.vitta.vittaBackend.enums.agendamento.AgendamentoStatus;
import com.vitta.vittaBackend.enums.AlertType;
import com.vitta.vittaBackend.enums.treatment.TreatmentStatus;
import com.vitta.vittaBackend.repository.AgendamentoRepository;
import com.vitta.vittaBackend.repository.TreatmentRepository;
import com.vitta.vittaBackend.repository.UserRepository;
import com.vitta.vittaBackend.exception.BusinessRuleException;
import com.vitta.vittaBackend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Classe de testes unitários para o serviço {@link com.vitta.vittaBackend.service.AgendamentoService}.
 * <p>
 * Testa as operações de CRUD, a lógica de conclusão de agendamentos e a
 * geração automática de horários baseada nas regras do tratamento.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    @Mock
    private AgendamentoRepository agendamentoRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TreatmentRepository treatmentRepository;

    @Mock
    private TreatmentService treatmentService;

    @Mock
    private MedicationService medicationService;

    @InjectMocks
    private AgendamentoService agendamentoService;

    private User userMock;
    private Treatment treatmentMock;
    private Agendamento agendamentoMock;
    private Medication medicationMock;

    /**
     * Configuração inicial dos cenários de teste.
     * Cria instâncias válidas de User, Medication, Tratamento e Agendamento.
     */
    @BeforeEach
    void setUp() {
        userMock = new User();
        userMock.setId(1);
        userMock.setName("User Teste");

        medicationMock = new Medication();
        medicationMock.setId(10);
        medicationMock.setName("Dipirona");

        treatmentMock = new Treatment();
        treatmentMock.setId(100);
        treatmentMock.setUser(userMock);
        treatmentMock.setMedication(medicationMock);
        treatmentMock.setStatus(TreatmentStatus.ACTIVE);
        treatmentMock.setStartDate(LocalDate.now());
        treatmentMock.setEndDate(LocalDate.now().plusDays(5));

        agendamentoMock = new Agendamento();
        agendamentoMock.setId(500);
        agendamentoMock.setHorarioDoAgendamento(LocalDateTime.now().plusHours(2));
        agendamentoMock.setStatus(AgendamentoStatus.PENDENTE);
        agendamentoMock.setTipoDeAlerta(AlertType.PUSH_NOTIFICATION);
        agendamentoMock.setUser(userMock);
        agendamentoMock.setTreatment(treatmentMock);
    }

    /**
     * Testa a criação de um agendamento individual com sucesso.
     * Verifica se as validações de data do tratamento são respeitadas.
     */
    @Test
    @DisplayName("Deve criar agendamento com sucesso dentro do prazo do tratamento")
    void deveCriarAgendamento() {
        AgendamentoDTORequest request = new AgendamentoDTORequest();
        request.setTreatmentId(100);
        request.setHorarioDoAgendamento(LocalDateTime.now().plusDays(1).withHour(10));
        request.setTipoDeAlerta(AlertType.ALARM);

        when(userRepository.getReferenceById(1)).thenReturn(userMock);
        when(treatmentRepository.findByIdAndUserIdAndStatusIn(eq(100), eq(1), any())).thenReturn(Optional.of(treatmentMock));
        when(agendamentoRepository.save(any(Agendamento.class))).thenReturn(agendamentoMock);

        AgendamentoDTOResponse response = agendamentoService.criarAgendamento(request, 1);

        assertNotNull(response);
        verify(agendamentoRepository, times(1)).save(any(Agendamento.class));
    }

    /**
     * Testa a falha ao tentar criar agendamento fora da data de validade do tratamento.
     */
    @Test
    @DisplayName("Deve lançar erro ao criar agendamento após o término do tratamento")
    void deveFalharAgendamentoForaDaData() {
        AgendamentoDTORequest request = new AgendamentoDTORequest();
        request.setTreatmentId(100);
        request.setHorarioDoAgendamento(LocalDateTime.now().plusDays(20));

        when(userRepository.getReferenceById(1)).thenReturn(userMock);
        when(treatmentRepository.findByIdAndUserIdAndStatusIn(eq(100), eq(1), any())).thenReturn(Optional.of(treatmentMock));

        assertThrows(BusinessRuleException.class, () -> {
            agendamentoService.criarAgendamento(request, 1);
        });
    }

    /**
     * Testa que não é possível criar agendamento em um tratamento de outro usuário (ou inexistente).
     */
    @Test
    @DisplayName("Deve falhar ao criar agendamento em tratamento de outro usuário")
    void deveFalharAgendamentoEmTratamentoDeOutroUser() {
        AgendamentoDTORequest request = new AgendamentoDTORequest();
        request.setTreatmentId(200);
        request.setHorarioDoAgendamento(LocalDateTime.now().plusDays(1));

        when(userRepository.getReferenceById(1)).thenReturn(userMock);
        when(treatmentRepository.findByIdAndUserIdAndStatusIn(eq(200), eq(1), any())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            agendamentoService.criarAgendamento(request, 1);
        });

        verify(agendamentoRepository, never()).save(any(Agendamento.class));
    }

    /**
     * Testa a listagem de agendamentos de um usuário.
     */
    @Test
    @DisplayName("Deve listar agendamentos do usuário")
    void deveListarAgendamentosDoUser() {
        when(agendamentoRepository.listarAgendamentosAtivos(eq(1), any(), any()))
                .thenReturn(List.of(agendamentoMock));

        List<AgendamentoDTOResponse> lista = agendamentoService.listarAgendamentosDoUser(1, null, null);

        assertFalse(lista.isEmpty());
        assertEquals(1, lista.size());
    }

    /**
     * Testa a conclusão bem-sucedida de um agendamento (Status PENDENTE -> TOMADO).
     * Verifica se o histórico é criado e se o serviço de tratamento é notificado.
     */
    @Test
    @DisplayName("Deve concluir agendamento (tomar medicamento)")
    void deveConcluirAgendamento() {
        RegistrarUsoDTORequest registro = new RegistrarUsoDTORequest();

        registro.setDoseTomada(BigDecimal.valueOf(1.0));

        registro.setHoraDoUso(LocalDateTime.now());
        registro.setObservacao("OK");

        when(userRepository.getReferenceById(1)).thenReturn(userMock);
        when(agendamentoRepository.findById(500)).thenReturn(Optional.of(agendamentoMock));
        when(agendamentoRepository.save(any(Agendamento.class))).thenReturn(agendamentoMock);

        MedicamentoHistoricoDTOResponse response = agendamentoService.concluirAgendamento(500, registro, 1);

        assertNotNull(response);
        assertEquals(AgendamentoStatus.TOMADO, agendamentoMock.getStatus());
        assertNotNull(agendamentoMock.getMedicamentoHistorico());

        verify(treatmentService, times(1)).completeIfNoUpcomingDoses(treatmentMock);
    }

    /**
     * Testa erro ao tentar concluir um agendamento que já foi tomado.
     */
    @Test
    @DisplayName("Deve falhar ao concluir agendamento que não está pendente")
    void deveFalharAoConcluirAgendamentoJaTomado() {
        agendamentoMock.setStatus(AgendamentoStatus.TOMADO);
        RegistrarUsoDTORequest registro = new RegistrarUsoDTORequest();

        when(userRepository.getReferenceById(1)).thenReturn(userMock);
        when(agendamentoRepository.findById(500)).thenReturn(Optional.of(agendamentoMock));

        assertThrows(BusinessRuleException.class, () -> {
            agendamentoService.concluirAgendamento(500, registro, 1);
        });
    }

    /**
     * Testa a exclusão lógica de um agendamento.
     */
    @Test
    @DisplayName("Deve deletar logicamente um agendamento")
    void deveDeletarAgendamento() {
        doNothing().when(agendamentoRepository).apagarLogicoAgendamento(500, 1);

        agendamentoService.deletarAgendamento(500, 1);

        verify(agendamentoRepository, times(1)).apagarLogicoAgendamento(500, 1);
    }

    /**
     * Testa a atualização de horário de um agendamento.
     */
    @Test
    @DisplayName("Deve atualizar horário do agendamento")
    void deveAtualizarAgendamento() {
        AgendamentoAtualizarDTORequest req = new AgendamentoAtualizarDTORequest();
        LocalDateTime novoHorario = LocalDateTime.now().plusHours(5);
        req.setHorarioDoAgendamento(novoHorario);

        when(agendamentoRepository.listarAgendamentoPorId(500, 1)).thenReturn(agendamentoMock);
        when(agendamentoRepository.save(any(Agendamento.class))).thenAnswer(i -> i.getArgument(0));

        AgendamentoDTOResponse resp = agendamentoService.atualizarAgendamento(500, 1, req);

        assertEquals(novoHorario, agendamentoMock.getHorarioDoAgendamento());
        verify(agendamentoRepository, times(1)).save(agendamentoMock);
    }
}