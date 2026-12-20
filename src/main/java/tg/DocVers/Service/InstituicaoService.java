package tg.DocVers.Service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tg.DocVers.DTO.*;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.SituacaoEmpresa;
import tg.DocVers.Exception.DadosInvalidosException;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.InstituicaoRepository;

import java.util.Objects;
import java.util.Optional;

import static tg.DocVers.Security.ManagementHash.encriptarHash;
import static tg.DocVers.Security.ManagementHash.validarHash;
import static tg.DocVers.Security.TokenGenerator.gerarToken;

@Service
public class InstituicaoService {
    @Autowired
    private InstituicaoRepository instituicaoRepository;

    public InstituicaoDTO getPoloInstituicao(Long idAlvo, Long idInstituicao) {
        Optional<Instituicao> instituicaoOpcional = instituicaoRepository.findById(idAlvo);
        if (instituicaoOpcional.isEmpty()) throw new RegistroInexistenteException("Empresa não encontrada.");
        Instituicao instituicao = instituicaoOpcional.get();

        if (!instituicao.getIdMatriz().equals(idInstituicao)) throw new SolicitacaoNegadaException("Apenas a Instituição Matriz pode verificar os dados de seus Polos.");

        return new InstituicaoDTO(instituicao);
    }

    public InstituicaoDTO create(NewInstituicaoDTO newInstituicaoDTO, Long idInstituicao) {
        if (newInstituicaoDTO == null || !newInstituicaoDTO.exist()) throw new DadosInvalidosException("Insira dados devidamente.");
        if (!Objects.equals(newInstituicaoDTO.idMatriz(), idInstituicao)) throw new SolicitacaoNegadaException("Apenas pode criar polos da Instituição Matriz.");
        if (instituicaoRepository.findByCnpj(somenteDigitos(newInstituicaoDTO.cnpj())).isPresent()) throw new SolicitacaoNegadaException("Já existe uma instituição com este CNPJ.");

        Instituicao instituicao = new Instituicao(newInstituicaoDTO);
        instituicaoRepository.save(instituicao);

        return new InstituicaoDTO(instituicao);
    }

    public InstituicaoDTO createMatriz(NewInstituicaoMatrizDTO newInstituicaoMatrizDTO) {
        if (newInstituicaoMatrizDTO == null || !newInstituicaoMatrizDTO.exist()) throw new DadosInvalidosException("Insira dados devidamente.");
        if (instituicaoRepository.findByCnpj(somenteDigitos(newInstituicaoMatrizDTO.cnpj())).isPresent()) throw new SolicitacaoNegadaException("Já existe uma instituição com este CNPJ.");

        Instituicao instituicao = new Instituicao(newInstituicaoMatrizDTO);
        instituicaoRepository.save(instituicao);

        return new InstituicaoDTO(instituicao);
    }

    public InstituicaoDTO authCredencial(String clientId, String clientSecret) {
        Optional<Instituicao> optionalInstituicao = instituicaoRepository.findByClientId(clientId);
        if (optionalInstituicao.isEmpty()) throw new DadosInvalidosException("Insira um token válido.");

        Instituicao instituicao = optionalInstituicao.get();
        if (!validarHash(clientSecret, instituicao.getClientSecret())) throw new SolicitacaoNegadaException("Credenciais incorretas.");
        if (instituicao.getSituacao() != SituacaoEmpresa.ATIVA) throw new SolicitacaoNegadaException("Instituição sem acesso ativo.");

        return new InstituicaoDTO(instituicao);
    }

    public CredencialDTO resetSecret(Long idInstituicao) {
        Optional<Instituicao> instituicaoOpcional = instituicaoRepository.findById(idInstituicao);
        if (instituicaoOpcional.isEmpty()) throw new RegistroInexistenteException("Instituição não encontrada.");
        Instituicao instituicao = instituicaoOpcional.get();

        String clientId = gerarToken(15);
        String clientSecret = gerarToken(35);

        instituicao.setClientId(clientId);
        instituicao.setClientSecret(encriptarHash(clientSecret));
        instituicaoRepository.save(instituicao);

        return new CredencialDTO(clientId, clientSecret);
    }

    private String somenteDigitos(String cnpj) {
        return cnpj.replaceAll("[^0-9]", "");
    }
}