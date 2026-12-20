package tg.DocVers.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tg.DocVers.Exception.FileException;

import java.io.IOException;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;

@Service
public class DocFileService {
    private static final Logger LOGGER = Logger.getLogger(DocFileService.class.getName());
    private final Path pastaBase;

    public DocFileService(@Value("${storage.dir:/app/uploads}") String storageDir) {
        this.pastaBase = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    public File getFileFromDocker(String nomeArquivo) {
        Path arquivo = resolverArquivo(nomeArquivo);
        if (!Files.isRegularFile(arquivo)) throw new FileException("Arquivo não encontrado.");
        return arquivo.toFile();
    }

    public void sendFileToDocker(String nomeArquivo, MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) throw new FileException("Arquivo não enviado.");
        Path destino = resolverArquivo(nomeArquivo);
        try (var entrada = arquivo.getInputStream()) {
            Files.createDirectories(destino.getParent());
            Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new FileException("Não foi possível armazenar o arquivo.");
        }
    }

    /** Compatibilidade para integrações antigas; novos uploads devem usar MultipartFile. */
    @Deprecated
    public void sendFileToDocker(File arquivo) {
        if (arquivo == null || !arquivo.isFile()) throw new FileException("Arquivo não enviado.");
        Path destino = resolverArquivo(arquivo.getPath());
        try {
            Files.createDirectories(destino.getParent());
            Files.copy(arquivo.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new FileException("Não foi possível armazenar o arquivo.");
        }
    }

    /** A remoção é idempotente: uma ausência no volume não impede a limpeza do banco. */
    public void deleteFileFromDocker(String nomeArquivo) {
        Path arquivo = resolverArquivo(nomeArquivo);
        try {
            if (!Files.deleteIfExists(arquivo)) LOGGER.fine(() -> "Arquivo já inexistente: " + nomeArquivo);
        } catch (IOException e) {
            throw new FileException("Não foi possível deletar o arquivo \"" + nomeArquivo + "\"!");
        }
    }

    private Path resolverArquivo(String nomeArquivo) {
        if (nomeArquivo == null || nomeArquivo.isBlank()) throw new FileException("Nome de arquivo inválido.");
        Path arquivo = pastaBase.resolve(nomeArquivo).normalize();
        if (!arquivo.startsWith(pastaBase)) throw new FileException("Caminho de arquivo inválido.");
        return arquivo;
    }
}
