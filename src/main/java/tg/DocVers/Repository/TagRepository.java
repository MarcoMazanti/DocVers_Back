package tg.DocVers.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tg.DocVers.Entity.Tags;

import java.util.List;

@Repository
public interface TagRepository extends JpaRepository<Tags, Integer> {
    @Query(value = "SELECT t.* FROM tags t " +
            "WHERE t.id_instituicao = :idInstituicao " +
            "OR t.id_instituicao = (SELECT i.id_matriz FROM instituicao i WHERE i.id = :idInstituicao)" +
            "ORDER BY t.tag",
            nativeQuery = true)
    List<Tags> findAllByIdInstituicao(@Param("idInstituicao") Long idInstituicao);

    @Query(value = "SELECT t.tag FROM doc_info di " +
            "INNER JOIN doc_tags dt ON dt.id_doc_info = di.id " +
            "INNER JOIN tags t ON t.id = dt.id_tag " +
            "WHERE di.id = :idDocInfo " +
            "AND (t.id_instituicao = :idInstituicao " +
            "OR t.id_instituicao = (SELECT i.id_matriz FROM instituicao i WHERE i.id = :idInstituicao))" +
            "ORDER BY t.tag",
            nativeQuery = true)
    List<String> findTagsByIdDocInfoAndIdInstituicao(
            @Param("idDocInfo") Long idDocInfo,
            @Param("idInstituicao") Long idInstituicao);

    interface DocInfoTagRow {
        Long getIdDocInfo();
        String getTag();
    }

    @Query(value = "SELECT dt.id_doc_info AS idDocInfo, t.tag AS tag FROM doc_tags dt " +
            "INNER JOIN tags t ON t.id = dt.id_tag " +
            "WHERE dt.id_doc_info IN (:ids) " +
            "AND (t.id_instituicao = :idInstituicao " +
            "OR t.id_instituicao = (SELECT i.id_matriz FROM instituicao i WHERE i.id = :idInstituicao)) " +
            "ORDER BY t.tag", nativeQuery = true)
    List<DocInfoTagRow> findTagsByDocInfoIdsAndIdInstituicao(@Param("ids") List<Long> ids,
                                                              @Param("idInstituicao") Long idInstituicao);
}
