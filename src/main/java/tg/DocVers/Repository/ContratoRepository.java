package tg.DocVers.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tg.DocVers.Entity.Contrato;

import tg.DocVers.Entity.StatusContrato;

import java.util.Collection;
import java.util.List;

@Repository
public interface ContratoRepository extends JpaRepository<Contrato, Long> {
    List<Contrato> findByIdInstituicaoAndStatusIn(Long idInstituicao, Collection<StatusContrato> status);
}
