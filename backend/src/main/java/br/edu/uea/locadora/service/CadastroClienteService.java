package br.edu.uea.locadora.service;

import br.edu.uea.locadora.dto.CadastroClienteRequestDTO;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.repository.ClienteRepository;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class CadastroClienteService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PermissaoRepository permissaoRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario registrarCliente(CadastroClienteRequestDTO dto) {
        String email = dto.email().trim();
        String cnh = dto.cnh().trim();
        String nome = dto.nome().trim();
        String telefone = dto.telefone().trim();

        if (usuarioRepository.existsByEmail(email)) {
            throw new RegraDeNegocioException("Já existe um usuário cadastrado com o e-mail: " + email);
        }

        if (clienteRepository.existsByCnh(cnh)) {
            throw new RegraDeNegocioException("Já existe um cliente cadastrado com a CNH: " + cnh);
        }

        Cliente cliente = Cliente.builder()
                .nome(nome)
                .cnh(cnh)
                .telefone(telefone)
                .ativo(true)
                .endereco(dto.endereco().toEntity())
                .build();
        Cliente clienteSalvo = clienteRepository.save(cliente);

        Permissao roleCliente = permissaoRepository.findByNome("ROLE_CLIENTE")
                .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_CLIENTE")));

        Usuario usuario = new Usuario(
                nome,
                email,
                passwordEncoder.encode(dto.senha()),
                Set.of(roleCliente)
        );
        usuario.setCliente(clienteSalvo);
        return usuarioRepository.save(usuario);
    }
}
