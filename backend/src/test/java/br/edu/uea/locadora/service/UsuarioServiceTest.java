package br.edu.uea.locadora.service;

import br.edu.uea.locadora.dto.UsuarioAtualizacaoRequestDTO;
import br.edu.uea.locadora.dto.UsuarioRequestDTO;
import br.edu.uea.locadora.dto.UsuarioResponseDTO;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PermissaoRepository permissaoRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    private UsuarioRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        requestDTO = new UsuarioRequestDTO(
                "Carlos Silva",
                "carlos@locadora.uea.edu.br",
                "senha123",
                List.of("ROLE_ADMIN")
        );
    }

    @Test
    @DisplayName("Deve cadastrar usuário com sucesso quando e-mail for único")
    void deveCadastrarUsuarioComSucesso() {
        when(usuarioRepository.existsByEmail("carlos@locadora.uea.edu.br")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("$2a$10$encodedHash");
        when(permissaoRepository.findByNome("ROLE_ADMIN")).thenReturn(Optional.of(new Permissao(1L, "ROLE_ADMIN")));

        Usuario usuarioSalvo = new Usuario(
                "Carlos Silva",
                "carlos@locadora.uea.edu.br",
                "$2a$10$encodedHash",
                Set.of(new Permissao(1L, "ROLE_ADMIN"))
        );
        usuarioSalvo.setCodigo(1L);

        when(usuarioRepository.save(any(Usuario.class))).thenReturn(usuarioSalvo);

        UsuarioResponseDTO response = usuarioService.cadastrar(requestDTO);

        assertNotNull(response);
        assertEquals(1L, response.codigo());
        assertEquals("carlos@locadora.uea.edu.br", response.email());
        assertEquals(List.of("ROLE_ADMIN"), response.permissoes());
        verify(passwordEncoder).encode("senha123");
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Deve lançar RegraDeNegocioException ao tentar cadastrar usuário com e-mail duplicado")
    void deveLancarExcecaoParaEmailDuplicado() {
        when(usuarioRepository.existsByEmail("carlos@locadora.uea.edu.br")).thenReturn(true);

        RegraDeNegocioException exception = assertThrows(
                RegraDeNegocioException.class,
                () -> usuarioService.cadastrar(requestDTO)
        );

        assertEquals("Já existe um usuário cadastrado com o e-mail: carlos@locadora.uea.edu.br", exception.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Deve lançar RecursoNaoEncontradoException ao buscar por código inexistente")
    void deveLancarExcecaoAoBuscarCodigoInexistente() {
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> usuarioService.buscarPorCodigo(999L)
        );
    }

    @Test
    @DisplayName("Deve lançar RegraDeNegocioException ao atualizar com e-mail já usado por outro usuário")
    void deveLancarExcecaoAoAtualizarComEmailDeOutroUsuario() {
        Usuario usuarioExistente = new Usuario("Carlos Silva", "carlos@locadora.uea.edu.br", "hash", Set.of());
        usuarioExistente.setCodigo(1L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(usuarioRepository.existsByEmailAndCodigoNot("carlos@locadora.uea.edu.br", 1L)).thenReturn(true);

        UsuarioAtualizacaoRequestDTO updateDto = new UsuarioAtualizacaoRequestDTO(
                "Carlos Silva",
                "carlos@locadora.uea.edu.br",
                null,
                List.of("ROLE_ADMIN")
        );

        assertThrows(
                RegraDeNegocioException.class,
                () -> usuarioService.atualizar(1L, updateDto)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Deve atualizar usuário mantendo a senha atual quando senha for nula ou em branco")
    void deveAtualizarUsuarioSemAlterarSenhaQuandoVazia() {
        Usuario usuarioExistente = new Usuario("Carlos Silva", "carlos@locadora.uea.edu.br", "$2a$10$hashAtual", Set.of());
        usuarioExistente.setCodigo(1L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(usuarioRepository.existsByEmailAndCodigoNot("carlos.novo@locadora.uea.edu.br", 1L)).thenReturn(false);
        when(permissaoRepository.findByNome("ROLE_ATENDENTE")).thenReturn(Optional.of(new Permissao(2L, "ROLE_ATENDENTE")));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioAtualizacaoRequestDTO updateDto = new UsuarioAtualizacaoRequestDTO(
                "Carlos Atualizado",
                "carlos.novo@locadora.uea.edu.br",
                "",
                List.of("ROLE_ATENDENTE")
        );

        UsuarioResponseDTO response = usuarioService.atualizar(1L, updateDto);

        assertEquals("Carlos Atualizado", response.nome());
        assertEquals("carlos.novo@locadora.uea.edu.br", response.email());
        assertEquals("$2a$10$hashAtual", usuarioExistente.getSenha());
        assertEquals(List.of("ROLE_ATENDENTE"), response.permissoes());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("Deve recodificar senha na atualização quando nova senha válida for informada")
    void deveAtualizarUsuarioAlterandoSenhaQuandoPreenchida() {
        Usuario usuarioExistente = new Usuario("Carlos Silva", "carlos@locadora.uea.edu.br", "$2a$10$hashAtual", Set.of());
        usuarioExistente.setCodigo(1L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioExistente));
        when(usuarioRepository.existsByEmailAndCodigoNot("carlos@locadora.uea.edu.br", 1L)).thenReturn(false);
        when(passwordEncoder.encode("novaSenha6")).thenReturn("$2a$10$novoHash");
        when(permissaoRepository.findByNome("ROLE_ADMIN")).thenReturn(Optional.of(new Permissao(1L, "ROLE_ADMIN")));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioAtualizacaoRequestDTO updateDto = new UsuarioAtualizacaoRequestDTO(
                "Carlos Silva",
                "carlos@locadora.uea.edu.br",
                "novaSenha6",
                List.of("ROLE_ADMIN")
        );

        usuarioService.atualizar(1L, updateDto);

        assertEquals("$2a$10$novoHash", usuarioExistente.getSenha());
        verify(passwordEncoder).encode("novaSenha6");
    }
}
