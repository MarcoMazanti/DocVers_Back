package tg.DocVers.Service;

import org.springframework.stereotype.Service;
import tg.DocVers.Entity.Contrato;
import tg.DocVers.Entity.SituacaoEmpresa;
import tg.DocVers.Entity.StatusContrato;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.ContratoRepository;
import tg.DocVers.Repository.InstituicaoRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class ContratoService {
    private final ContratoRepository contratoRepository;
    private final InstituicaoRepository instituicaoRepository;

    public ContratoService(ContratoRepository contratoRepository, InstituicaoRepository instituicaoRepository) {
        this.contratoRepository = contratoRepository;
        this.instituicaoRepository = instituicaoRepository;
    }

    // Verifica o contrato vigente da matriz, inclusive para chamadas feitas por polos.
    public void validarContratoAtivo(Long idMatriz) {
        boolean matrizAtiva = instituicaoRepository.findById(idMatriz)
                .map(instituicao -> instituicao.getSituacao() == SituacaoEmpresa.ATIVA)
                .orElse(false);
        if (!matrizAtiva) throw new SolicitacaoNegadaException("Contrato inativo ou vencido.");

        List<Contrato> contratos = contratoRepository.findByIdInstituicaoAndStatusIn(
                idMatriz, List.of(StatusContrato.ATIVO, StatusContrato.CANCELADO));
        LocalDate hoje = LocalDate.now();
        boolean vigente = contratos.stream().anyMatch(contrato ->
                contrato.getDataFim() != null && !contrato.getDataFim().isBefore(hoje));
        if (!vigente) throw new SolicitacaoNegadaException("Contrato inativo ou vencido.");
    }
}
