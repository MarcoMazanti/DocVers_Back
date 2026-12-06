package tg.DocVers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.DTO.DocInfoDTO;
import tg.DocVers.DTO.FullDocDTO;
import tg.DocVers.Entity.DocInfo;
import tg.DocVers.Entity.Documentacao;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.TipoDocumento;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.DocInfoRepository;
import tg.DocVers.Repository.DocumentacaoRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Service.DocInfoService;
import tg.DocVers.Service.TagService;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocInfoService")
public class DocInfoTest {
    private static final Long ID_MATRIZ = 1L;
    private static final Long ID_POLO = 2L;
    private static final Long ID_DOC = 10L;

    @Mock
    private DocInfoRepository docInfoRepository;
    @Mock
    private DocumentacaoRepository documentacaoRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private TagService tagService;

    @InjectMocks
    private DocInfoService docInfoService;

    // ------------------------------------------------------------------ apoio

    // Matriz "dona de si mesma" (idMatriz == id), como o TagService e o DocInfoService validam
    private Instituicao matriz(Long id) {
        Instituicao matriz = new Instituicao();
        matriz.setId(id);
        matriz.setIdMatriz(id);
        return matriz;
    }

    private Instituicao polo(Long id, Long idMatriz) {
        Instituicao polo = new Instituicao();
        polo.setId(id);
        polo.setIdMatriz(idMatriz);
        return polo;
    }

    private DocInfo docInfo(Long id, Long idInstituicao, boolean publico) {
        DocInfo docInfo = new DocInfo();
        docInfo.setId(id);
        docInfo.setIdInstituicao(idInstituicao);
        docInfo.setIdMatriz(ID_MATRIZ);
        docInfo.setNome("Manual");
        docInfo.setVersaoMax(1);
        docInfo.setCriadoEm(ZonedDateTime.now().minusDays(1));
        docInfo.setAtualizadoEm(ZonedDateTime.now().minusDays(1));
        docInfo.setPublicoInstituicao(publico);
        return docInfo;
    }

    private DocInfoDTO docInfoDTO(Long id, Long idInstituicao, int versaoMax) {
        return new DocInfoDTO(id, idInstituicao, ID_MATRIZ, "Manual", versaoMax,
                ZonedDateTime.now().minusDays(1), ZonedDateTime.now().minusDays(1), false, List.of("PROVA"));
    }

    private Documentacao documentacao(int versao) {
        return new Documentacao(ID_DOC, null, TipoDocumento.REGISTRO_INTERNO, "texto", versao);
    }

    // ----------------------------------------------------------- getAllDocInfos

    @Test
    @DisplayName("getAllDocInfos: monta um DTO para cada DocInfo, com as tags de cada um")
    void getAllDocInfos_montaDtosComTags() {
        when(docInfoRepository.findAllByIdInstituicao(ID_MATRIZ))
                .thenReturn(List.of(docInfo(10L, ID_MATRIZ, false), docInfo(11L, ID_MATRIZ, false)));
        when(tagService.getTagsOfDocInfo(10L, ID_MATRIZ)).thenReturn(List.of("PROVA"));
        when(tagService.getTagsOfDocInfo(11L, ID_MATRIZ)).thenReturn(List.of("TRABALHO", "FINAL"));

        List<DocInfoDTO> resultado = docInfoService.getAllDocInfos(ID_MATRIZ);

        assertEquals(2, resultado.size());
        assertEquals(10L, resultado.get(0).id());
        assertEquals(List.of("PROVA"), resultado.get(0).tags());
        assertEquals(11L, resultado.get(1).id());
        assertEquals(List.of("TRABALHO", "FINAL"), resultado.get(1).tags());
        verify(tagService, times(2)).getTagsOfDocInfo(anyLong(), eq(ID_MATRIZ));
    }

    @Test
    @DisplayName("getAllDocInfos: sem DocInfos devolve lista vazia e não consulta tags")
    void getAllDocInfos_listaVazia() {
        when(docInfoRepository.findAllByIdInstituicao(ID_MATRIZ)).thenReturn(List.of());

        List<DocInfoDTO> resultado = docInfoService.getAllDocInfos(ID_MATRIZ);

        assertTrue(resultado.isEmpty());
        verifyNoInteractions(tagService);
    }

    // ------------------------------------------------------------------ getDocInfo

    @Test
    @DisplayName("getDocInfo: lança RegistroInexistente quando o DocInfo não existe")
    void getDocInfo_docInfoInexistente() {
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> docInfoService.getDocInfo(ID_MATRIZ, ID_DOC));

        verifyNoInteractions(instituicaoRepository, tagService);
    }

    @Test
    @DisplayName("getDocInfo: lança RegistroInexistente quando a instituição do documento não existe")
    void getDocInfo_instituicaoDoDocumentoInexistente() {
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.of(docInfo(ID_DOC, ID_MATRIZ, true)));
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> docInfoService.getDocInfo(ID_MATRIZ, ID_DOC));

        verifyNoInteractions(tagService);
    }

    @Test
    @DisplayName("getDocInfo: lança RegistroInexistente quando a instituição solicitante não existe")
    void getDocInfo_instituicaoSolicitanteInexistente() {
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.of(docInfo(ID_DOC, ID_MATRIZ, true)));
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> docInfoService.getDocInfo(99L, ID_DOC));

        verifyNoInteractions(tagService);
    }

    @Test
    @DisplayName("getDocInfo: nega o acesso ao DocInfo de outra instituição")
    void getDocInfo_docDeOutraInstituicao() {
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.of(docInfo(ID_DOC, ID_POLO, true)));
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(matriz(ID_POLO)));
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));

        assertThrows(SolicitacaoNegadaException.class, () -> docInfoService.getDocInfo(ID_MATRIZ, ID_DOC));

        verifyNoInteractions(tagService);
    }

    @Test
    @DisplayName("getDocInfo: devolve o DTO com as tags quando o acesso é permitido")
    void getDocInfo_sucesso() {
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.of(docInfo(ID_DOC, ID_MATRIZ, true)));
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagService.getTagsOfDocInfo(ID_DOC, ID_MATRIZ)).thenReturn(List.of("PROVA", "FINAL"));

        DocInfoDTO resultado = docInfoService.getDocInfo(ID_MATRIZ, ID_DOC);

        assertEquals(ID_DOC, resultado.id());
        assertEquals(ID_MATRIZ, resultado.idInstituicao());
        assertTrue(resultado.publicoInstituicao());
        assertEquals(List.of("PROVA", "FINAL"), resultado.tags());
    }

    @Test
    @DisplayName("getDocInfo: polo deve ver o próprio DocInfo, mesmo não público")
    void getDocInfo_poloVeProprioDocumento() {
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.of(docInfo(ID_DOC, ID_POLO, false)));
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo(ID_POLO, ID_MATRIZ)));
        when(tagService.getTagsOfDocInfo(ID_DOC, ID_POLO)).thenReturn(List.of());

        DocInfoDTO resultado = docInfoService.getDocInfo(ID_POLO, ID_DOC);

        assertEquals(ID_DOC, resultado.id());
    }

    @Test
    @DisplayName("getDocInfo: polo vê DocInfo público de outro polo da mesma matriz")
    void getDocInfo_poloVeDocumentoPublicoDeOutroPolo() {
        Long idOutroPolo = 3L;
        when(docInfoRepository.findById(ID_DOC)).thenReturn(Optional.of(docInfo(ID_DOC, idOutroPolo, true)));
        when(instituicaoRepository.findById(idOutroPolo)).thenReturn(Optional.of(polo(idOutroPolo, ID_MATRIZ)));
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo(ID_POLO, ID_MATRIZ)));
        when(tagService.getTagsOfDocInfo(ID_DOC, ID_POLO)).thenReturn(List.of());

        DocInfoDTO resultado = docInfoService.getDocInfo(ID_POLO, ID_DOC);

        assertEquals(ID_DOC, resultado.id());
    }

    // ------------------------------------------------- getDocInfoByVersion (spy)

    @Test
    @DisplayName("getDocInfoByVersion: junta o DocInfo com a documentação da versão pedida")
    void getDocInfoByVersion_sucesso() {
        DocInfoService servico = spy(docInfoService);
        DocInfoDTO dto = docInfoDTO(ID_DOC, ID_MATRIZ, 2);
        doReturn(dto).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);
        Documentacao versao2 = documentacao(2);
        when(documentacaoRepository.findByIdDocInfoAndVersao(ID_DOC, 2)).thenReturn(Optional.of(versao2));

        FullDocDTO resultado = servico.getDocInfoByVersion(ID_MATRIZ, ID_DOC, 2);

        assertSame(dto, resultado.docInfoDTO());
        assertEquals(List.of(versao2), resultado.documentacoes());
    }

    @Test
    @DisplayName("getDocInfoByVersion: lança RegistroInexistente quando a versão não existe")
    void getDocInfoByVersion_versaoInexistente() {
        DocInfoService servico = spy(docInfoService);
        doReturn(docInfoDTO(ID_DOC, ID_MATRIZ, 2)).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);
        when(documentacaoRepository.findByIdDocInfoAndVersao(ID_DOC, 9)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> servico.getDocInfoByVersion(ID_MATRIZ, ID_DOC, 9));
    }

    @Test
    @DisplayName("getDocInfoByVersion: propaga a negação de acesso do getDocInfo")
    void getDocInfoByVersion_acessoNegado() {
        DocInfoService servico = spy(docInfoService);
        doThrow(new SolicitacaoNegadaException("negado")).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);

        assertThrows(SolicitacaoNegadaException.class, () -> servico.getDocInfoByVersion(ID_MATRIZ, ID_DOC, 1));

        verifyNoInteractions(documentacaoRepository);
    }

    // ---------------------------------------------------- getAllDocInfo (spy)

    @Test
    @DisplayName("getAllDocInfo: devolve o DocInfo com todas as versões")
    void getAllDocInfo_sucesso() {
        DocInfoService servico = spy(docInfoService);
        DocInfoDTO dto = docInfoDTO(ID_DOC, ID_MATRIZ, 2);
        doReturn(dto).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);
        List<Documentacao> versoes = List.of(documentacao(1), documentacao(2));
        when(documentacaoRepository.findAllByIdDocInfo(ID_DOC)).thenReturn(versoes);

        FullDocDTO resultado = servico.getAllDocInfo(ID_MATRIZ, ID_DOC);

        assertSame(dto, resultado.docInfoDTO());
        assertEquals(2, resultado.documentacoes().size());
    }

    @Test
    @DisplayName("getAllDocInfo: lança RegistroInexistente quando não há nenhuma documentação")
    void getAllDocInfo_semDocumentacoes() {
        DocInfoService servico = spy(docInfoService);
        doReturn(docInfoDTO(ID_DOC, ID_MATRIZ, 0)).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);
        when(documentacaoRepository.findAllByIdDocInfo(ID_DOC)).thenReturn(List.of());

        assertThrows(RegistroInexistenteException.class, () -> servico.getAllDocInfo(ID_MATRIZ, ID_DOC));
    }

    // ------------------------------------------------------------------ create

    @Test
    @DisplayName("create: salva o DocInfo da instituição com versão 0 e devolve o DTO")
    void create_sucesso() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo(ID_POLO, ID_MATRIZ)));
        // simula o banco gerando o id ao salvar
        when(docInfoRepository.save(any(DocInfo.class))).thenAnswer(invocation -> {
            DocInfo salvo = invocation.getArgument(0);
            salvo.setId(50L);
            return salvo;
        });
        when(tagService.getTagsOfDocInfo(50L, ID_POLO)).thenReturn(List.of());

        DocInfoDTO resultado = docInfoService.create("Manual do aluno", ID_POLO);

        ArgumentCaptor<DocInfo> captor = ArgumentCaptor.forClass(DocInfo.class);
        verify(docInfoRepository).save(captor.capture());
        DocInfo enviado = captor.getValue();
        assertEquals(ID_POLO, enviado.getIdInstituicao());
        assertEquals(ID_MATRIZ, enviado.getIdMatriz());
        assertEquals("Manual do aluno", enviado.getNome());
        assertEquals(0, enviado.getVersaoMax());
        assertNotNull(enviado.getCriadoEm());
        assertNotNull(enviado.getAtualizadoEm());

        assertEquals(50L, resultado.id());
        assertEquals("Manual do aluno", resultado.nome());
        assertTrue(resultado.tags().isEmpty());
    }

    @Test
    @DisplayName("create: lança RegistroInexistente quando a instituição não existe")
    void create_instituicaoInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> docInfoService.create("Manual", 99L));

        verify(docInfoRepository, never()).save(any(DocInfo.class));
    }

    // ------------------------------------------------------ updateNome (spy)

    @Test
    @DisplayName("updateNome: salva o novo nome e atualiza a data de atualização")
    void updateNome_sucesso() {
        DocInfoService servico = spy(docInfoService);
        DocInfoDTO atual = docInfoDTO(ID_DOC, ID_MATRIZ, 3);
        doReturn(atual).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);
        when(docInfoRepository.save(any(DocInfo.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tagService.getTagsOfDocInfo(ID_DOC, ID_MATRIZ)).thenReturn(List.of("PROVA"));

        DocInfoDTO resultado = servico.updateNome(ID_MATRIZ, ID_DOC, "Novo nome");

        ArgumentCaptor<DocInfo> captor = ArgumentCaptor.forClass(DocInfo.class);
        verify(docInfoRepository).save(captor.capture());
        DocInfo salvo = captor.getValue();
        assertEquals("Novo nome", salvo.getNome());
        assertEquals(3, salvo.getVersaoMax(), "Renomear não pode mexer na versão");
        assertEquals(atual.criadoEm(), salvo.getCriadoEm());
        assertTrue(salvo.getAtualizadoEm().isAfter(atual.atualizadoEm()));

        assertEquals("Novo nome", resultado.nome());
        assertEquals(List.of("PROVA"), resultado.tags());
    }

    @Test
    @DisplayName("updateNome: não salva nada quando o acesso é negado")
    void updateNome_acessoNegado() {
        DocInfoService servico = spy(docInfoService);
        doThrow(new SolicitacaoNegadaException("negado")).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);

        assertThrows(SolicitacaoNegadaException.class, () -> servico.updateNome(ID_MATRIZ, ID_DOC, "Novo"));

        verify(docInfoRepository, never()).save(any(DocInfo.class));
    }

    // -------------------------------------------------------- delete (spy)

    @Test
    @DisplayName("delete: apaga primeiro as documentações e depois o DocInfo")
    void delete_apagaDocumentacoesAntesDoDocInfo() {
        DocInfoService servico = spy(docInfoService);
        List<Documentacao> versoes = List.of(documentacao(1), documentacao(2));
        FullDocDTO completo = new FullDocDTO(docInfoDTO(ID_DOC, ID_MATRIZ, 2), versoes);
        doReturn(completo).when(servico).getAllDocInfo(ID_MATRIZ, ID_DOC);

        servico.delete(ID_MATRIZ, ID_DOC);

        InOrder ordem = inOrder(documentacaoRepository, docInfoRepository);
        ordem.verify(documentacaoRepository).deleteAll(versoes);
        ordem.verify(docInfoRepository).deleteById(ID_DOC);
    }

    @Test
    @DisplayName("delete: não apaga nada quando o DocInfo não existe")
    void delete_docInexistente() {
        DocInfoService servico = spy(docInfoService);
        doThrow(new RegistroInexistenteException("não existe")).when(servico).getAllDocInfo(ID_MATRIZ, ID_DOC);

        assertThrows(RegistroInexistenteException.class, () -> servico.delete(ID_MATRIZ, ID_DOC));

        verify(documentacaoRepository, never()).deleteAll(anyIterable());
        verify(docInfoRepository, never()).deleteById(anyLong());
    }

    // -------------------------------------------- incrementDocInfoVersion (spy)

    @Test
    @DisplayName("incrementDocInfoVersion: soma 1 na versão máxima e atualiza a data")
    void incrementDocInfoVersion_sucesso() {
        DocInfoService servico = spy(docInfoService);
        DocInfoDTO atual = docInfoDTO(ID_DOC, ID_MATRIZ, 3);
        doReturn(atual).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);

        servico.incrementDocInfoVersion(ID_DOC, ID_MATRIZ);

        ArgumentCaptor<DocInfo> captor = ArgumentCaptor.forClass(DocInfo.class);
        verify(docInfoRepository).save(captor.capture());
        assertEquals(4, captor.getValue().getVersaoMax());
        assertTrue(captor.getValue().getAtualizadoEm().isAfter(atual.atualizadoEm()));
    }

    @Test
    @DisplayName("incrementDocInfoVersion: não salva quando o acesso é negado")
    void incrementDocInfoVersion_acessoNegado() {
        DocInfoService servico = spy(docInfoService);
        doThrow(new SolicitacaoNegadaException("negado")).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);

        assertThrows(SolicitacaoNegadaException.class, () -> servico.incrementDocInfoVersion(ID_DOC, ID_MATRIZ));

        verify(docInfoRepository, never()).save(any(DocInfo.class));
    }

    // -------------------------------------------- decrementDocInfoVersion (spy)

    @Test
    @DisplayName("decrementDocInfoVersion: ajusta a versão máxima para a da documentação mais recente")
    void decrementDocInfoVersion_sucesso() {
        DocInfoService servico = spy(docInfoService);
        when(documentacaoRepository.findLastVersionByIdDocInfoAndIdEmpresa(ID_DOC, ID_MATRIZ))
                .thenReturn(Optional.of(documentacao(2)));
        doReturn(docInfoDTO(ID_DOC, ID_MATRIZ, 3)).when(servico).getDocInfo(ID_MATRIZ, ID_DOC);

        servico.decrementDocInfoVersion(ID_DOC, ID_MATRIZ);

        ArgumentCaptor<DocInfo> captor = ArgumentCaptor.forClass(DocInfo.class);
        verify(docInfoRepository).save(captor.capture());
        assertEquals(2, captor.getValue().getVersaoMax());
    }

    @Test
    @DisplayName("decrementDocInfoVersion: lança RegistroInexistente quando não há documentação")
    void decrementDocInfoVersion_semDocumentacao() {
        DocInfoService servico = spy(docInfoService);
        when(documentacaoRepository.findLastVersionByIdDocInfoAndIdEmpresa(ID_DOC, ID_MATRIZ))
                .thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> servico.decrementDocInfoVersion(ID_DOC, ID_MATRIZ));

        verify(servico, never()).getDocInfo(anyLong(), anyLong());
        verify(docInfoRepository, never()).save(any(DocInfo.class));
    }
}
