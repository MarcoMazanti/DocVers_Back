package tg.DocVers.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tg.DocVers.Entity.Contrato;

@Repository
public interface ContratoRepository extends JpaRepository<Contrato, Long> {
}
