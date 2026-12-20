package tg.DocVers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import tg.DocVers.Service.DocInfoService;
import tg.DocVers.Service.DocFileService;
import tg.DocVers.Service.DocumentacaoService;
import tg.DocVers.Service.TagService;

import java.io.File;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentacaoService")
public class DocumentacaoTest {
    private static final Long ID_MATRIZ = 1L;
    private static final Long ID_POLO = 2L;
    private static final Long ID_DOC_INFO = 10L;
    private static final UUID ID_DOCUMENTACAO = UUID.fromString("11111111-2222-3333-4444-555555555555");

    @Mock
    private DocumentacaoRepository documentacaoRepository;
    @Mock
    private DocInfoRepository docInfoRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private DocInfoService docInfoService;
    @Mock
    private DocFileService docFileService;
    @Mock
    private TagService tagService;
    @Mock
    private MultipartFile arquivo;

    @InjectMocks
    private DocumentacaoService documentacaoService;

    // ------------------------------------------------------------------ apoio

    private DocInfoDTO docInfoDTO() {
        return new DocInfoDTO(ID_DOC_INFO, ID_POLO, ID_MATRIZ, "Manual", 0,
                ZonedDateTime.now(), ZonedDateTime.now(), false, List.of());
    }

    private Instituicao polo() {
        Instituicao polo = new Instituicao();
        polo.setId(ID_POLO);
        polo.setIdMatriz(ID_MATRIZ);
        return polo;
    }

    private DocInfo docInfo(Long idInstituicao, Long idMatriz) {
        DocInfo docInfo = new DocInfo();
        docInfo.setId(ID_DOC_INFO);
        docInfo.setIdInstituicao(idInstituicao);
        docInfo.setIdMatriz(idMatriz);
        return docInfo;
    }

    private Documentacao documentacao(UUID id, TipoDocumento tipo, String nomeArquivo) {
        Documentacao documentacao = new Documentacao(ID_DOC_INFO, nomeArquivo, tipo, "texto", 1);
        documentacao.setId(id);
        return documentacao;
    }

    private void salvarComIdFixo() {
        when(documentacaoRepository.save(any(Documentacao.class))).thenAnswer(invocation -> {
            Documentacao salva = invocation.getArgument(0);
            salva.setId(ID_DOCUMENTACAO);
            return salva;
        });
    }

    private void prepararDownload(Documentacao documentacao, DocInfo docInfo) {
        when(documentacaoRepository.getReferenceById(documentacao.getId())).thenReturn(documentacao);
        when(docInfoRepository.getReferenceById(ID_DOC_INFO)).thenReturn(docInfo);
    }

    // ------------------------------------------------------ getDocumentacaoById

    @Test
    @DisplayName("getDocumentacaoById: devolve a documentação e valida o acesso ao DocInfo")
    void getDocumentacaoById_sucesso() {
        UUID id = UUID.randomUUID();
        Documentacao documentacao = documentacao(id, TipoDocumento.REGISTRO_INTERNO, null);
        when(documentacaoRepository.findById(id)).thenReturn(Optional.of(documentacao));

        Documentacao resultado = documentacaoService.getDocumentacaoById(id.toString(), ID_POLO);

        assertSame(documentacao, resultado);
        verify(docInfoService).getDocInfo(anyLong(), anyLong());
    }

    @Test
    @DisplayName("getDocumentacaoById: lança RegistroInexistente quando o id não existe")
    void getDocumentacaoById_inexistente() {
        UUID id = UUID.randomUUID();
        when(documentacaoRepository.findById(id)).thenReturn(Optional.empty());

        RegistroInexistenteException ex = assertThrows(RegistroInexistenteException.class,
                () -> documentacaoService.getDocumentacaoById(id.toString(), ID_POLO));

        assertEquals("Não foi encontrado um documento com o id " + id, ex.getMessage());
        verifyNoInteractions(docInfoService);
    }

    @Test
    @DisplayName("getDocumentacaoById: id que não é UUID lança IllegalArgumentException")
    void getDocumentacaoById_idInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> documentacaoService.getDocumentacaoById("nao-e-um-uuid", ID_POLO));

        verifyNoInteractions(documentacaoRepository, docInfoService);
    }

    @Test
    @DisplayName("getDocumentacaoById: propaga a negação quando o DocInfo é de outra instituição")
    void getDocumentacaoById_acessoNegado() {
        UUID id = UUID.randomUUID();
        when(documentacaoRepository.findById(id))
                .thenReturn(Optional.of(documentacao(id, TipoDocumento.REGISTRO_INTERNO, null)));
        doThrow(new SolicitacaoNegadaException("negado")).when(docInfoService).getDocInfo(anyLong(), anyLong());

        assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.getDocumentacaoById(id.toString(), ID_POLO));
    }

    @Test
    @DisplayName("getDocumentacaoById: chama getDocInfo(idInstituicao, idDoc) na ordem certa")
    void getDocumentacaoById_ordemDosArgumentos() {
        UUID id = UUID.randomUUID();
        when(documentacaoRepository.findById(id))
                .thenReturn(Optional.of(documentacao(id, TipoDocumento.REGISTRO_INTERNO, null)));

        documentacaoService.getDocumentacaoById(id.toString(), ID_POLO);

        verify(docInfoService).getDocInfo(ID_POLO, ID_DOC_INFO);
    }

    // ------------------------------------------------ getDocumentacoesByIdDocInfo

    @Test
    @DisplayName("getDocumentacoesByIdDocInfo: devolve todas as versões do DocInfo")
    void getDocumentacoesByIdDocInfo_sucesso() {
        List<Documentacao> versoes = List.of(
                documentacao(UUID.randomUUID(), TipoDocumento.PDF, "a.pdf"),
                documentacao(UUID.randomUUID(), TipoDocumento.PDF, "b.pdf"));
        when(documentacaoRepository.findAllByIdDocInfo(ID_DOC_INFO)).thenReturn(versoes);

        List<Documentacao> resultado = documentacaoService.getDocumentacoesByIdDocInfo(ID_DOC_INFO, ID_POLO);

        assertEquals(2, resultado.size());
        verify(docInfoService).getDocInfo(anyLong(), anyLong());
    }

    @Test
    @DisplayName("getDocumentacoesByIdDocInfo: lança RegistroInexistente quando a lista é vazia")
    void getDocumentacoesByIdDocInfo_listaVazia() {
        when(documentacaoRepository.findAllByIdDocInfo(ID_DOC_INFO)).thenReturn(List.of());

        assertThrows(RegistroInexistenteException.class,
                () -> documentacaoService.getDocumentacoesByIdDocInfo(ID_DOC_INFO, ID_POLO));
    }

    @Test
    @DisplayName("getDocumentacoesByIdDocInfo: não consulta documentações quando o acesso é negado")
    void getDocumentacoesByIdDocInfo_acessoNegado() {
        doThrow(new SolicitacaoNegadaException("negado")).when(docInfoService).getDocInfo(anyLong(), anyLong());

        assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.getDocumentacoesByIdDocInfo(ID_DOC_INFO, ID_POLO));

        verifyNoInteractions(documentacaoRepository);
    }

    @Test
    @DisplayName("getDocumentacoesByIdDocInfo: chama getDocInfo(idInstituicao, idDoc) na ordem certa")
    void getDocumentacoesByIdDocInfo_ordemDosArgumentos() {
        when(documentacaoRepository.findAllByIdDocInfo(ID_DOC_INFO))
                .thenReturn(List.of(documentacao(UUID.randomUUID(), TipoDocumento.PDF, "a.pdf")));

        documentacaoService.getDocumentacoesByIdDocInfo(ID_DOC_INFO, ID_POLO);

        verify(docInfoService).getDocInfo(ID_POLO, ID_DOC_INFO);
    }

    // -------------------------------------------------------- getFileFromDocker

    @Test
    @DisplayName("getFileFromDocker: o dono da documentação recebe o arquivo do Docker")
    void getFileFromDocker_donoRecebeArquivo() {
        String nome = "1/2/10/" + ID_DOCUMENTACAO + ".pdf";
        prepararDownload(documentacao(ID_DOCUMENTACAO, TipoDocumento.PDF, nome), docInfo(ID_POLO, ID_MATRIZ));
        File arquivoDocker = new File(nome);
        when(docFileService.getFileFromDocker(nome)).thenReturn(arquivoDocker);

        File resultado = documentacaoService.getFileFromDocker(ID_DOCUMENTACAO, ID_POLO);

        assertSame(arquivoDocker, resultado);
    }

    @Test
    @DisplayName("getFileFromDocker: a matriz do dono também recebe o arquivo")
    void getFileFromDocker_matrizRecebeArquivo() {
        String nome = "1/2/10/" + ID_DOCUMENTACAO + ".pdf";
        prepararDownload(documentacao(ID_DOCUMENTACAO, TipoDocumento.PDF, nome), docInfo(ID_POLO, ID_MATRIZ));
        File arquivoDocker = new File(nome);
        when(docFileService.getFileFromDocker(nome)).thenReturn(arquivoDocker);

        File resultado = documentacaoService.getFileFromDocker(ID_DOCUMENTACAO, ID_MATRIZ);

        assertSame(arquivoDocker, resultado);
    }

    @Test
    @DisplayName("getFileFromDocker: instituição sem relação com o documento é negada e o Docker não é tocado")
    void getFileFromDocker_instituicaoSemRelacao() {
        String nome = "1/2/10/" + ID_DOCUMENTACAO + ".pdf";
        prepararDownload(documentacao(ID_DOCUMENTACAO, TipoDocumento.PDF, nome), docInfo(ID_POLO, ID_MATRIZ));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.getFileFromDocker(ID_DOCUMENTACAO, 9L));

        assertEquals("Não pode acessar esta documentação.", ex.getMessage());
        verifyNoInteractions(docFileService);
    }

    @Test
    @DisplayName("getFileFromDocker: REGISTRO_INTERNO não tem arquivo e lança SolicitacaoInvalida")
    void getFileFromDocker_registroInterno() {
        prepararDownload(documentacao(ID_DOCUMENTACAO, TipoDocumento.REGISTRO_INTERNO, null), docInfo(ID_POLO, ID_MATRIZ));

        SolicitacaoInvalidaException ex = assertThrows(SolicitacaoInvalidaException.class,
                () -> documentacaoService.getFileFromDocker(ID_DOCUMENTACAO, ID_POLO));

        assertEquals("Esta documentação é interna, utilizar o outro endpoint.", ex.getMessage());
        verifyNoInteractions(docFileService);
    }

    // A matriz (id 1) passa na checagem de acesso, então o que decide é o caminho do arquivo
    @ParameterizedTest(name = "getFileFromDocker: caminho \"{0}\" devolve null e não toca no Docker")
    @CsvSource(value = {
            "5/6/10/arquivo.pdf",       // pasta de outra instituição
            "10/20/5/arquivo.pdf",      // id 1 não pode casar com o prefixo de 10
            "1/../10/arquivo.pdf",      // path traversal
            "1//10/arquivo.pdf",        // segmento vazio
            "1/2/arquivo.pdf",          // faltam segmentos
            "NULL"                      // documentação sem nome de arquivo
    }, nullValues = "NULL")
    void getFileFromDocker_caminhoInvalido(String nome) {
        prepararDownload(documentacao(ID_DOCUMENTACAO, TipoDocumento.PDF, nome), docInfo(ID_POLO, ID_MATRIZ));

        File resultado = documentacaoService.getFileFromDocker(ID_DOCUMENTACAO, ID_MATRIZ);

        assertNull(resultado);
        verifyNoInteractions(docFileService);
    }

    // --------------------------------------------------- createFullDocumentacao

    @Test
    @DisplayName("createFullDocumentacao: PDF cria DocInfo, salva a documentação e envia o arquivo ao Docker")
    void createFullDocumentacao_pdf() throws IOException {
        NewDocDTO novo = new NewDocDTO(null, "manual.pdf", TipoDocumento.PDF, "texto");
        when(docInfoService.create("Manual", ID_POLO)).thenReturn(docInfoDTO());
        salvarComIdFixo();
        when(docInfoService.getDocInfo(anyLong(), anyLong())).thenReturn(docInfoDTO());
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));
        when(tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_POLO)).thenReturn(List.of("PROVA"));

        FullDocDTO resultado = documentacaoService.createFullDocumentacao("Manual", novo, ID_POLO, arquivo);

        String esperado = "1/2/10/" + ID_DOCUMENTACAO + ".pdf"; // idMatriz/idInstituicao/idDocInfo/uuid.tipo

        ArgumentCaptor<File> captor = ArgumentCaptor.forClass(File.class);
        InOrder ordem = inOrder(arquivo, docFileService);
        ordem.verify(arquivo).transferTo(any(File.class));
        ordem.verify(docFileService).sendFileToDocker(captor.capture());
        assertEquals(esperado, captor.getValue().getPath().replace(File.separatorChar, '/'));

        assertEquals(1, resultado.documentacoes().size());
        Documentacao criada = resultado.documentacoes().get(0);
        assertEquals(esperado, criada.getNomeArquivo());
        assertEquals(TipoDocumento.PDF, criada.getTipo());
        assertEquals(ID_DOC_INFO, criada.getIdDocInfo());
        assertEquals(List.of("PROVA"), resultado.docInfoDTO().tags());
    }

    @Test
    @DisplayName("createFullDocumentacao: REGISTRO_INTERNO não gera nome de arquivo nem usa o Docker")
    void createFullDocumentacao_registroInterno() {
        NewDocDTO novo = new NewDocDTO(null, null, TipoDocumento.REGISTRO_INTERNO, "anotação interna");
        when(docInfoService.create("Ata", ID_POLO)).thenReturn(docInfoDTO());
        salvarComIdFixo();
        when(tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_POLO)).thenReturn(List.of());

        FullDocDTO resultado = documentacaoService.createFullDocumentacao("Ata", novo, ID_POLO, arquivo);

        assertNull(resultado.documentacoes().get(0).getNomeArquivo());
        assertEquals("anotação interna", resultado.documentacoes().get(0).getTexto());
        verifyNoInteractions(docFileService, arquivo);
        verify(docInfoService, never()).getDocInfo(anyLong(), anyLong());
    }

    @Test
    @DisplayName("createFullDocumentacao: erro ao transferir o arquivo vira FileException e nada vai ao Docker")
    void createFullDocumentacao_erroNaTransferencia() throws IOException {
        NewDocDTO novo = new NewDocDTO(null, "manual.pdf", TipoDocumento.PDF, "texto");
        when(docInfoService.create("Manual", ID_POLO)).thenReturn(docInfoDTO());
        salvarComIdFixo();
        when(docInfoService.getDocInfo(anyLong(), anyLong())).thenReturn(docInfoDTO());
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));
        doThrow(new IOException("disco cheio")).when(arquivo).transferTo(any(File.class));

        FileException ex = assertThrows(FileException.class,
                () -> documentacaoService.createFullDocumentacao("Manual", novo, ID_POLO, arquivo));

        assertEquals("Erro ao tratar o arquivo para o Docker", ex.getMessage());
        verify(docFileService, never()).sendFileToDocker(any(File.class));
    }

    @Test
    @DisplayName("createFullDocumentacao: lança RegistroInexistente se a instituição some ao montar o nome")
    void createFullDocumentacao_instituicaoInexistente() {
        NewDocDTO novo = new NewDocDTO(null, "manual.pdf", TipoDocumento.PDF, "texto");
        when(docInfoService.create("Manual", ID_POLO)).thenReturn(docInfoDTO());
        salvarComIdFixo();
        when(docInfoService.getDocInfo(anyLong(), anyLong())).thenReturn(docInfoDTO());
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class,
                () -> documentacaoService.createFullDocumentacao("Manual", novo, ID_POLO, arquivo));

        verifyNoInteractions(docFileService);
    }

    @Test
    @DisplayName("createFullDocumentacao: não salva a documentação se a criação do DocInfo falhar")
    void createFullDocumentacao_falhaAoCriarDocInfo() {
        NewDocDTO novo = new NewDocDTO(null, "manual.pdf", TipoDocumento.PDF, "texto");
        when(docInfoService.create("Manual", 99L)).thenThrow(new RegistroInexistenteException("sem instituição"));

        assertThrows(RegistroInexistenteException.class,
                () -> documentacaoService.createFullDocumentacao("Manual", novo, 99L, arquivo));

        verifyNoInteractions(documentacaoRepository, docFileService);
    }

    // ------------------------------------------------------- createDocumentacao

    @Test
    @DisplayName("createDocumentacao: valida, incrementa a versão, salva e depois envia ao Docker")
    void createDocumentacao_pdf() throws IOException {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, "manual.pdf", TipoDocumento.PDF, "texto");
        when(arquivo.getOriginalFilename()).thenReturn("manual.pdf");
        when(docInfoService.getDocInfo(anyLong(), anyLong())).thenReturn(docInfoDTO());
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));
        salvarComIdFixo();

        Documentacao resultado = documentacaoService.createDocumentacao(novo, ID_POLO, arquivo);

        assertEquals(TipoDocumento.PDF, resultado.getTipo());
        assertEquals(ID_DOC_INFO, resultado.getIdDocInfo());
        assertEquals("texto", resultado.getTexto());

        InOrder ordem = inOrder(docInfoService, documentacaoRepository, docFileService);
        ordem.verify(docInfoService).incrementDocInfoVersion(ID_DOC_INFO, ID_POLO);
        ordem.verify(documentacaoRepository).save(any(Documentacao.class));
        ordem.verify(docFileService).sendFileToDocker(any(File.class));
        verify(arquivo).transferTo(any(File.class));
    }

    @ParameterizedTest(name = "createDocumentacao: arquivo \"{0}\" não confere com o tipo {1}")
    @CsvSource({
            "manual.docx, PDF",
            "manual.txt, PDF",
            "manual.exe, PDF",
            "manual.pdf.exe, PDF"
    })
    void createDocumentacao_extensaoNaoConfere(String nomeOriginal, TipoDocumento tipo) {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, nomeOriginal, tipo, "texto");
        when(arquivo.getOriginalFilename()).thenReturn(nomeOriginal);

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.createDocumentacao(novo, ID_POLO, arquivo));

        assertEquals("Extensão do arquivo não corresponde ao tipo informado.", ex.getMessage());
        verify(docInfoService, never()).incrementDocInfoVersion(anyLong(), anyLong());
        verifyNoInteractions(docFileService, documentacaoRepository);
    }

    @Test
    @DisplayName("createDocumentacao: arquivo sem nome original é recusado")
    void createDocumentacao_semNomeOriginal() {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, null, TipoDocumento.PDF, "texto");
        when(arquivo.getOriginalFilename()).thenReturn(null);

        assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.createDocumentacao(novo, ID_POLO, arquivo));

        verifyNoInteractions(docFileService, documentacaoRepository);
    }

    @Test
    @DisplayName("createDocumentacao: nega quando o DocInfo não pertence à instituição")
    void createDocumentacao_acessoNegado() {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, "manual.pdf", TipoDocumento.PDF, "texto");
        doThrow(new SolicitacaoNegadaException("negado")).when(docInfoService).getDocInfo(anyLong(), anyLong());

        assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.createDocumentacao(novo, ID_POLO, arquivo));

        verifyNoInteractions(arquivo, docFileService, documentacaoRepository);
    }

    @Test
    @DisplayName("createDocumentacao: erro ao transferir o arquivo vira FileException e nada vai ao Docker")
    void createDocumentacao_erroNaTransferencia() throws IOException {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, "manual.pdf", TipoDocumento.PDF, "texto");
        when(arquivo.getOriginalFilename()).thenReturn("manual.pdf");
        when(docInfoService.getDocInfo(anyLong(), anyLong())).thenReturn(docInfoDTO());
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));
        salvarComIdFixo();
        doThrow(new IOException("disco cheio")).when(arquivo).transferTo(any(File.class));

        assertThrows(FileException.class, () -> documentacaoService.createDocumentacao(novo, ID_POLO, arquivo));

        verify(docFileService, never()).sendFileToDocker(any(File.class));
    }

    @Test
    @DisplayName("createDocumentacao: arquivo sem extensão deve ser recusado com SolicitacaoNegada")
    void createDocumentacao_arquivoSemExtensao() {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, "manual", TipoDocumento.PDF, "texto");
        when(arquivo.getOriginalFilename()).thenReturn("manual");

        assertThrows(SolicitacaoNegadaException.class,
                () -> documentacaoService.createDocumentacao(novo, ID_POLO, arquivo));
    }

    @Test
    @DisplayName("createDocumentacao: o nome do arquivo enviado ao Docker não pode conter null")
    void createDocumentacao_nomeDoArquivoSemNull() {
        NewDocDTO novo = new NewDocDTO(ID_DOC_INFO, "manual.pdf", TipoDocumento.PDF, "texto");
        when(arquivo.getOriginalFilename()).thenReturn("manual.pdf");
        when(docInfoService.getDocInfo(anyLong(), anyLong())).thenReturn(docInfoDTO());
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));
        salvarComIdFixo();

        documentacaoService.createDocumentacao(novo, ID_POLO, arquivo);

        ArgumentCaptor<File> captor = ArgumentCaptor.forClass(File.class);
        verify(docFileService).sendFileToDocker(captor.capture());
        String caminho = captor.getValue().getPath().replace(File.separatorChar, '/');
        assertFalse(caminho.contains("null"));
        assertTrue(caminho.endsWith(ID_DOCUMENTACAO + ".pdf"));
    }

    // --------------------------------------------------- deleteListOfDocumentacao

    @Test
    @DisplayName("deleteListOfDocumentacao: remove do Docker só os arquivos, apaga do banco e reajusta a versão")
    void deleteListOfDocumentacao_sucesso() {
        UUID idPdf = UUID.randomUUID();
        UUID idInterno = UUID.randomUUID();
        Documentacao comArquivo = documentacao(idPdf, TipoDocumento.PDF, "1/2/10/" + idPdf + ".pdf");
        Documentacao interna = documentacao(idInterno, TipoDocumento.REGISTRO_INTERNO, null);
        List<Documentacao> encontradas = List.of(comArquivo, interna);
        List<UUID> ids = new ArrayList<>(List.of(idPdf, idInterno));
        when(documentacaoRepository.findAllByIdDocInfoAndIdEmpresaAndId(ids, ID_DOC_INFO, ID_POLO))
                .thenReturn(encontradas);

        documentacaoService.deleteListOfDocumentacao(ids, ID_DOC_INFO, ID_POLO);

        verify(docFileService, times(1)).deleteFileFromDocker(anyString());
        InOrder ordem = inOrder(docFileService, documentacaoRepository, docInfoService);
        ordem.verify(docFileService).deleteFileFromDocker("1/2/10/" + idPdf + ".pdf");
        ordem.verify(documentacaoRepository).deleteAll(encontradas);
        ordem.verify(docInfoService).decrementDocInfoVersion(ID_DOC_INFO, ID_POLO);
        assertTrue(ids.isEmpty(), "Os ids apagados devem sair da lista recebida");
    }

    @Test
    @DisplayName("deleteListOfDocumentacao: ids que não foram encontrados continuam na lista (vão para o log)")
    void deleteListOfDocumentacao_idNaoEncontradoPermanece() {
        UUID idPdf = UUID.randomUUID();
        UUID idDeOutroDoc = UUID.randomUUID();
        Documentacao comArquivo = documentacao(idPdf, TipoDocumento.PDF, "1/2/10/" + idPdf + ".pdf");
        List<UUID> ids = new ArrayList<>(List.of(idPdf, idDeOutroDoc));
        when(documentacaoRepository.findAllByIdDocInfoAndIdEmpresaAndId(ids, ID_DOC_INFO, ID_POLO))
                .thenReturn(List.of(comArquivo));

        documentacaoService.deleteListOfDocumentacao(ids, ID_DOC_INFO, ID_POLO);

        assertEquals(List.of(idDeOutroDoc), ids);
        verify(documentacaoRepository).deleteAll(List.of(comArquivo));
        verify(docInfoService).decrementDocInfoVersion(ID_DOC_INFO, ID_POLO);
    }

    @Test
    @DisplayName("deleteListOfDocumentacao: nenhuma encontrada não mexe no Docker")
    void deleteListOfDocumentacao_nenhumaEncontrada() {
        List<UUID> ids = new ArrayList<>(List.of(UUID.randomUUID()));
        when(documentacaoRepository.findAllByIdDocInfoAndIdEmpresaAndId(ids, ID_DOC_INFO, ID_POLO))
                .thenReturn(List.of());

        documentacaoService.deleteListOfDocumentacao(ids, ID_DOC_INFO, ID_POLO);

        verifyNoInteractions(docFileService);
        verify(documentacaoRepository).deleteAll(List.<Documentacao>of());
        assertEquals(1, ids.size());
    }

    @Test
    @DisplayName("deleteListOfDocumentacao: propaga o erro do decrement depois de já ter apagado")
    void deleteListOfDocumentacao_erroNoDecrement() {
        UUID id = UUID.randomUUID();
        Documentacao interna = documentacao(id, TipoDocumento.REGISTRO_INTERNO, null);
        List<UUID> ids = new ArrayList<>(List.of(id));
        when(documentacaoRepository.findAllByIdDocInfoAndIdEmpresaAndId(ids, ID_DOC_INFO, ID_POLO))
                .thenReturn(List.of(interna));
        doThrow(new RegistroInexistenteException("Documentação mais recente não encontrada"))
                .when(docInfoService).decrementDocInfoVersion(ID_DOC_INFO, ID_POLO);

        assertThrows(RegistroInexistenteException.class,
                () -> documentacaoService.deleteListOfDocumentacao(ids, ID_DOC_INFO, ID_POLO));

        verify(documentacaoRepository).deleteAll(List.of(interna));
    }
}
