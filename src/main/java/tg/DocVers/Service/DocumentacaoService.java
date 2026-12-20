package tg.DocVers.Service;

import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tg.DocVers.DTO.DocInfoDTO;
import tg.DocVers.DTO.FullDocDTO;
import tg.DocVers.DTO.NewDocDTO;
import tg.DocVers.Entity.DocInfo;
import tg.DocVers.Entity.Documentacao;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.TipoDocumento;
import tg.DocVers.Exception.FileException;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoInvalidaException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.DocInfoRepository;
import tg.DocVers.Repository.DocumentacaoRepository;
import tg.DocVers.Repository.InstituicaoRepository;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class DocumentacaoService {
    @Autowired
    private DocumentacaoRepository documentacaoRepository;
    @Autowired
    private DocInfoRepository docInfoRepository;
    @Autowired
    private InstituicaoRepository instituicaoRepository;
    @Autowired
    private DocInfoService docInfoService;
    @Autowired
    private DocFileService docFileService;
    @Autowired
    private TagService tagService;

    // Responsável por apontar qual classe está gerando o log
    private static final Logger logger = Logger.getLogger(DocumentacaoService.class.getName());

    // =============================================================================
    //  APENAS ESTÁ A SER DESENVOLVIDO PARA DOCUMENTOS COM TIPAGEM REGISTRO_INTERNO
    // =============================================================================
    //      A INSTITUIÇÃO MATRIZ PODE VER TODAS AS DOCUMENTAÇÕES DOS SEUS POLOS
    // =============================================================================

    // Obter documentação pelo id
    public Documentacao getDocumentacaoById(String id, Long idInstituicao) {
        Optional<Documentacao> documentacaoOptional = documentacaoRepository.findById(UUID.fromString(id));

        if (documentacaoOptional.isEmpty()) throw new RegistroInexistenteException("Não foi encontrado um documento com o id " + id);
        Documentacao documentacao = documentacaoOptional.get();

        // Valida se a informação da documentação pertence a respetiva instituição informada
        docInfoService.getDocInfo(idInstituicao, documentacao.getIdDocInfo());

        return documentacao;
    }

    // obter todas as documentações por idDocInfo
    public List<Documentacao> getDocumentacoesByIdDocInfo(Long idDocInfo, Long idInstituicao) {
        // Valida se a informação da documentação pertence a respetiva instituição informada
        docInfoService.getDocInfo(idInstituicao, idDocInfo);

        List<Documentacao> documentacaoList = documentacaoRepository.findAllByIdDocInfo(idDocInfo);

        if (documentacaoList.isEmpty()) throw new RegistroInexistenteException("Não foi encontrado nenhuma documentação com o ID informado.");

        return documentacaoList;
    }

    public File getFileFromDocker(UUID id, Long idInstituicao) {
        Documentacao documentacao = documentacaoRepository.getReferenceById(id);
        DocInfo docInfo = docInfoRepository.getReferenceById(documentacao.getIdDocInfo());

        if (!(docInfo.getIdInstituicao().equals(idInstituicao) || docInfo.getIdMatriz().equals(idInstituicao))) throw new SolicitacaoNegadaException("Não pode acessar esta documentação.");
        if (documentacao.getTipo().equals(TipoDocumento.REGISTRO_INTERNO)) throw new SolicitacaoInvalidaException("Esta documentação é interna, utilizar o outro endpoint.");
        if (!podeLerArquivo(documentacao.getNomeArquivo(), idInstituicao)) return null;


        // Envia idMatriz/idInstituicao/idDocInfo/arquivo
        return docFileService.getFileFromDocker(documentacao.getNomeArquivo());
    }

    // criar documentação do zero, com o DocInfo
    // Apenas o Polo pode criar uma documentação para eles
    @Transactional
    public FullDocDTO createFullDocumentacao(String nomeDocumento, NewDocDTO newDocDTO, Long idInstituicao, MultipartFile arquivo) {
        DocInfoDTO docInfoDTO = docInfoService.create(nomeDocumento, idInstituicao);
        DocInfo docInfo = new DocInfo(docInfoDTO);

        Documentacao documentacao = documentacaoRepository.save(
                new Documentacao(
                        docInfoDTO.id(),
                        newDocDTO.tipo(),
                        newDocDTO.texto()));

        // Retirar duplicidade
        documentacao.setNomeArquivo(setNomeArquivo(documentacao, idInstituicao));

        // Verificar se deve mandar o arquivo para o DOCKER
        if (!newDocDTO.tipo().equals(TipoDocumento.REGISTRO_INTERNO)) {
            try {
                File arquivoDocker = new File(documentacao.getNomeArquivo());
                File pasta = arquivoDocker.getParentFile();
                if (pasta != null) pasta.mkdirs();
                arquivo.transferTo(arquivoDocker.getAbsoluteFile());

                docFileService.sendFileToDocker(arquivoDocker);
            } catch (IOException e) {
                throw new FileException("Erro ao tratar o arquivo para o Docker");
            }
        }

        List<String> tags = tagService.getTagsOfDocInfo(docInfoDTO.id(), idInstituicao);
        return new FullDocDTO(new DocInfoDTO(docInfo, tags), List.of(documentacao));
    }

    // criar documentação
    // Apenas o Polo pode criar uma documentação para eles
    @Transactional
    public Documentacao createDocumentacao(NewDocDTO newDocDTO, Long idInstituicao, MultipartFile arquivo) {
        docInfoService.getDocInfo(idInstituicao, newDocDTO.idDocInfo());

        boolean registroInterno = newDocDTO.tipo().equals(TipoDocumento.REGISTRO_INTERNO);
        if (!registroInterno) validarArquivo(arquivo, newDocDTO.tipo());

        docInfoService.incrementDocInfoVersion(newDocDTO.idDocInfo(), idInstituicao);

        Documentacao documentacao = documentacaoRepository.save(new Documentacao(
                newDocDTO.idDocInfo(),
                newDocDTO.tipo(),
                newDocDTO.texto()));

        documentacao.setNomeArquivo(setNomeArquivo(documentacao, idInstituicao));

        if (!registroInterno) {
            try {
                File arquivoDocker = new File(documentacao.getNomeArquivo());
                File pasta = arquivoDocker.getParentFile();
                if (pasta != null) pasta.mkdirs();
                arquivo.transferTo(arquivoDocker.getAbsoluteFile());

                docFileService.sendFileToDocker(arquivoDocker);
            } catch (IOException e) {
                throw new FileException("Erro ao tratar o arquivo para o Docker");
            }
        }

        return documentacao;
    }

    // deletar documentações do mesmo DocInfo, não todos
    // Apenas o Polo pode deletar as suas documentações
    public void deleteListOfDocumentacao(List<UUID> listId, Long idDocInfo, Long idInstituicao) {
        List<Documentacao> documentacaoList = documentacaoRepository.findAllByIdDocInfoAndIdEmpresaAndId(listId, idDocInfo, idInstituicao);

        documentacaoList.forEach(documentacao -> {
            if (!documentacao.getTipo().equals(TipoDocumento.REGISTRO_INTERNO)) {
                docFileService.deleteFileFromDocker(documentacao.getNomeArquivo());
            }
        });

        documentacaoRepository.deleteAll(documentacaoList);

        // Confirmo se passou algum ID para passar em LOG
        documentacaoList.forEach(documentacao -> {
            if (listId.contains(documentacao.getId())) listId.remove(documentacao.getId());
        });

        if (!listId.isEmpty()) logger.warning("Não foram deletados os seguintes IDs: " + listId);

        // Deve Ajustar a versão máxima do DocInfo
        docInfoService.decrementDocInfoVersion(idDocInfo, idInstituicao);
    }

    private boolean podeLerArquivo(String nomeArquivo, Long idInstituicao) {
        if (nomeArquivo == null || idInstituicao == null) return false;

        String[] partes = nomeArquivo.split("/");
        // idMatriz/idInstituicao/idDocInfo/arquivo
        if (partes.length != 4) return false;

        // Bloqueia path traversal ("../") e segmentos vazios
        for (String parte : partes) {
            if (parte.isBlank() || parte.equals(".") || parte.equals("..")) return false;
        }

        String id = idInstituicao.toString();
        boolean ehMatrizDaPasta = partes[0].equals(id);
        boolean ehDonaDaPasta = partes[1].equals(id);

        return ehMatrizDaPasta || ehDonaDaPasta;
    }

    private void validarArquivo(MultipartFile arquivo, TipoDocumento tipo) {
        if (arquivo == null || arquivo.isEmpty())
            throw new SolicitacaoNegadaException("É necessário enviar um arquivo para este tipo de documentação.");

        String nome = arquivo.getOriginalFilename();
        int ponto = nome == null ? -1 : nome.lastIndexOf('.');
        if (ponto < 0 || ponto == nome.length() - 1)
            throw new SolicitacaoNegadaException("O arquivo precisa ter extensão.");

        // lastIndexOf pega só o último trecho: "relatorio.pdf.exe" vira ".exe" e é recusado
        String extensao = nome.substring(ponto).toLowerCase();

        if (!extensoesPermitidas(tipo).contains(extensao))
            throw new SolicitacaoNegadaException("Extensão do arquivo não corresponde ao tipo informado.");
    }

    private static Set<String> extensoesPermitidas(TipoDocumento tipo) {
        return switch (tipo) {
            case PDF -> Set.of(".pdf");
            case WORD -> Set.of(".doc", ".docx");
            case EXCEL -> Set.of(".xls", ".xlsx");
            default -> Set.of();
        };
    }

    private String setNomeArquivo(Documentacao documentacao, Long idInstituicao) {
        if (documentacao.getTipo() != TipoDocumento.REGISTRO_INTERNO) {
            DocInfoDTO docInfoDTO = docInfoService.getDocInfo(idInstituicao, documentacao.getIdDocInfo());
            DocInfo docInfo = new DocInfo(docInfoDTO);

            Instituicao instituicao = instituicaoRepository.findById(idInstituicao).orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado nenhuma instituição com o ID informado."));

            return instituicao.getIdMatriz() + "/" +docInfo.getIdInstituicao().toString() + "/" + documentacao.getIdDocInfo().toString() + "/" + documentacao.getId() + "." + documentacao.getTipo().toString().toLowerCase();
        } else {
            return null;
        }
    }
}
