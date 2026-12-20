package tg.DocVers.DTO;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record NewInstituicaoDTO(Long idMatriz, Long idEndereco, String cnpj, String emailInstitucional,
                                String telefone, String nomeFantasia, String razaoSocial) {
    @JsonCreator
    public NewInstituicaoDTO(@JsonProperty("idMatriz") Long idMatriz,
                             @JsonProperty("idEndereco") Long idEndereco,
                             @JsonProperty("cnpj") String cnpj,
                             @JsonProperty("emailInstitucional") String emailInstitucional,
                             @JsonProperty("telefone") String telefone,
                             @JsonProperty("nomeFantasia") String nomeFantasia,
                             @JsonProperty("razaoSocial") String razaoSocial) {
        this.idMatriz = idMatriz;
        this.idEndereco = idEndereco;
        this.cnpj = cnpj;
        this.emailInstitucional = emailInstitucional;
        this.telefone = telefone;
        this.nomeFantasia = nomeFantasia;
        this.razaoSocial = razaoSocial;
    }

    public boolean exist() {
        return idMatriz != null && cnpj != null && !cnpj.isBlank()
                && emailInstitucional != null && !emailInstitucional.isBlank()
                && nomeFantasia != null && !nomeFantasia.isBlank()
                && razaoSocial != null && !razaoSocial.isBlank();
    }
}