package tg.DocVers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.Entity.DocInfo;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.DocInfoRepository;
import tg.DocVers.Repository.DocTagsRepository;
import tg.DocVers.Repository.DocumentacaoRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Service.DocFileService;
import tg.DocVers.Service.DocInfoService;
import tg.DocVers.Service.TagService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocInfoTest {
    @Mock
    DocInfoRepository docInfoRepository;
    @Mock
    DocumentacaoRepository documentacaoRepository;
    @Mock
    DocTagsRepository docTagsRepository;
    @Mock
    InstituicaoRepository instituicaoRepository;
    @Mock
    TagService tagService;
    @Mock
    DocFileService docFileService;
    @InjectMocks DocInfoService docInfoService;

    private DocInfo documento(long dono) {
        DocInfo doc = new DocInfo();
        doc.setId(10L);
        doc.setIdInstituicao(dono);
        return doc;
    }

    @Test
    void exigirDonoPermiteSomenteInstituicaoProprietaria() {
        DocInfo doc = documento(2L);
        when(docInfoRepository.findById(10L)).thenReturn(Optional.of(doc));

        assertSame(doc, docInfoService.exigirDono(10L, 2L));
        assertThrows(SolicitacaoNegadaException.class, () -> docInfoService.exigirDono(10L, 1L));
    }

    @Test
    void incrementarVersaoExigeDono() {
        when(docInfoRepository.findById(10L)).thenReturn(Optional.of(documento(2L)));

        assertThrows(SolicitacaoNegadaException.class, () -> docInfoService.incrementDocInfoVersion(10L, 1L));
        verify(docInfoRepository, never()).save(any());
    }
}
