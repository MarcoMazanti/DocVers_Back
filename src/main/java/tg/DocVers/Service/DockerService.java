package tg.DocVers.Service;

import org.springframework.stereotype.Service;
import tg.DocVers.Exception.DevelopingException;

import java.io.File;

@Service
public class DockerService {
    public File getFileFromDocker(String nomeArquivo) {
        throw new DevelopingException("Ainda em fase de senvolvimento.");
    }

    public void sendFileToDocker(File arquivoDocker) {
        throw new DevelopingException("Ainda em fase de senvolvimento.");
    }

    public void deleteFileFromDocker(String nomeArquivo) {
        throw new DevelopingException("Ainda em fase de senvolvimento.");
    }
}
