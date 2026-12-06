package tg.DocVers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import tg.DocVers.DTO.CredencialDTO;
import tg.DocVers.DTO.InstituicaoDTO;
import tg.DocVers.DTO.LoginDTO;
import tg.DocVers.DTO.NewInstituicaoDTO;
import tg.DocVers.DTO.NewInstituicaoMatrizDTO;
import tg.DocVers.DTO.ResetSenhaDTO;
import tg.DocVers.Entity.Instituicao;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static tg.DocVers.Security.ManagementHash.encriptarHash;
import static tg.DocVers.Security.ManagementHash.validarHash;

@ExtendWith(MockitoExtension.class)
@DisplayName("InstituicaoService")
public class InstituicaoTest {
    private static final Long ID_MATRIZ = 1L;
    private static final Long ID_POLO = 2L;
    private static final String CNPJ_MATRIZ = "12345678000199";
    private static final String CNPJ_POLO = "99999999000100";
    private static final String SENHA = "Senha@123";
    private static final String SENHA_HASH = encriptarHash(SENHA);

    @Mock
    private InstituicaoRepository instituicaoRepository;

    @InjectMocks
    private InstituicaoService instituicaoService;

    // ------------------------------------------------------------------ apoio

    private Instituicao matriz() {
        Instituicao matriz = new Instituicao();
        matriz.setId(ID_MATRIZ);
        matriz.setIdMatriz(0L);
        matriz.setNome("Matriz");
        matriz.setCnpj(CNPJ_MATRIZ);
        matriz.setSenha(SENHA_HASH);
        return matriz;
    }

    private Instituicao polo() {
        Instituicao polo = new Instituicao();
        polo.setId(ID_POLO);
        polo.setIdMatriz(ID_MATRIZ);
        polo.setNome("Polo Norte");
        polo.setCnpj(CNPJ_POLO);
        polo.setSenha(SENHA_HASH);
        return polo;
    }

    static Stream<NewInstituicaoDTO> novosPolosIncompletos() {
        return Stream.of(
                new NewInstituicaoDTO(null, "Polo", CNPJ_POLO, SENHA),
                new NewInstituicaoDTO(ID_MATRIZ, null, CNPJ_POLO, SENHA),
                new NewInstituicaoDTO(ID_MATRIZ, "Polo", null, SENHA),
                new NewInstituicaoDTO(ID_MATRIZ, "Polo", CNPJ_POLO, null)
        );
    }

    static Stream<NewInstituicaoMatrizDTO> novasMatrizesIncompletas() {
        return Stream.of(
                new NewInstituicaoMatrizDTO(null, CNPJ_MATRIZ, SENHA),
                new NewInstituicaoMatrizDTO("Matriz", null, SENHA),
                new NewInstituicaoMatrizDTO("Matriz", CNPJ_MATRIZ, null)
        );
    }

    static Stream<LoginDTO> loginsIncompletos() {
        return Stream.of(
                new LoginDTO(null, SENHA),
                new LoginDTO(CNPJ_MATRIZ, null)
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
    @DisplayName("create: nega quando já existe instituição com o CNPJ")
    void create_cnpjDuplicado() {
        NewInstituicaoDTO dto = new NewInstituicaoDTO(ID_MATRIZ, "Polo", CNPJ_POLO, SENHA);
        when(instituicaoRepository.findByCnpj(CNPJ_POLO)).thenReturn(Optional.of(polo()));

        SolicitacaoNegadaException ex = assertThrows(SolicitacaoNegadaException.class,
                () -> instituicaoService.create(dto, ID_MATRIZ));

        assertEquals("Já existe uma instituição com este CNPJ.", ex.getMessage());
        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("create: nega criar polo para uma matriz diferente da solicitante")
    void create_matrizDiferenteDaSolicitante() {
        NewInstituicaoDTO dto = new NewInstituicaoDTO(ID_MATRIZ, "Polo", CNPJ_POLO, SENHA);

        // o repository devolve Optional.empty() por padrão, então o CNPJ está livre
        assertThrows(SolicitacaoNegadaException.class, () -> instituicaoService.create(dto, 7L));

        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("create: salva o polo com a senha criptografada")
    void create_sucesso() {
        NewInstituicaoDTO dto = new NewInstituicaoDTO(ID_MATRIZ, "Polo Norte", CNPJ_POLO, SENHA);

        InstituicaoDTO resultado = instituicaoService.create(dto, ID_MATRIZ);

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        Instituicao salva = captor.getValue();

        assertEquals(ID_MATRIZ, salva.getIdMatriz());
        assertEquals("Polo Norte", salva.getNome());
        assertEquals(CNPJ_POLO, salva.getCnpj());
        assertNotEquals(SENHA, salva.getSenha(), "A senha não pode ser salva em texto puro");
        assertTrue(validarHash(SENHA, salva.getSenha()));

        assertEquals("Polo Norte", resultado.nome());
        assertEquals(CNPJ_POLO, resultado.cnpj());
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
        NewInstituicaoMatrizDTO dto = new NewInstituicaoMatrizDTO("Matriz", CNPJ_MATRIZ, SENHA);
        when(instituicaoRepository.findByCnpj(CNPJ_MATRIZ)).thenReturn(Optional.of(matriz()));

        assertThrows(SolicitacaoNegadaException.class, () -> instituicaoService.createMatriz(dto));

        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("createMatriz: salva com idMatriz 0 e senha criptografada")
    void createMatriz_sucesso() {
        NewInstituicaoMatrizDTO dto = new NewInstituicaoMatrizDTO("Matriz", CNPJ_MATRIZ, SENHA);

        InstituicaoDTO resultado = instituicaoService.createMatriz(dto);

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        Instituicao salva = captor.getValue();

        assertEquals(0L, salva.getIdMatriz());
        assertNotEquals(SENHA, salva.getSenha());
        assertTrue(validarHash(SENHA, salva.getSenha()));
        assertEquals(CNPJ_MATRIZ, resultado.cnpj());
    }

    // ------------------------------------------------------------------ login

    @Test
    @DisplayName("login: DTO nulo lança DadosInvalidos")
    void login_dtoNulo() {
        assertThrows(DadosInvalidosException.class, () -> instituicaoService.login(null));

        verifyNoInteractions(instituicaoRepository);
    }

    @ParameterizedTest(name = "login: DTO incompleto #{index} lança DadosInvalidos")
    @MethodSource("loginsIncompletos")
    void login_dtoIncompleto(LoginDTO dto) {
        assertThrows(DadosInvalidosException.class, () -> instituicaoService.login(dto));

        verifyNoInteractions(instituicaoRepository);
    }

    @Test
    @DisplayName("login: lança RegistroInexistente quando o CNPJ não existe")
    void login_cnpjInexistente() {
        when(instituicaoRepository.findByCnpj("000")).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class,
                () -> instituicaoService.login(new LoginDTO("000", SENHA)));
    }

    @Test
    @DisplayName("login: lança DadosInvalidos quando a senha está incorreta")
    void login_senhaIncorreta() {
        when(instituicaoRepository.findByCnpj(CNPJ_MATRIZ)).thenReturn(Optional.of(matriz()));

        DadosInvalidosException ex = assertThrows(DadosInvalidosException.class,
                () -> instituicaoService.login(new LoginDTO(CNPJ_MATRIZ, "SenhaErrada@1")));

        assertEquals("Senha incorreta.", ex.getMessage());
    }

    @Test
    @DisplayName("login: devolve a instituição quando CNPJ e senha estão corretos")
    void login_sucesso() {
        when(instituicaoRepository.findByCnpj(CNPJ_MATRIZ)).thenReturn(Optional.of(matriz()));

        InstituicaoDTO resultado = instituicaoService.login(new LoginDTO(CNPJ_MATRIZ, SENHA));

        assertEquals(ID_MATRIZ, resultado.id());
        assertEquals(CNPJ_MATRIZ, resultado.cnpj());
    }

    // -------------------------------------------------------------- resetSenha

    @Test
    @DisplayName("resetSenha: lança RegistroInexistente quando a instituição não existe")
    void resetSenha_instituicaoInexistente() {
        when(instituicaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RegistroInexistenteException.class,
                () -> instituicaoService.resetSenha(99L, new ResetSenhaDTO(CNPJ_MATRIZ, "Nova@123")));

        verify(instituicaoRepository, never()).save(any(Instituicao.class));
    }

    @Test
    @DisplayName("resetSenha: troca a senha quando o CNPJ confere")
    void resetSenha_cnpjConfere_trocaSenha() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz()));

        instituicaoService.resetSenha(ID_MATRIZ, new ResetSenhaDTO(CNPJ_MATRIZ, "Nova@123"));

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        assertTrue(validarHash("Nova@123", captor.getValue().getSenha()));
    }

    @Test
    @DisplayName("resetSenha: recusa quando o CNPJ não confere")
    void resetSenha_cnpjNaoConfere_lancaDadosInvalidos() {
        when(instituicaoRepository.findById(ID_MATRIZ)).thenReturn(Optional.of(matriz()));

        assertThrows(DadosInvalidosException.class,
                () -> instituicaoService.resetSenha(ID_MATRIZ, new ResetSenhaDTO("000", "Nova@123")));

        verify(instituicaoRepository, never()).save(any(Instituicao.class));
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

    @Test
    @DisplayName("authCredencial: credenciais corretas devolvem a instituição")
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
    @DisplayName("resetSecret: gera novas credenciais, salva o secret em hash e devolve o secret puro")
    void resetSecret_sucesso() {
        when(instituicaoRepository.findById(ID_POLO)).thenReturn(Optional.of(polo()));

        // gerarToken é estático e aleatório: mockStatic irá controlar o que ele devolve.
        // As duas chamadas seguidas retornam, em ordem, o clientId e o clientSecret.
        try (MockedStatic<TokenGenerator> gerador = mockStatic(TokenGenerator.class)) {
            gerador.when(() -> TokenGenerator.gerarToken(anyInt()))
                    .thenReturn("clientId-15-chr", "clientSecret-com-35-caracteres-aleatorios");

            CredencialDTO credencial = instituicaoService.resetSecret(ID_POLO);

            assertEquals("clientId-15-chr", credencial.clientId());
            assertEquals("clientSecret-com-35-caracteres-aleatorios", credencial.clientSecret());
            gerador.verify(() -> TokenGenerator.gerarToken(anyInt()), times(2));
        }

        ArgumentCaptor<Instituicao> captor = ArgumentCaptor.forClass(Instituicao.class);
        verify(instituicaoRepository).save(captor.capture());
        Instituicao salva = captor.getValue();

        assertEquals("clientId-15-chr", salva.getClientId());
        assertNotEquals("clientSecret-com-35-caracteres-aleatorios", salva.getClientSecret(),
                "O secret não pode ser salvo em texto puro");
        assertTrue(validarHash("clientSecret-com-35-caracteres-aleatorios", salva.getClientSecret()));
    }
}
