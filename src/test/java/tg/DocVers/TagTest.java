package tg.DocVers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.Tags;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.DocInfoRepository;
import tg.DocVers.Repository.DocTagsRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Repository.TagRepository;
import tg.DocVers.Service.TagService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TagTest {
    @Mock
    TagRepository tagRepository;
    @Mock
    InstituicaoRepository instituicaoRepository;
    @Mock
    DocInfoRepository docInfoRepository;
    @Mock
    DocTagsRepository docTagsRepository;
    @InjectMocks
    TagService tagService;

    private Instituicao matriz(long id) {
        Instituicao instituicao = new Instituicao();
        instituicao.setId(id);
        instituicao.setIdMatriz(0L);
        return instituicao;
    }

    @Test
    void matrizComIdMatrizZeroPodeCriarTag() {
        Tags tag = new Tags(null, "prova final");
        when(instituicaoRepository.findById(1L)).thenReturn(Optional.of(matriz(1)));
        when(tagRepository.save(tag)).thenReturn(tag);

        assertSame(tag, tagService.create(tag, 1L));
        assertEquals(1L, tag.getIdInstituicao());
    }

    @Test
    void donoPodeAtribuirTag() {
        Tags tag = new Tags(7, 2L, "prova");
        when(tagRepository.findAllByIdInstituicao(2L)).thenReturn(java.util.List.of(tag));
        when(docInfoRepository.canInstituicaoManipulateTagsOfThisDocInfo(10L, 2L)).thenReturn(true);

        tagService.attributeTagsToDocInfo(7, 10L, 2L);
        verify(docTagsRepository).save(any());
    }

    @Test
    void estranhoOuDocumentoAusenteNaoPodeAtribuirTag() {
        Tags tag = new Tags(7, 2L, "prova");
        when(tagRepository.findAllByIdInstituicao(2L)).thenReturn(java.util.List.of(tag));
        when(docInfoRepository.canInstituicaoManipulateTagsOfThisDocInfo(10L, 2L)).thenReturn(null);

        assertThrows(SolicitacaoNegadaException.class, () -> tagService.attributeTagsToDocInfo(7, 10L, 2L));
        verifyNoInteractions(docTagsRepository);
    }
}
