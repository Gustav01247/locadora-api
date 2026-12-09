package br.edu.uea.locadora.service;

import br.edu.uea.locadora.dto.PageResponse;
import br.edu.uea.locadora.dto.UsuarioAtualizacaoRequestDTO;
import br.edu.uea.locadora.dto.UsuarioRequestDTO;
import br.edu.uea.locadora.dto.UsuarioResponseDTO;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PermissaoRepository permissaoRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PermissaoRepository permissaoRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.permissaoRepository = permissaoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UsuarioResponseDTO cadastrar(UsuarioRequestDTO dto) {
        if (usuarioRepository.existsByEmail(dto.email())) {
            throw new RegraDeNegocioException("Já existe um usuário cadastrado com o e-mail: " + dto.email());
        }

        Set<Permissao> permissoes = resolverPermissoes(dto.permissoes());
        String senhaCodificada = passwordEncoder.encode(dto.senha());

        Usuario usuario = new Usuario(dto.nome(), dto.email(), senhaCodificada, permissoes);
        Usuario salvo = usuarioRepository.save(usuario);
        return converterParaResponse(salvo);
    }

    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponseDTO> listar(Pageable pageable) {
        Page<UsuarioResponseDTO> page = usuarioRepository.findAll(pageable)
                .map(this::converterParaResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorCodigo(Long codigo) {
        Usuario usuario = usuarioRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com o código: " + codigo));
        return converterParaResponse(usuario);
    }

    public UsuarioResponseDTO atualizar(Long codigo, UsuarioAtualizacaoRequestDTO dto) {
        Usuario usuario = usuarioRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com o código: " + codigo));

        if (usuarioRepository.existsByEmailAndCodigoNot(dto.email(), codigo)) {
            throw new RegraDeNegocioException("Já existe outro usuário cadastrado com o e-mail: " + dto.email());
        }

        usuario.setNome(dto.nome());
        usuario.setEmail(dto.email());
        if (dto.senha() != null && !dto.senha().isBlank()) {
            usuario.setSenha(passwordEncoder.encode(dto.senha()));
        }

        Set<Permissao> permissoes = resolverPermissoes(dto.permissoes());
        usuario.setPermissoes(permissoes);

        Usuario atualizado = usuarioRepository.save(usuario);
        return converterParaResponse(atualizado);
    }

    public void excluir(Long codigo) {
        if (!usuarioRepository.existsById(codigo)) {
            throw new RecursoNaoEncontradoException("Usuário não encontrado com o código: " + codigo);
        }
        usuarioRepository.deleteById(codigo);
    }

    private Set<Permissao> resolverPermissoes(List<String> nomesPermissoes) {
        Set<Permissao> permissoes = new HashSet<>();
        if (nomesPermissoes != null && !nomesPermissoes.isEmpty()) {
            for (String nome : nomesPermissoes) {
                String nomeFormatado = nome.trim().toUpperCase();
                if (!nomeFormatado.startsWith("ROLE_")) {
                    nomeFormatado = "ROLE_" + nomeFormatado;
                }
                String finalNome = nomeFormatado;
                Permissao permissao = permissaoRepository.findByNome(finalNome)
                        .orElseGet(() -> permissaoRepository.save(new Permissao(finalNome)));
                permissoes.add(permissao);
            }
        }
        return permissoes;
    }

    private UsuarioResponseDTO converterParaResponse(Usuario usuario) {
        List<String> roles = usuario.getPermissoes().stream()
                .map(Permissao::getNome)
                .toList();
        return new UsuarioResponseDTO(
                usuario.getCodigo(),
                usuario.getNome(),
                usuario.getEmail(),
                roles
        );
    }
}
