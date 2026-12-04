package tg.DocVers.DTO;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record NewInstituicaoMatrizDTO(String nome, String cnpj, String senha, String tokenPrefix) {
    @JsonCreator
    public NewInstituicaoMatrizDTO(@JsonProperty("nome") String nome,
                             @JsonProperty("cnpj") String cnpj,
                             @JsonProperty("senha") String senha,
                             @JsonProperty("tokenPrefix") String tokenPrefix) {
        this.nome = nome;
        this.cnpj = cnpj;
        this.senha = senha;
        this.tokenPrefix = tokenPrefix;
    }

    public boolean exist() {
        return nome != null && cnpj != null && senha != null && tokenPrefix != null;
    }
}
