package tg.DocVers.Entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tg.DocVers.DTO.NewInstituicaoDTO;
import tg.DocVers.DTO.NewInstituicaoMatrizDTO;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity(name = "instituicao")
public class Instituicao {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private Long idMatriz; // toda matriz possuirá este campo igual a 0, não podendo ser nulo
    private Long idEndereco; // endereço pertence à API de Conta e Compras
    @Column(nullable = false, unique = true, length = 14)
    private String cnpj; // só dígitos
    @Column(nullable = false)
    private String emailInstitucional;
    private String telefone;
    private String nomeFantasia;
    private String razaoSocial;
    @Column(unique = true)
    private String clientId; // token gerado de forma aleatória, serve para identificar o usuário no banco no momento de autentica na API, o token deve ter 15 caracteres
    private String clientSecret; // token gerado de forma aleatória e armazenado em hash, o token puro deve ter 35 caracteres
    @Enumerated(EnumType.STRING)
    private SituacaoEmpresa situacao;

    // O token não deve sair do sistema se não for para apresentar ele ao respectivo cliente
    // O token será armazenado no sistema em hash, se for esquecido o token, o usuário poderá solicitar um novo token
    // Se ultrapassar o limite de tempo de contrato, a conta fica bloqueada até segundas alterações - Efetuar via scheduler
    // Empresa e os seus dados são deletados após 1 mês com o status como INATIVO - Efetuar via scheduler

    public Instituicao(NewInstituicaoDTO dto) {
        this.idMatriz = dto.idMatriz();
        this.idEndereco = dto.idEndereco();
        setCnpj(dto.cnpj());
        this.emailInstitucional = dto.emailInstitucional();
        this.telefone = dto.telefone();
        this.nomeFantasia = dto.nomeFantasia();
        this.razaoSocial = dto.razaoSocial();
        this.situacao = SituacaoEmpresa.ATIVA;
    }

    public Instituicao(NewInstituicaoMatrizDTO dto) {
        this.idMatriz = 0L;
        this.idEndereco = dto.idEndereco();
        setCnpj(dto.cnpj());
        this.emailInstitucional = dto.emailInstitucional();
        this.telefone = dto.telefone();
        this.nomeFantasia = dto.nomeFantasia();
        this.razaoSocial = dto.razaoSocial();
        this.situacao = SituacaoEmpresa.ATIVA;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj == null ? null : cnpj.replaceAll("[^0-9]", "");
    }
}