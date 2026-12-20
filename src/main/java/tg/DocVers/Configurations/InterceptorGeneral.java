package tg.DocVers.Configurations;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import tg.DocVers.DTO.InstituicaoDTO;
import tg.DocVers.Entity.Contrato;
import tg.DocVers.Entity.StatusContrato;
import tg.DocVers.Exception.DadosInvalidosException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.ContratoRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Service.InstituicaoService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

@Component
public class InterceptorGeneral implements HandlerInterceptor {
    @Value("${internal.id}")
    private String internalId;
    @Value("${internal.secret}")
    private String internalSecret;
    @Autowired
    private InstituicaoService instituicaoService;
    @Autowired
    private InstituicaoRepository instituicaoRepository;
    @Autowired
    private ContratoRepository contratoRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String clientId = request.getHeader("client_id");
        String clientSecret = request.getHeader("client_secret");

        if (clientId == null || clientSecret == null) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return false;
        }

        // Uso interno
        if (MessageDigest.isEqual(internalId.getBytes(StandardCharsets.UTF_8), clientId.getBytes(StandardCharsets.UTF_8))
                && MessageDigest.isEqual(internalSecret.getBytes(StandardCharsets.UTF_8), clientSecret.getBytes(StandardCharsets.UTF_8))) {
            request.setAttribute("idInstituicao", 0L);
            return true;
        }

        try {
            InstituicaoDTO instituicaoDTO = instituicaoService.authCredencial(clientId, clientSecret);

            instituicaoDTO = (!Objects.equals(instituicaoDTO.idMatriz(), instituicaoDTO.id()) && instituicaoDTO.idMatriz() != 0L) ? new InstituicaoDTO(instituicaoRepository.getReferenceById(instituicaoDTO.idMatriz())) : instituicaoDTO;

            Contrato contrato = contratoRepository.findByIdInstituicao(instituicaoDTO.idMatriz()).orElseThrow(() -> new SolicitacaoNegadaException("Contrato não encontrado."));
            if (!contrato.getStatus().equals(StatusContrato.ATIVO)) throw new SolicitacaoNegadaException("Contrato não ativo.");

            request.setAttribute("idInstituicao", instituicaoDTO.id());
            return true;
        } catch (DadosInvalidosException | SolicitacaoNegadaException e) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return false;
        }
    }
}
