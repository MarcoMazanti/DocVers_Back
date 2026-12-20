package tg.DocVers.Entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Immutable
@Entity
@Table(name = "contrato")
public class Contrato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private UUID codigoPublico = UUID.randomUUID();
    private Long idInstituicao; // sempre a MATRIZ
    private Long idPlano; // catálogo (Essencial, Profissional, Rede)
    @Enumerated(EnumType.STRING)
    private StatusContrato status; // PENDENTE_PAGAMENTO, ATIVO, VENCIDO, CANCELADO, ENCERRADO
    @Enumerated(EnumType.STRING)
    private CicloCobranca ciclo;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private boolean renovacaoAutomatica;
    private BigDecimal valorBase;
    private BigDecimal valorPoloAdicional;
    private int polosAdicionais;
    private int limitePolos;
    private long limiteArmazenamentoGb;
    private long limiteChamadasApiMes;
    private LocalDateTime criadoEm;
    private LocalDateTime canceladoEm;
    private String motivoCancelamento;

    public Contrato(UUID codigoPublico, Long idInstituicao, Long idPlano, CicloCobranca ciclo, LocalDate dataFim, BigDecimal valorBase, BigDecimal valorPoloAdicional, int limitePolos, long limiteArmazenamentoGb, long limiteChamadasApiMes) {
        this.codigoPublico = codigoPublico;
        this.idInstituicao = idInstituicao;
        this.idPlano = idPlano;
        status = StatusContrato.PENDENTE_PAGAMENTO;
        this.ciclo = ciclo;
        dataInicio = LocalDate.now();
        this.dataFim = dataFim;
        renovacaoAutomatica = false;
        this.valorBase = valorBase;
        this.valorPoloAdicional = valorPoloAdicional;
        polosAdicionais = 0;
        this.limitePolos = limitePolos;
        this.limiteArmazenamentoGb = limiteArmazenamentoGb;
        this.limiteChamadasApiMes = limiteChamadasApiMes;
        criadoEm = LocalDateTime.now();
        canceladoEm = null;
        motivoCancelamento = null;
    }
}