package tg.DocVers.Controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tg.DocVers.DTO.*;
import tg.DocVers.Service.InstituicaoService;

@RestController
@RequestMapping("/api/instituicao")
public class InstituicaoController {
    @Autowired
    private InstituicaoService instituicaoService;

    @GetMapping("/polo/{idAlvo}")
    public ResponseEntity<InstituicaoDTO> getPoloInstituicao(@PathVariable Long idAlvo,
                                                             @RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(instituicaoService.getPoloInstituicao(idAlvo, idInstituicao));
    }

    // Apenas utilizado pelo site do sistema, devido questões contratuais
    @PostMapping("/create")
    public ResponseEntity<InstituicaoDTO> createInstituicaoPolo(@RequestBody NewInstituicaoDTO newInstituicaoDTO,
                                                                @RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(instituicaoService.create(newInstituicaoDTO, idInstituicao));
    }

    // Apenas Ação Interna, o cliente não pode criar Instituições Matriz
    @PostMapping("/create/matriz")
    public ResponseEntity<InstituicaoDTO> createInstituicaoMatriz(@RequestBody NewInstituicaoMatrizDTO newInstituicaoMatrizDTO) {
        return ResponseEntity.ok(instituicaoService.createMatriz(newInstituicaoMatrizDTO));
    }

    @PostMapping("/reset/secret")
    public ResponseEntity<CredencialDTO> resetSecret(@RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(instituicaoService.resetSecret(idInstituicao));
    }
}
