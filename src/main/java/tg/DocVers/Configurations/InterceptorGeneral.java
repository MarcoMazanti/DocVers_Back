package tg.DocVers.Configurations;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import tg.DocVers.DTO.InstituicaoDTO;
import tg.DocVers.Exception.DadosInvalidosException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Service.ContratoService;
import tg.DocVers.Service.InstituicaoService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InterceptorGeneral implements HandlerInterceptor {
    @Value("${internal.id}")
    private String internalId;
    @Value("${internal.secret}")
    private String internalSecret;
    private final InstituicaoService instituicaoService;
    private final InstituicaoRepository instituicaoRepository;
    private final ContratoService contratoService;

    public InterceptorGeneral(InstituicaoService instituicaoService, InstituicaoRepository instituicaoRepository,
                              ContratoService contratoService) {
        this.instituicaoService = instituicaoService;
        this.instituicaoRepository = instituicaoRepository;
        this.contratoService = contratoService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String clientId = request.getHeader("client_id");
        String clientSecret = request.getHeader("client_secret");
        if (clientId == null || clientSecret == null) return negar(response, HttpStatus.UNAUTHORIZED, "CREDENCIAL_INVALIDA", "Credenciais ausentes ou inválidas.");

        boolean internas = MessageDigest.isEqual(internalId.getBytes(StandardCharsets.UTF_8), clientId.getBytes(StandardCharsets.UTF_8))
                && MessageDigest.isEqual(internalSecret.getBytes(StandardCharsets.UTF_8), clientSecret.getBytes(StandardCharsets.UTF_8));
        if (internas) {
            try {
                String headerInstituicao = request.getHeader("id_instituicao");
                if (headerInstituicao == null) {
                    request.setAttribute("idInstituicao", 0L);
                    return true;
                }
                Long idInstituicao = Long.valueOf(headerInstituicao);
                var instituicao = instituicaoRepository.findById(idInstituicao)
                        .orElseThrow(() -> new DadosInvalidosException("Instituição não encontrada."));
                Long idMatriz = instituicao.getIdMatriz() == 0L ? instituicao.getId() : instituicao.getIdMatriz();
                contratoService.validarContratoAtivo(idMatriz);
                request.setAttribute("idInstituicao", instituicao.getId());
                return true;
            } catch (SolicitacaoNegadaException e) {
                return negar(response, HttpStatus.FORBIDDEN, "CONTRATO_INATIVO", "Contrato inativo ou vencido.");
            } catch (DadosInvalidosException | IllegalArgumentException e) {
                return negar(response, HttpStatus.UNAUTHORIZED, "CREDENCIAL_INVALIDA", "Instituição inválida.");
            }
        }

        InstituicaoDTO instituicao;
        try {
            instituicao = instituicaoService.authCredencial(clientId, clientSecret);
        } catch (DadosInvalidosException | SolicitacaoNegadaException e) {
            return negar(response, HttpStatus.UNAUTHORIZED, "CREDENCIAL_INVALIDA", "Credenciais inválidas.");
        }
        try {
            Long idMatriz = instituicao.idMatriz() == 0L ? instituicao.id() : instituicao.idMatriz();
            contratoService.validarContratoAtivo(idMatriz);
            request.setAttribute("idInstituicao", instituicao.id());
            return true;
        } catch (SolicitacaoNegadaException e) {
            return negar(response, HttpStatus.FORBIDDEN, "CONTRATO_INATIVO", "Contrato inativo ou vencido.");
        }
    }

    private boolean negar(HttpServletResponse response, HttpStatus status, String codigo, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":\"" + codigo + "\",\"message\":\"" + mensagem + "\"}");
        return false;
    }
}
