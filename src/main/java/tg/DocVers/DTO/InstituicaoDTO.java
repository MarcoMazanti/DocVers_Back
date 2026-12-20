package tg.DocVers.DTO;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.SituacaoEmpresa;

public record InstituicaoDTO(Long id, Long idMatriz, String nomeFantasia, String razaoSocial, String cnpj, String clientId, SituacaoEmpresa situacao) {
    @JsonCreator
    public InstituicaoDTO(@JsonProperty("id") Long id,
                          @JsonProperty("idMatriz") Long idMatriz,
                          @JsonProperty("nomeFantasia") String nomeFantasia,
                          @JsonProperty("razaoSocial") String razaoSocial,
                          @JsonProperty("cnpj") String cnpj,
                          @JsonProperty("clientId") String clientId,
                          @JsonProperty("situacao") SituacaoEmpresa situacao) {
        this.id = id;
        this.idMatriz = idMatriz;
        this.nomeFantasia = nomeFantasia;
        this.razaoSocial = razaoSocial;
        this.cnpj = cnpj;
        this.clientId = clientId;
        this.situacao = situacao;
    }

    public InstituicaoDTO(Instituicao instituicao) {
        this(
                instituicao.getId(),
                instituicao.getIdMatriz(),
                instituicao.getNomeFantasia(),
                instituicao.getRazaoSocial(),
                instituicao.getCnpj(),
                instituicao.getClientId(),
                instituicao.getSituacao());
    }
}