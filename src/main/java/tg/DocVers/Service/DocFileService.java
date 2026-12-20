package tg.DocVers.Service;

import org.springframework.stereotype.Service;
import tg.DocVers.Exception.DevelopingException;
import tg.DocVers.Exception.FileException;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
public class DocFileService {
    public File getFileFromDocker(String nomeArquivo) {
        Path pastaDestino = Paths.get("/app/uploads").toAbsolutePath().normalize();

        try {
            if (!Files.exists(pastaDestino)) {
                Files.createDirectories(pastaDestino);
                return null;
            }

            File arquivo = new File(pastaDestino.toString(), nomeArquivo);

            if (!arquivo.exists()) throw new FileException("Arquivo não encontrado.");
            return arquivo;
        } catch (IOException e) {
            throw new RuntimeException("Não foi possível obter o arquivo \"" + nomeArquivo + "\"!");
        }
    }

    public void sendFileToDocker(File arquivoDocker) {
        try {
            Path pastaDestino = Paths.get("/app/uploads").toAbsolutePath().normalize();

            // Garante que a pasta de destino exista
            if (!Files.exists(pastaDestino)) {
                Files.createDirectories(pastaDestino);
            }

            // Define o caminho completo do arquivo de destino mantendo o nome original
            Path alvoDestino = pastaDestino.resolve(arquivoDocker.getName());

            // Copia o arquivo File para o diretório de destino no volume do Docker
            Files.copy(arquivoDocker.toPath(), alvoDestino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new RuntimeException("Não foi possível armazenar o arquivo. Tente novamente!", ex);
        }
    }

    public void deleteFileFromDocker(String nomeArquivo) {
        Path pastaDestino = Paths.get("/app/uploads").toAbsolutePath().normalize();

        try {
            if (!Files.exists(pastaDestino)) {
                Files.createDirectories(pastaDestino);
                return;
            }

            Path pathArquivo = Path.of(pastaDestino.toString(), nomeArquivo);

            if (!Files.exists(pathArquivo)) throw new FileException("Arquivo \"" + nomeArquivo + "\" inexistente!");

            Files.deleteIfExists(pathArquivo);
        } catch (IOException e) {
            throw new FileException("Não foi possível deletar o arquivo \"" + nomeArquivo + "\"!");
        }
    }
}
