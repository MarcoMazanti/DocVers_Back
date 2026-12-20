package tg.DocVers.Controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tg.DocVers.DTO.FullDocDTO;
import tg.DocVers.DTO.NewDocDTO;
import tg.DocVers.Entity.Documentacao;
import tg.DocVers.Service.DocumentacaoService;

import java.nio.file.Files;
import java.io.File;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documentacao")
public class DocumentacaoController {
    @Autowired
    private DocumentacaoService documentacaoService;

    // ===========================================================================
    //  FOCO PARA DESENVOLVIMENTO DOS ENDPOINTS POST, DEVEM INTEGRAR COM O DOCKER
    // ===========================================================================

    @GetMapping("/{id}")
    public ResponseEntity<Documentacao> getDocumentacaoById(
            @PathVariable String id,
            @RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(documentacaoService.getDocumentacaoById(id, idInstituicao));
    }

    @GetMapping("/list/{idDocInfo}")
    public ResponseEntity<List<Documentacao>> getDocumentacoesByIdDocInfo(
            @PathVariable Long idDocInfo,
            @RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(documentacaoService.getDocumentacoesByIdDocInfo(idDocInfo, idInstituicao));
    }

    @GetMapping("/doc/{idArquivo}")
    public ResponseEntity<Resource> getFileFromDocker(
            @PathVariable String idArquivo,
            @RequestAttribute("idInstituicao") Long idInstituicao) {
        File arquivo = documentacaoService.getFileFromDocker(UUID.fromString(idArquivo), idInstituicao);
        MediaType contentType;
        try {
            String tipo = Files.probeContentType(arquivo.toPath());
            contentType = tipo == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(tipo);
        } catch (Exception ignored) {
            contentType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(arquivo.getName()).build().toString())
                .body(new FileSystemResource(arquivo));
    }

    @PostMapping(path = "/create/full", consumes = {"multipart/form-data"})
    public ResponseEntity<FullDocDTO> createFullDocumentacao(
            @RequestParam("nomeDocumento") String nomeDocumento,
            @RequestPart(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestPart("dados") NewDocDTO newDocDTO,
            @RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(documentacaoService.createFullDocumentacao(nomeDocumento, newDocDTO, idInstituicao, arquivo));
    }

    @PostMapping(path = "/create", consumes = {"multipart/form-data"})
    public ResponseEntity<Documentacao> createDocumentacao(
            @RequestPart(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestPart("dados") NewDocDTO newDocDTO,
            @RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(documentacaoService.createDocumentacao(newDocDTO, idInstituicao, arquivo));
    }

    @DeleteMapping("/{idDocInfo}")
    public void deleteListOfDocumentacao(
            @RequestBody List<UUID> listId,
            @PathVariable Long idDocInfo,
            @RequestAttribute("idInstituicao") Long idInstituicao) {
        documentacaoService.deleteListOfDocumentacao(listId, idDocInfo, idInstituicao);
    }
}
