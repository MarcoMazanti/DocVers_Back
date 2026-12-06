package tg.DocVers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.Entity.DocInfo;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.Tags;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.DocInfoRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Repository.TagRepository;
import tg.DocVers.Service.TagService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TagService")
public class TagTest {
    private static final Long ID_MATRIZ = 1L;
    private static final Long ID_POLO = 2L;
    private static final Long ID_DOC_INFO = 10L;

    @Mock
    private TagRepository tagRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private DocInfoRepository docInfoRepository;

    @InjectMocks
    private TagService tagService;

    // ------------------------------------------------------------------ helpers

    // Para o TagService, "ser matriz" significa idMatriz == id (é isso que o service valida)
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

    private DocInfo docInfo(Long id, Long idInstituicao) {
        DocInfo docInfo = new DocInfo();
        docInfo.setId(id);
        docInfo.setIdInstituicao(idInstituicao);
        return docInfo;
    }

    // ------------------------------------------------------------------ getById

    @Test
    @DisplayName("getById: devolve a tag com o id informado")
    void getById_encontraTag() {
        Tags prova = new Tags(1, ID_MATRIZ, "prova");
        Tags trabalho = new Tags(2, ID_MATRIZ, "trabalho");
        when(tagRepository.findAllByIdInstituicao(ID_MATRIZ)).thenReturn(List.of(prova, trabalho));

        Tags resultado = tagService.getById(2, ID_MATRIZ);

        assertSame(trabalho, resultado);
    }

    @Test
    @DisplayName("getById: lança RegistroInexistente quando nenhuma tag tem o id")
    void getById_naoEncontrada() {
        when(tagRepository.findAllByIdInstituicao(ID_MATRIZ))
                .thenReturn(List.of(new Tags(1, ID_MATRIZ, "prova")));

        assertThrows(RegistroInexistenteException.class, () -> tagService.getById(99, ID_MATRIZ));
    }

    // -------------------------------------------------------- getAllByInstituicao

    @Test
    @DisplayName("getAllByInstituicao: repassa a lista que o repository devolve")
    void getAllByInstituicao_devolveLista() {
        List<Tags> tags = List.of(new Tags(1, ID_MATRIZ, "prova"), new Tags(2, ID_MATRIZ, "final"));
        when(tagRepository.findAllByIdInstituicao(ID_POLO)).thenReturn(tags);

        List<Tags> resultado = tagService.getAllByInstituicao(ID_POLO);

        assertEquals(2, resultado.size());
        verify(tagRepository).findAllByIdInstituicao(ID_POLO);
    }

    // ------------------------------------------------------------------ create

    @Test
    @DisplayName("create: a matriz cria a tag, que fica vinculada a ela")
    void create_matrizCriaTag() {
        Tags nova = new Tags(null, "prova final"); // setTag normaliza para PROVA_FINAL
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagRepository.save(nova)).thenReturn(nova);

        Tags resultado = tagService.create(nova, ID_MATRIZ);

        assertSame(nova, resultado);
        assertEquals(ID_MATRIZ, resultado.getIdInstituicao());
        assertEquals("PROVA_FINAL", resultado.getTag());
        verify(tagRepository).save(nova);
    }

    @Test
    @DisplayName("create: lança RegistroInexistente quando a instituição não existe")
    void create_instituicaoInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class,
                () -> tagService.create(new Tags(null, "prova"), 99L));

        verify(tagRepository, never()).save(any(Tags.class));
    }

    @Test
    @DisplayName("create: um polo não pode criar tags")
    void create_poloNaoPodeCriar() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo(ID_POLO, ID_MATRIZ)));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> tagService.create(new Tags(null, "prova"), ID_POLO));

        assertEquals("A Instituição não é uma matriz.", ex.getMessage());
        verify(tagRepository, never()).save(any(Tags.class));
    }

    // ------------------------------------------------------------------ update

    @Test
    @DisplayName("update: altera o texto da tag da própria matriz, normalizando o formato")
    void update_sucesso() {
        Tags existente = new Tags(5, ID_MATRIZ, "antiga");
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagRepository.findById(5)).thenReturn(Optional.of(existente));
        when(tagRepository.save(any(Tags.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tags resultado = tagService.update("nova tag", 5, ID_MATRIZ);

        ArgumentCaptor<Tags> captor = ArgumentCaptor.forClass(Tags.class);
        verify(tagRepository).save(captor.capture());
        assertEquals("NOVA_TAG", captor.getValue().getTag());
        assertEquals("NOVA_TAG", resultado.getTag());
        assertEquals(5, resultado.getId());
    }

    @Test
    @DisplayName("update: lança RegistroInexistente quando a instituição não existe")
    void update_instituicaoInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> tagService.update("x", 5, 99L));

        verifyNoInteractions(tagRepository);
    }

    @Test
    @DisplayName("update: um polo não pode alterar tags")
    void update_poloNaoPodeAlterar() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo(ID_POLO, ID_MATRIZ)));

        assertThrows(SolicitacaoNegadaException.class, () -> tagService.update("x", 5, ID_POLO));

        verifyNoInteractions(tagRepository);
    }

    @Test
    @DisplayName("update: lança RegistroInexistente quando a tag não existe")
    void update_tagInexistente() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagRepository.findById(5)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> tagService.update("x", 5, ID_MATRIZ));

        verify(tagRepository, never()).save(any(Tags.class));
    }

    @Test
    @DisplayName("update: nega alterar a tag de outra instituição")
    void update_tagDeOutraInstituicao() {
        Tags deOutra = new Tags(5, 77L, "alheia");
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagRepository.findById(5)).thenReturn(Optional.of(deOutra));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> tagService.update("x", 5, ID_MATRIZ));

        assertEquals("A Tag não pertence a esta Instituição.", ex.getMessage());
        verify(tagRepository, never()).save(any(Tags.class));
    }

    // ------------------------------------------------------------------ delete

    @Test
    @DisplayName("delete: remove a tag da própria matriz")
    void delete_sucesso() {
        Tags existente = new Tags(5, ID_MATRIZ, "antiga");
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagRepository.findById(5)).thenReturn(Optional.of(existente));

        tagService.delete(5, ID_MATRIZ);

        verify(tagRepository).delete(existente);
    }

    @Test
    @DisplayName("delete: nega remover a tag de outra instituição")
    void delete_tagDeOutraInstituicao() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(tagRepository.findById(5)).thenReturn(Optional.of(new Tags(5, 77L, "alheia")));

        assertThrows(SolicitacaoNegadaException.class, () -> tagService.delete(5, ID_MATRIZ));

        verify(tagRepository, never()).delete(any(Tags.class));
    }

    @Test
    @DisplayName("delete: um polo não pode remover tags")
    void delete_poloNaoPodeRemover() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo(ID_POLO, ID_MATRIZ)));

        assertThrows(SolicitacaoNegadaException.class, () -> tagService.delete(5, ID_POLO));

        verify(tagRepository, never()).delete(any(Tags.class));
    }

    // ------------------------------------------------------- getTagsOfDocInfo

    @Test
    @DisplayName("getTagsOfDocInfo: devolve as tags quando a matriz é dona do DocInfo")
    void getTagsOfDocInfo_sucesso() {
        Instituicao matriz = matriz(ID_MATRIZ);
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz));
        when(docInfoRepository.findById(ID_DOC_INFO)).thenReturn(Optional.of(docInfo(ID_DOC_INFO, ID_MATRIZ)));
        when(tagRepository.findTagsByIdDocInfoAndIdInstituicao(ID_DOC_INFO, ID_MATRIZ))
                .thenReturn(List.of("PROVA", "TRABALHO"));

        List<String> tags = tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_MATRIZ);

        assertEquals(List.of("PROVA", "TRABALHO"), tags);
    }

    @Test
    @DisplayName("getTagsOfDocInfo: lança RegistroInexistente quando a instituição não existe")
    void getTagsOfDocInfo_instituicaoInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> tagService.getTagsOfDocInfo(ID_DOC_INFO, 99L));

        verifyNoInteractions(docInfoRepository, tagRepository);
    }

    @Test
    @DisplayName("getTagsOfDocInfo: lança RegistroInexistente quando o DocInfo não existe")
    void getTagsOfDocInfo_docInfoInexistente() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(docInfoRepository.findById(ID_DOC_INFO)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class,
                () -> tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_MATRIZ));

        verifyNoInteractions(tagRepository);
    }

    @Test
    @DisplayName("getTagsOfDocInfo: lança RegistroInexistente quando a instituição do DocInfo não existe")
    void getTagsOfDocInfo_instituicaoDoDocInexistente() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(docInfoRepository.findById(ID_DOC_INFO)).thenReturn(Optional.of(docInfo(ID_DOC_INFO, 3L)));
        when(instituicaoRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class,
                () -> tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_MATRIZ));

        verifyNoInteractions(tagRepository);
    }

    @Test
    @DisplayName("getTagsOfDocInfo: nega quando o DocInfo pertence a outra instituição")
    void getTagsOfDocInfo_docDeOutraInstituicao() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz(ID_MATRIZ)));
        when(docInfoRepository.findById(ID_DOC_INFO)).thenReturn(Optional.of(docInfo(ID_DOC_INFO, 2L)));
        when(instituicaoRepository.findById(2L)).thenReturn(Optional.of(matriz(2L)));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_MATRIZ));

        assertEquals("O DocInfo não pertence a esta Instituição.", ex.getMessage());
        verifyNoInteractions(tagRepository);
    }

    @Test
    @DisplayName("getTagsOfDocInfo: polo dono do DocInfo deve conseguir ver as tags")
    void getTagsOfDocInfo_poloDonoDoDoc() {
        Instituicao polo = polo(ID_POLO, ID_MATRIZ);
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo));
        when(docInfoRepository.findById(ID_DOC_INFO)).thenReturn(Optional.of(docInfo(ID_DOC_INFO, ID_POLO)));
        when(tagRepository.findTagsByIdDocInfoAndIdInstituicao(ID_DOC_INFO, ID_POLO))
                .thenReturn(List.of("PROVA"));

        List<String> tags = tagService.getTagsOfDocInfo(ID_DOC_INFO, ID_POLO);

        assertEquals(List.of("PROVA"), tags);
    }
}
