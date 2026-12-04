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
    @Value("${internal.id}")
    private String internalId;
    @Value("${internal.secret}")
    private String internalSecret;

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
    public ResponseEntity<InstituicaoDTO> createInstituicaoMatriz(@RequestBody NewInstituicaoMatrizDTO newInstituicaoMatrizDTO,
                                                                  @RequestHeader("client_id") String clientId,
                                                                  @RequestHeader("client_secret") String clientSecret) {
        // Verificação de autenticação interna
        if (!clientId.equals(internalId) || !clientSecret.equals(internalSecret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(instituicaoService.createMatriz(newInstituicaoMatrizDTO));
    }

    @PostMapping("/login")
    public ResponseEntity<InstituicaoDTO> login(@RequestBody LoginDTO loginDTO) {
        return ResponseEntity.ok(instituicaoService.login(loginDTO));
    }

    @PostMapping("/reset/senha")
    public ResponseEntity<InstituicaoDTO> resetSenha(@RequestAttribute("idInstituicao") Long idInstituicao,
                                                     @RequestHeader("token") String token,
                                                     @RequestBody ResetSenhaDTO resetSenhaDTO) {
        return ResponseEntity.ok(instituicaoService.resetSenha(idInstituicao, token, resetSenhaDTO));
    }

    @PostMapping("/reset/token")
    public ResponseEntity<String> resetToken(@RequestAttribute("idInstituicao") Long idInstituicao,
                                                  @RequestParam("tokenPrefix") String tokenPrefix) {
        return ResponseEntity.ok(instituicaoService.resetToken(idInstituicao, tokenPrefix));
    }
}
