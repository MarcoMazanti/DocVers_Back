package tg.DocVers.Controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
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
                                                            @RequestAttribute("idInstituicao") int idInstituicao) {
        return ResponseEntity.ok(instituicaoService.create(newInstituicaoDTO, (long) idInstituicao));
    }

    // Apenas Ação Interna, o cliente não pode criar Instituições Matriz
    @PostMapping("/create/matriz")
    public ResponseEntity<InstituicaoDTO> createInstituicaoMatriz(@RequestBody NewInstituicaoMatrizDTO newInstituicaoMatrizDTO) {
        return ResponseEntity.ok(instituicaoService.createMatriz(newInstituicaoMatrizDTO));
    }

    @PostMapping("/login")
    public ResponseEntity<InstituicaoDTO> login(@RequestBody LoginDTO loginDTO) {
        return ResponseEntity.ok(instituicaoService.login(loginDTO));
    }

    @PostMapping("/reset/senha")
    public ResponseEntity<InstituicaoDTO> resetSenha(@RequestAttribute("idInstituicao") Long idInstituicao,
                                                     @RequestBody ResetSenhaDTO resetSenhaDTO) {
        return ResponseEntity.ok(instituicaoService.resetSenha(idInstituicao, resetSenhaDTO));
    }

    @PostMapping("/reset/secret")
    public ResponseEntity<CredencialDTO> resetSecret(@RequestAttribute("idInstituicao") Long idInstituicao) {
        return ResponseEntity.ok(instituicaoService.resetSecret(idInstituicao));
    }
}
