package tg.DocVers.Service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tg.DocVers.DTO.*;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Exception.DadosInvalidosException;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.InstituicaoRepository;

import java.security.SecureRandom;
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

        return new InstituicaoDTO(instituicaoOpcional.get());
    }

    public InstituicaoDTO create(NewInstituicaoDTO newInstituicaoDTO, Long idInstituicao) {
        if (newInstituicaoDTO == null || !newInstituicaoDTO.exist()) throw new DadosInvalidosException("Insira dados devidamente.");
        if (instituicaoRepository.findByCnpj(newInstituicaoDTO.cnpj()).isPresent()) throw new SolicitacaoNegadaException("Já existe uma instituição com este CNPJ.");
        if (!Objects.equals(newInstituicaoDTO.idMatriz(), idInstituicao)) throw new SolicitacaoNegadaException("Apenas pode criar polos da Instituição Matriz.");

        Instituicao instituicao = new Instituicao(newInstituicaoDTO, true);
        instituicaoRepository.save(instituicao);

        return new InstituicaoDTO(instituicao);
    }

    public InstituicaoDTO createMatriz(NewInstituicaoMatrizDTO newInstituicaoMatrizDTO) {
        if (newInstituicaoMatrizDTO == null || !newInstituicaoMatrizDTO.exist()) throw new DadosInvalidosException("Insira dados devidamente.");
        if (instituicaoRepository.findByCnpj(newInstituicaoMatrizDTO.cnpj()).isPresent()) throw new SolicitacaoNegadaException("Já existe uma instituição com este CNPJ.");

        Instituicao instituicao = new Instituicao(newInstituicaoMatrizDTO, true);
        instituicaoRepository.save(instituicao);

        return new InstituicaoDTO(instituicao);
    }

    public InstituicaoDTO login(LoginDTO loginDTO) {
        if (loginDTO == null || !loginDTO.exist()) throw new DadosInvalidosException("Insira cnpj e senha devidamente.");

        Optional<Instituicao> instituicaoOpcional = instituicaoRepository.findByCnpj(loginDTO.cnpj());
        if (instituicaoOpcional.isEmpty()) throw new RegistroInexistenteException("Instituição não encontrada.");

        if (!validarHash(loginDTO.senha(), instituicaoOpcional.get().getSenha())) throw new DadosInvalidosException("Senha incorreta.");

        return new InstituicaoDTO(instituicaoOpcional.get());
    }

    public InstituicaoDTO resetSenha(Long idInstituicao, ResetSenhaDTO resetSenhaDTO) {
        Optional<Instituicao> instituicaoOpcional = instituicaoRepository.findById(idInstituicao);
        if (instituicaoOpcional.isEmpty()) throw new RegistroInexistenteException("Instituição não encontrada.");
        Instituicao instituicao = instituicaoOpcional.get();

        if (!instituicao.getCnpj().equals(resetSenhaDTO.cnpj())) throw new DadosInvalidosException("CNPJ inválido.");

        instituicao.setSenha(encriptarHash(resetSenhaDTO.senha()));
        instituicaoRepository.save(instituicao);

        return new InstituicaoDTO(instituicao);
    }

    public InstituicaoDTO authCredencial(String clientId, String clientSecret) {
        Optional<Instituicao> optionalInstituicao = instituicaoRepository.findByClientId(clientId);
        if (optionalInstituicao.isEmpty()) throw new DadosInvalidosException("Insira um token válido.");

        Instituicao instituicao = optionalInstituicao.get();
        if (!validarHash(clientSecret, instituicao.getClientSecret())) throw new SolicitacaoNegadaException("Credenciais incorretas.");

        return new InstituicaoDTO(instituicao);
    }

    public CredencialDTO resetSecret(Long idInstituicao) {
        Optional<Instituicao> instituicaoOpcional = instituicaoRepository.findById(idInstituicao);
        if (instituicaoOpcional.isEmpty()) throw new RegistroInexistenteException("Instituição não encontrada.");
        Instituicao instituicao = instituicaoOpcional.get();

        SecureRandom secureRandom = new SecureRandom();

        String clientId = gerarToken(secureRandom.nextInt(15));
        String clientSecret = gerarToken(secureRandom.nextInt(35));

        instituicao.setClientId(clientId);
        instituicao.setClientSecret(encriptarHash(clientSecret));
        instituicaoRepository.save(instituicao);

        return new CredencialDTO(clientId, clientSecret);
    }
}
