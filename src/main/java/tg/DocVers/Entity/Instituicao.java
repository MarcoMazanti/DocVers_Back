package tg.DocVers.Entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tg.DocVers.DTO.NewInstituicaoDTO;
import tg.DocVers.DTO.NewInstituicaoMatrizDTO;

import java.time.LocalDate;

import static tg.DocVers.Security.ManagementHash.encriptarHash;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity(name = "instituicao")
public class Instituicao {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private Long idMatriz; // toda matriz possuirá este campo igual a 0, não podendo ser nulo
    private String nome;
    private String cnpj; // Campo único para identificar a empresa
    private String senha; // senha salva em hash
    private String token; // token gerado de forma aleatória e armazenado em hash, o token puro deve ter no mínimo 45 caracteres
    private String tokenPrefix; // prefixo determinado pela empresa
    @Enumerated(EnumType.STRING)
    private SituacaoEmpresa situacao;
    private LocalDate dataContrato;
    private LocalDate dataLimiteContrato;

    // O token não deve sair do sistema se não for para apresentar ele ao respectivo cliente ao efetuar o login no site
    // Senha e o token serão armazenados no sistema em hash, se for esquecido o token, o usuário poderá solicitar um novo token
    // Se ultrapassar o limite de tempo de contrato, a conta fica bloqueada até segundas alterações - Efetuar via scheduler
    // Empresa e os seus dados são deletados após 1 mês com o status como INATIVO - Efetuar via scheduler
    // Possível funcionalidade: enviar um e-mail para a empresa informando a troca do token via KAFKA


    public Instituicao(Long idMatriz, String nome, String cnpj, String senha, String tokenPrefix) {
        this.idMatriz = idMatriz;
        this.nome = nome;
        this.cnpj = cnpj;
        this.senha = senha;
        this.tokenPrefix = tokenPrefix;
    }

    public Instituicao(NewInstituicaoDTO newInstituicaoDTO, boolean encriptarSenha) {
        this.idMatriz = newInstituicaoDTO.idMatriz();
        this.nome = newInstituicaoDTO.nome();
        this.cnpj = newInstituicaoDTO.cnpj();
        this.senha = encriptarSenha ? encriptarHash(newInstituicaoDTO.senha()) : newInstituicaoDTO.senha();
        this.tokenPrefix = newInstituicaoDTO.tokenPrefix();
    }

    public Instituicao(NewInstituicaoMatrizDTO newInstituicaoMatrizDTO, boolean encriptarSenha) {
        this.idMatriz = 0L;
        this.nome = newInstituicaoMatrizDTO.nome();
        this.cnpj = newInstituicaoMatrizDTO.cnpj();
        this.senha = encriptarSenha ? encriptarHash(newInstituicaoMatrizDTO.senha()) : newInstituicaoMatrizDTO.senha();
        this.tokenPrefix = newInstituicaoMatrizDTO.tokenPrefix();
    }
}
