package tg.DocVers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.DTO.CredencialDTO;
import tg.DocVers.DTO.InstituicaoDTO;
import tg.DocVers.DTO.NewInstituicaoDTO;
import tg.DocVers.DTO.NewInstituicaoMatrizDTO;
import tg.DocVers.Entity.Instituicao;
import tg.DocVers.Entity.SituacaoEmpresa;
import tg.DocVers.Exception.DadosInvalidosException;
import tg.DocVers.Exception.RegistroInexistenteException;
import tg.DocVers.Exception.SolicitacaoNegadaException;
import tg.DocVers.Repository.InstituicaoRepository;
import tg.DocVers.Security.TokenGenerator;
import tg.DocVers.Service.InstituicaoService;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static tg.DocVers.Security.ManagementHash.encriptarHash;
import static tg.DocVers.Security.ManagementHash.validarHash;

@ExtendWith(MockitoExtension.class)
@DisplayName("InstituicaoService")
public class InstituicaoTest {
    private static final Long ID_MATRIZ = 1L;
    private static final Long ID_POLO = 2L;
    private static final Long ID_ENDERECO = 10L;
    private static final String CNPJ_MATRIZ = "12345678000199";
    private static final String CNPJ_POLO = "99999999000100";
    private static final String CNPJ_POLO_FORMATADO = "99.999.999/0001-00";
    private static final String EMAIL = "contato@instituicao.com.br";
    private static final String TELEFONE = "11999999999";

    @Mock
    private InstituicaoRepository instituicaoRepository;

    @InjectMocks
    private InstituicaoService instituicaoService;

    // ------------------------------------------------------------------ apoio

    private Instituicao matriz() {
        Instituicao matriz = new Instituicao();
        matriz.setId(ID_MATRIZ);
        matriz.setIdMatriz(0L);
        matriz.setNomeFantasia("Matriz");
        matriz.setRazaoSocial("Matriz LTDA");
        matriz.setCnpj(CNPJ_MATRIZ);
        matriz.setEmailInstitucional(EMAIL);
        matriz.setSituacao(SituacaoEmpresa.ATIVA);
        return matriz;
    }

    private Instituicao polo() {
        Instituicao polo = new Instituicao();
        polo.setId(ID_POLO);
        polo.setIdMatriz(ID_MATRIZ);
        polo.setNomeFantasia("Polo Norte");
        polo.setRazaoSocial("Polo Norte LTDA");
        polo.setCnpj(CNPJ_POLO);
        polo.setEmailInstitucional(EMAIL);
        polo.setSituacao(SituacaoEmpresa.ATIVA);
        return polo;
    }

    private NewInstituicaoDTO novoPoloDto(String cnpj) {
        return new NewInstituicaoDTO(ID_MATRIZ, ID_ENDERECO, cnpj, EMAIL, TELEFONE, "Polo Norte", "Polo Norte LTDA");
    }

    private NewInstituicaoMatrizDTO novaMatrizDto(String cnpj) {
        return new NewInstituicaoMatrizDTO(ID_ENDERECO, cnpj, EMAIL, TELEFONE, "Matriz", "Matriz LTDA");
    }

    static Stream<NewInstituicaoDTO> novosPolosIncompletos() {
        return Stream.of(
                new NewInstituicaoDTO(null, ID_ENDERECO, CNPJ_POLO, EMAIL, TELEFONE, "Polo", "Polo LTDA"),
                new NewInstituicaoDTO(ID_MATRIZ, ID_ENDERECO, null, EMAIL, TELEFONE, "Polo", "Polo LTDA"),
                new NewInstituicaoDTO(ID_MATRIZ, ID_ENDERECO, "  ", EMAIL, TELEFONE, "Polo", "Polo LTDA"),
                new NewInstituicaoDTO(ID_MATRIZ, ID_ENDERECO, CNPJ_POLO, null, TELEFONE, "Polo", "Polo LTDA"),
                new NewInstituicaoDTO(ID_MATRIZ, ID_ENDERECO, CNPJ_POLO, EMAIL, TELEFONE, null, "Polo LTDA"),
                new NewInstituicaoDTO(ID_MATRIZ, ID_ENDERECO, CNPJ_POLO, EMAIL, TELEFONE, "Polo", null)
        );
    }

    static Stream<NewInstituicaoMatrizDTO> novasMatrizesIncompletas() {
        return Stream.of(
                new NewInstituicaoMatrizDTO(ID_ENDERECO, null, EMAIL, TELEFONE, "Matriz", "Matriz LTDA"),
                new NewInstituicaoMatrizDTO(ID_ENDERECO, "  ", EMAIL, TELEFONE, "Matriz", "Matriz LTDA"),
                new NewInstituicaoMatrizDTO(ID_ENDERECO, CNPJ_MATRIZ, null, TELEFONE, "Matriz", "Matriz LTDA"),
                new NewInstituicaoMatrizDTO(ID_ENDERECO, CNPJ_MATRIZ, EMAIL, TELEFONE, null, "Matriz LTDA"),
                new NewInstituicaoMatrizDTO(ID_ENDERECO, CNPJ_MATRIZ, EMAIL, TELEFONE, "Matriz", null)
        );
    }

    // ------------------------------------------------------------ getPoloInstituicao

    @Test
    @DisplayName("getPoloInstituicao: retorna o polo quando quem pede é a sua matriz")
    void getPoloInstituicao_retornaPoloDaMatriz() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));

        InstituicaoDTO resultado = instituicaoService.getPoloInstituicao(ID_POLO, ID_MATRIZ);

        assertEquals(ID_POLO, resultado.id());
        assertEquals(ID_MATRIZ, resultado.idMatriz());
        assertEquals("Polo Norte", resultado.nomeFantasia());
        assertEquals("Polo Norte LTDA", resultado.razaoSocial());
        assertEquals(CNPJ_POLO, resultado.cnpj());
        verify(instituicaoRepository).findById(ID_POLO);
    }

    @Test
    @DisplayName("getPoloInstituicao: lança RegistroInexistente quando o polo não existe")
    void getPoloInstituicao_poloInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        RegistroInexistenteException ex = assertThrows(RegistroInexistenteException.class,
                () -> instituicaoService.getPoloInstituicao(99L, ID_MATRIZ));

        assertEquals("Empresa não encontrada.", ex.getMessage());
    }

    @Test
    @DisplayName("getPoloInstituicao: nega quando quem pede não é a matriz do polo")
    void getPoloInstituicao_solicitanteNaoEhAMatriz() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));

        assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.getPoloInstituicao(ID_POLO, 55L));
    }

    // ------------------------------------------------------------------ create

    @Test
    @DisplayName("create: DTO nulo lança DadosInvalidos")
    void create_dtoNulo() {
        assertThrows(DadosInvalidosException.class, () -> instituicaoService.create(null, ID_MATRIZ));

        verifyNoInteractions(instituicaoRepository);
    }

    @ParameterizedTest(name = "create: DTO incompleto #{index} lança DadosInvalidos")
    @MethodSource("novosPolosIncompletos")
    void create_dtoIncompleto(NewInstituicaoDTO dto) {
        assertThrows(DadosInvalidosException.class, () -> instituicaoService.create(dto, ID_MATRIZ));

        verifyNoInteractions(instituicaoRepository);
    }

    @Test
    @DisplayName("create: nega criar polo para uma matriz diferente da solicitante, sem consultar o banco")
    void create_matrizDiferenteDaSolicitante() {
        assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.create(novoPoloDto(CNPJ_POLO), 7L));

        verifyNoInteractions(instituicaoRepository);
    }

    @Test
    @DisplayName("create: nega quando já existe instituição com o CNPJ")
    void create_cnpjDuplicado() {
        when(instituicaoRepository.findByCnpj(CNPJ_POLO)).thenReturn(Optional.of(polo()));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.create(novoPoloDto(CNPJ_POLO), ID_MATRIZ));

        assertEquals("Já existe uma instituição com este CNPJ.", ex.getMessage());
        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("create: CNPJ formatado é normalizado antes de procurar duplicidade")
    void create_cnpjFormatadoDuplicado() {
        when(instituicaoRepository.findByCnpj(CNPJ_POLO)).thenReturn(Optional.of(polo()));

        assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.create(novoPoloDto(CNPJ_POLO_FORMATADO), ID_MATRIZ));

        verify(instituicaoRepository).findByCnpj(CNPJ_POLO);
        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("create: salva o polo com os dados informados, CNPJ só com dígitos e situação ATIVA")
    void create_sucesso() {
        InstituicaoDTO resultado = instituicaoService.create(novoPoloDto(CNPJ_POLO_FORMATADO), ID_MATRIZ);

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        Instituicao salva = captor.getValue();

        assertEquals(ID_MATRIZ, salva.getIdMatriz());
        assertEquals(ID_ENDERECO, salva.getIdEndereco());
        assertEquals(CNPJ_POLO, salva.getCnpj());
        assertEquals(EMAIL, salva.getEmailInstitucional());
        assertEquals(TELEFONE, salva.getTelefone());
        assertEquals("Polo Norte", salva.getNomeFantasia());
        assertEquals("Polo Norte LTDA", salva.getRazaoSocial());
        assertEquals(SituacaoEmpresa.ATIVA, salva.getSituacao());

        assertEquals("Polo Norte", resultado.nomeFantasia());
        assertEquals("Polo Norte LTDA", resultado.razaoSocial());
        assertEquals(CNPJ_POLO, resultado.cnpj());
        assertEquals(SituacaoEmpresa.ATIVA, resultado.situacao());
    }

    // ------------------------------------------------------------ createMatriz

    @Test
    @DisplayName("createMatriz: DTO nulo lança DadosInvalidos")
    void createMatriz_dtoNulo() {
        assertThrows(DadosInvalidosException.class, () -> instituicaoService.createMatriz(null));

        verifyNoInteractions(instituicaoRepository);
    }

    @ParameterizedTest(name = "createMatriz: DTO incompleto #{index} lança DadosInvalidos")
    @MethodSource("novasMatrizesIncompletas")
    void createMatriz_dtoIncompleto(NewInstituicaoMatrizDTO dto) {
        assertThrows(DadosInvalidosException.class, () -> instituicaoService.createMatriz(dto));

        verifyNoInteractions(instituicaoRepository);
    }

    @Test
    @DisplayName("createMatriz: nega quando já existe instituição com o CNPJ")
    void createMatriz_cnpjDuplicado() {
        when(instituicaoRepository.findByCnpj(CNPJ_MATRIZ)).thenReturn(Optional.of(matriz()));

        assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.createMatriz(novaMatrizDto(CNPJ_MATRIZ)));

        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("createMatriz: salva com idMatriz 0, CNPJ só com dígitos e situação ATIVA")
    void createMatriz_sucesso() {
        InstituicaoDTO resultado = instituicaoService.createMatriz(novaMatrizDto("12.345.678/0001-99"));

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        Instituicao salva = captor.getValue();

        assertEquals(0L, salva.getIdMatriz());
        assertEquals(ID_ENDERECO, salva.getIdEndereco());
        assertEquals(CNPJ_MATRIZ, salva.getCnpj());
        assertEquals(EMAIL, salva.getEmailInstitucional());
        assertEquals("Matriz", salva.getNomeFantasia());
        assertEquals("Matriz LTDA", salva.getRazaoSocial());
        assertEquals(SituacaoEmpresa.ATIVA, salva.getSituacao());

        assertEquals(CNPJ_MATRIZ, resultado.cnpj());
        assertEquals(0L, resultado.idMatriz());
    }

    // ---------------------------------------------------------- authCredencial

    @Test
    @DisplayName("authCredencial: clientId inexistente lança DadosInvalidos")
    void authCredencial_clientIdInexistente() {
        when(instituicaoRepository.findByClientId("naoExiste")).thenReturn(Optional.empty());

        assertThrows(DadosInvalidosException.class,
                () -> instituicaoService.authCredencial("naoExiste", "qualquer"));
    }

    @Test
    @DisplayName("authCredencial: clientSecret incorreto nega a solicitação")
    void authCredencial_secretIncorreto() {
        Instituicao instituicao = polo();
        instituicao.setClientId("idDoPolo");
        instituicao.setClientSecret(encriptarHash("segredoCorreto"));
        when(instituicaoRepository.findByClientId("idDoPolo")).thenReturn(Optional.of(instituicao));

        assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.authCredencial("idDoPolo", "segredoErrado"));
    }

    @ParameterizedTest(name = "authCredencial: situação {0} nega o acesso")
    @EnumSource(value = SituacaoEmpresa.class, mode = EnumSource.Mode.EXCLUDE, names = "ATIVA")
    void authCredencial_situacaoNaoAtiva(SituacaoEmpresa situacao) {
        Instituicao instituicao = polo();
        instituicao.setClientId("idDoPolo");
        instituicao.setClientSecret(encriptarHash("segredoCorreto"));
        instituicao.setSituacao(situacao);
        when(instituicaoRepository.findByClientId("idDoPolo")).thenReturn(Optional.of(instituicao));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.authCredencial("idDoPolo", "segredoCorreto"));

        assertEquals("Instituição sem acesso ativo.", ex.getMessage());
    }

    @Test
    @DisplayName("authCredencial: situação nula nega o acesso")
    void authCredencial_situacaoNula() {
        Instituicao instituicao = polo();
        instituicao.setClientId("idDoPolo");
        instituicao.setClientSecret(encriptarHash("segredoCorreto"));
        instituicao.setSituacao(null);
        when(instituicaoRepository.findByClientId("idDoPolo")).thenReturn(Optional.of(instituicao));

        assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.authCredencial("idDoPolo", "segredoCorreto"));
    }

    @Test
    @DisplayName("authCredencial: credenciais corretas e conta ativa devolvem a instituição")
    void authCredencial_sucesso() {
        Instituicao instituicao = polo();
        instituicao.setClientId("idDoPolo");
        instituicao.setClientSecret(encriptarHash("segredoCorreto"));
        when(instituicaoRepository.findByClientId("idDoPolo")).thenReturn(Optional.of(instituicao));

        InstituicaoDTO resultado = instituicaoService.authCredencial("idDoPolo", "segredoCorreto");

        assertEquals(ID_POLO, resultado.id());
        assertEquals("idDoPolo", resultado.clientId());
        verify(instituicaoRepository, times(1)).findByClientId("idDoPolo");
    }

    // ------------------------------------------------------------- resetSecret

    @Test
    @DisplayName("resetSecret: lança RegistroInexistente quando a instituição não existe")
    void resetSecret_instituicaoInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class, () -> instituicaoService.resetSecret(99L));

        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("resetSecret: pede token de 15 caracteres para o clientId e de 35 para o secret, e salva o secret em hash")
    void resetSecret_sucesso() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));

        try (MockedStatic<TokenGenerator> gerador = mockStatic(TokenGenerator.class)) {
            gerador.when(() -> TokenGenerator.gerarToken(15)).thenReturn("clientId-15-chr");
            gerador.when(() -> TokenGenerator.gerarToken(35)).thenReturn("clientSecret-com-35-caracteres-aleatorios");

            CredencialDTO credencial = instituicaoService.resetSecret(ID_POLO);

            assertEquals("clientId-15-chr", credencial.clientId());
            assertEquals("clientSecret-com-35-caracteres-aleatorios", credencial.clientSecret());
            gerador.verify(() -> TokenGenerator.gerarToken(15), times(1));
            gerador.verify(() -> TokenGenerator.gerarToken(35), times(1));
        }

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        Instituicao salva = captor.getValue();

        assertEquals("clientId-15-chr", salva.getClientId());
        assertNotEquals("clientSecret-com-35-caracteres-aleatorios", salva.getClientSecret(),
                "O secret não pode ser salvo em texto puro");
        assertTrue(validarHash("clientSecret-com-35-caracteres-aleatorios", salva.getClientSecret()));
    }

    // Sem mock do gerador: garante que o tamanho nunca varia (antes era sorteado com nextInt)
    @RepeatedTest(30)
    @DisplayName("resetSecret: credenciais reais sempre saem com 15 e 35 caracteres")
    void resetSecret_tamanhosFixos() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));

        CredencialDTO credencial = instituicaoService.resetSecret(ID_POLO);

        assertEquals(15, credencial.clientId().length());
        assertEquals(35, credencial.clientSecret().length());
    }
}