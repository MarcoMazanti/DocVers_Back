package tg.DocVers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.Entity.Contrato;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.SituacaoEmpresa;
import tg.DocVers.Entity.StatusContrato;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.ContratoRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Service.ContratoService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContratoServiceTest {
    @Mock
    ContratoRepository contratoRepository;
    @Mock
    InstituicaoRepository instituicaoRepository;
    @InjectMocks
    ContratoService contratoService;

    @Test
    void aceitaContratoAtivoDentroDaVigencia() {
        Instituicao matriz = new Instituicao();
        matriz.setSituacao(SituacaoEmpresa.ATIVA);
        Contrato contrato = new Contrato();
        contrato.setDataFim(LocalDate.now());
        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(matriz));
        when(contratoRepository.findByIdInstituicaoAndStatusIn(eq(1L), any())).thenReturn(List.of(contrato));

        assertDoesNotThrow(() -> contratoService.validarContratoAtivo(1L));
    }

    @Test
    void rejeitaContratoVencido() {
        Instituicao matriz = new Instituicao();
        matriz.setSituacao(SituacaoEmpresa.ATIVA);
        Contrato contrato = new Contrato();
        contrato.setDataFim(LocalDate.now().minusDays(1));
        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(matriz));
        when(contratoRepository.findByIdInstituicaoAndStatusIn(eq(1L), any())).thenReturn(List.of(contrato));

        assertThrows(SolicitacaoNegadaException.class, () -> contratoService.validarContratoAtivo(1L));
    }
}
