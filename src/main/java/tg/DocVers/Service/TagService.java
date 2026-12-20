package tg.DocVers.Service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tg.DocVers.Entity.DocInfo;
import tg.DocVers.Entity.DocTags;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.Tags;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.DocInfoRepository;
import tg.DocVers.Repository.DocTagsRepository;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Repository.TagRepository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class TagService {
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private InstituicaoRepository instituicaoRepository;
    @Autowired
    private DocInfoRepository docInfoRepository;
    @Autowired
    private DocTagsRepository docTagsRepository;

    public Tags getById(int id, Long idInstituicao) {
        List<Tags> listTags = getAllByInstituicao(idInstituicao);

        return listTags.stream().filter(t -> t.getId() == id).findFirst().orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado a Tag com este ID."));
    }

    public List<Tags> getAllByInstituicao(Long idInstituicao) {
        return tagRepository.findAllByIdInstituicao(idInstituicao);
    }

    public void attributeTagsToDocInfo(int id, Long idDocInfo, Long idInstituicao) {
        Tags tag = getById(id, idInstituicao);

        if (!Boolean.TRUE.equals(docInfoRepository.canInstituicaoManipulateTagsOfThisDocInfo(idDocInfo, idInstituicao))) throw new SolicitacaoNegadaException("Não pode atribuir uma tag a uma documentação alheia.");

        DocTags docTags = new DocTags(idDocInfo, tag.getId());
        docTagsRepository.save(docTags);
    }

    public void removeTagsOfDocInfo(int id, Long idDocInfo, Long idInstituicao) {
        Tags tag = getById(id, idInstituicao);

        if (!Boolean.TRUE.equals(docInfoRepository.canInstituicaoManipulateTagsOfThisDocInfo(idDocInfo, idInstituicao))) throw new SolicitacaoNegadaException("Não pode remover uma tag a uma documentação alheia.");

        DocTags docTags = docTagsRepository.getByIdDocInfoAndIdTag(idDocInfo, tag.getId());
        if (docTags == null) throw new RegistroInexistenteException("Não foi encontrado esta relação de Tag com DocInfo");

        docTagsRepository.delete(docTags);
    }

    public Tags create(Tags tag, Long idInstituicao) {
        tag.setIdInstituicao(idInstituicao);
        Instituicao instituicao = instituicaoRepository.findById(tag.getIdInstituicao()).orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado a Instituição com este ID."));
        if (!Objects.equals(instituicao.getIdMatriz(), 0L)) throw new SolicitacaoNegadaException("A Instituição não é uma matriz.");

        return tagRepository.save(tag);
    }

    public Tags update(String tag, int id, Long idInstituicao) {
        Tags tagExistente = validarEhObterTag(id, idInstituicao);

        tagExistente.setTag(tag);
        return tagRepository.save(tagExistente);
    }

    public void delete(int id, Long idInstituicao) {
        Tags tag = validarEhObterTag(id, idInstituicao);

        tagRepository.delete(tag);
    }

    private Tags validarEhObterTag(int id, Long idInstituicao) {
        Instituicao instituicao = instituicaoRepository.findById(idInstituicao).orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado a Instituição com este ID."));
        if (!Objects.equals(instituicao.getIdMatriz(), 0L)) throw new SolicitacaoNegadaException("A Instituição não é uma matriz.");

        Tags tag = tagRepository.findById(id).orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado a Tag com este ID."));
        if (!Objects.equals(tag.getIdInstituicao(), instituicao.getId())) throw new SolicitacaoNegadaException("A Tag não pertence a esta Instituição.");

        return tag;
    }

    public List<String> getTagsOfDocInfo(Long idDocInfo, Long idInstituicao) {
        Instituicao instituicao = instituicaoRepository.findById(idInstituicao)
                .orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado a Instituição com este ID."));

        DocInfo docInfo = docInfoRepository.findById(idDocInfo)
                .orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado o DocInfo com este ID."));

        Instituicao instituicaoDoc = instituicaoRepository.findById(docInfo.getIdInstituicao())
                .orElseThrow(() -> new RegistroInexistenteException("Não foi encontrado a Instituição do DocInfo com este ID."));

        if (!podeAcessar(docInfo, instituicaoDoc, instituicao))
            throw new SolicitacaoNegadaException("O DocInfo não pertence a esta Instituição.");

        return tagRepository.findTagsByIdDocInfoAndIdInstituicao(idDocInfo, idInstituicao);
    }

    public Map<Long, List<String>> getTagsOfDocInfos(List<Long> idsDocInfo, Long idInstituicao) {
        if (idsDocInfo.isEmpty()) return Map.of();
        return tagRepository.findTagsByDocInfoIdsAndIdInstituicao(idsDocInfo, idInstituicao).stream()
                .collect(Collectors.groupingBy(TagRepository.DocInfoTagRow::getIdDocInfo,
                        Collectors.mapping(TagRepository.DocInfoTagRow::getTag, Collectors.toList())));
    }

    private boolean podeAcessar(DocInfo docInfo, Instituicao instituicaoDoc, Instituicao solicitante) {
        boolean ehDono = Objects.equals(docInfo.getIdInstituicao(), solicitante.getId());
        boolean ehMatrizDoDono = Objects.equals(instituicaoDoc.getIdMatriz(), solicitante.getId());
        boolean ehPoloIrmao = docInfo.isPublicoInstituicao()
                && instituicaoDoc.getIdMatriz() != null
                && instituicaoDoc.getIdMatriz() != 0L
                && Objects.equals(instituicaoDoc.getIdMatriz(), solicitante.getIdMatriz());

        return ehDono || ehMatrizDoDono || ehPoloIrmao;
    }
}
