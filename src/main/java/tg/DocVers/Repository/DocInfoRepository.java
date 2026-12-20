package tg.DocVers.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tg.DocVers.Entity.DocInfo;

import java.util.List;

@Repository
public interface DocInfoRepository extends JpaRepository<DocInfo, Long> {
    @Query(value = "SELECT di.* FROM doc_info di " +
            "WHERE di.id_instituicao = :idInstituicao " +
            "OR di.id_matriz = :idInstituicao " +
            "OR (di.publico_instituicao = true AND di.id_matriz <> 0 " +
            "AND di.id_matriz = (SELECT i.id_matriz FROM instituicao i WHERE i.id = :idInstituicao))", nativeQuery = true)
    List<DocInfo> findAllByIdInstituicao(
            @Param("idInstituicao") Long idInstituicao
    );

    @Query(value = "SELECT " +
            "   CASE" +
            "       WHEN (di.idInstituicao = :idInstituicao OR di.idMatriz = :idInstituicao) THEN true" +
            "       ELSE false" +
            "   END " +
            "FROM doc_info di " +
            "WHERE di.id = :idDocInfo")
    Boolean canInstituicaoManipulateTagsOfThisDocInfo(
            @Param("idDocInfo") Long idDocInfo,
            @Param("idInstituicao") Long idInstituicao);
}
