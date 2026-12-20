package tg.DocVers.Entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity(name = "doc_tags")
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"id_doc_info", "id_tag"}))
public class DocTags {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(name = "id_doc_info")
    private Long idDocInfo;
    @Column(name = "id_tag")
    private int idTag;

    public DocTags(Long idDocInfo, int idTag) {
        this.idDocInfo = idDocInfo;
        this.idTag = idTag;
    }
}
