package tg.DocVers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import tg.DocVers.Exception.FileException;
import tg.DocVers.Service.DocFileService;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DocFileServiceTest {
    @TempDir
    Path diretorio;

    @Test
    void gravaLeEDestroiArquivoAninhadoSemArquivoTemporario() throws Exception {
        DocFileService service = new DocFileService(diretorio.toString());
        String nome = "1/2/10/documento.pdf";
        service.sendFileToDocker(nome, new MockMultipartFile("arquivo", "documento.pdf", "application/pdf", "conteudo".getBytes()));

        assertEquals("conteudo", Files.readString(service.getFileFromDocker(nome).toPath()));
        service.deleteFileFromDocker(nome);
        service.deleteFileFromDocker(nome);
        assertFalse(Files.exists(diretorio.resolve(nome)));
    }

    @Test
    void bloqueiaPathTraversal() {
        DocFileService service = new DocFileService(diretorio.toString());
        assertThrows(FileException.class, () -> service.getFileFromDocker("../fora.pdf"));
    }
}
