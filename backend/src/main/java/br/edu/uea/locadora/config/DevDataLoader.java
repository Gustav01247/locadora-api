package br.edu.uea.locadora.config;

import br.edu.uea.locadora.model.Agencia;
import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.repository.AgenciaRepository;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.repository.ClienteRepository;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import br.edu.uea.locadora.repository.VeiculoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

@Component
@Profile("dev")
public class DevDataLoader implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PermissaoRepository permissaoRepository;
    private final ClienteRepository clienteRepository;
    private final CategoriaRepository categoriaRepository;
    private final VeiculoRepository veiculoRepository;
    private final AgenciaRepository agenciaRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataLoader(
            UsuarioRepository usuarioRepository,
            PermissaoRepository permissaoRepository,
            ClienteRepository clienteRepository,
            CategoriaRepository categoriaRepository,
            VeiculoRepository veiculoRepository,
            AgenciaRepository agenciaRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.permissaoRepository = permissaoRepository;
        this.clienteRepository = clienteRepository;
        this.categoriaRepository = categoriaRepository;
        this.veiculoRepository = veiculoRepository;
        this.agenciaRepository = agenciaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Permissao roleAdmin = buscarOuCriarPermissao("ROLE_ADMIN");
        Permissao roleAtendente = buscarOuCriarPermissao("ROLE_ATENDENTE");
        Permissao roleCliente = buscarOuCriarPermissao("ROLE_CLIENTE");

        criarUsuarioSeNaoExistir(
                "Administrador do Sistema",
                "admin@gmail.com",
                "admin123",
                Set.of(roleAdmin),
                null
        );

        criarUsuarioSeNaoExistir(
                "Atendente Operacional",
                "atendente@gmail.com",
                "atendente123",
                Set.of(roleAtendente),
                null
        );

        Cliente clienteDemo = buscarOuCriarClienteDemo();
        Usuario usuarioCliente = criarUsuarioSeNaoExistir(
                "Cliente Teste",
                "cliente@gmail.com",
                "cliente123",
                Set.of(roleCliente),
                clienteDemo
        );
        if (usuarioCliente.getCliente() == null) {
            usuarioCliente.setCliente(clienteDemo);
            usuarioRepository.save(usuarioCliente);
        }

        sementarClientesComUsuario(roleCliente);
        sementarAgencias();
        sementarFrotaInicial();
    }

    private void sementarAgencias() {
        if (agenciaRepository.count() > 0) {
            return;
        }
        agenciaRepository.saveAll(List.of(
                Agencia.builder()
                        .nome("Via Aeroporto Eduardo Gomes")
                        .cidade("Manaus")
                        .estado("AM")
                        .endereco("Av. Santos Dumont, 1350 - Tarumã")
                        .telefone("(92) 3652-1000")
                        .horarioAbertura(LocalTime.of(6, 0))
                        .horarioFechamento(LocalTime.of(23, 30))
                        .ativa(true)
                        .build(),
                Agencia.builder()
                        .nome("Via Manaus Centro")
                        .cidade("Manaus")
                        .estado("AM")
                        .endereco("Av. Eduardo Ribeiro, 620 - Centro")
                        .telefone("(92) 3234-2000")
                        .horarioAbertura(LocalTime.of(8, 0))
                        .horarioFechamento(LocalTime.of(20, 0))
                        .ativa(true)
                        .build(),
                Agencia.builder()
                        .nome("Via Adrianópolis")
                        .cidade("Manaus")
                        .estado("AM")
                        .endereco("Av. Mário Ypiranga, 1100 - Adrianópolis")
                        .telefone("(92) 3642-3000")
                        .horarioAbertura(LocalTime.of(8, 0))
                        .horarioFechamento(LocalTime.of(21, 0))
                        .ativa(true)
                        .build()
        ));
    }

    private void sementarClientesComUsuario(Permissao roleCliente) {
        List<ClienteSeed> seeds = List.of(
                new ClienteSeed("Bruno Henrique Alves", "21456789001", "(92) 99111-1001", "bruno.alves@locadora.uea.edu.br", "bruno123",
                        "Rua Recife", "410", "Apto 202", "Flores", "69058-775", "Manaus", "AM"),
                new ClienteSeed("Camila Ferreira Lima", "21456789002", "(92) 99111-1002", "camila.lima@locadora.uea.edu.br", "camila123",
                        "Av. Constantino Nery", "1540", "Sala 10", "São Geraldo", "69053-000", "Manaus", "AM"),
                new ClienteSeed("Diego Martins Costa", "21456789003", "(92) 99111-1003", "diego.costa@locadora.uea.edu.br", "diego123",
                        "Av. Torquato Tapajós", "3200", "Casa 4", "Flores", "69058-830", "Manaus", "AM"),
                new ClienteSeed("Fernanda Rocha Nunes", "21456789004", "(92) 99111-1004", "fernanda.nunes@locadora.uea.edu.br", "fernanda123",
                        "Rua Maceió", "785", "Ed. Solimões", "Adrianópolis", "69057-010", "Manaus", "AM"),
                new ClienteSeed("Gabriel Ribeiro Souza", "21456789005", "(92) 99111-1005", "gabriel.souza@locadora.uea.edu.br", "gabriel123",
                        "Av. Paraíba", "912", "Bloco C", "Adrianópolis", "69057-021", "Manaus", "AM"),
                new ClienteSeed("Juliana Cardoso Mendes", "21456789006", "(92) 99111-1006", "juliana.mendes@locadora.uea.edu.br", "juliana123",
                        "Rua Fortaleza", "230", "Casa 12", "Adrianópolis", "69057-080", "Manaus", "AM"),
                new ClienteSeed("Lucas Barbosa Teixeira", "21456789007", "(92) 99111-1007", "lucas.teixeira@locadora.uea.edu.br", "lucas123",
                        "Av. Eduardo Ribeiro", "650", "Sala 405", "Centro", "69010-001", "Manaus", "AM")
        );

        for (ClienteSeed seed : seeds) {
            Cliente cliente = clienteRepository.findByCnh(seed.cnh())
                    .orElseGet(() -> clienteRepository.save(Cliente.builder()
                            .nome(seed.nome())
                            .cnh(seed.cnh())
                            .telefone(seed.telefone())
                            .ativo(true)
                            .endereco(Endereco.builder()
                                    .logradouro(seed.logradouro())
                                    .numero(seed.numero())
                                    .complemento(seed.complemento())
                                    .bairro(seed.bairro())
                                    .cep(seed.cep())
                                    .cidade(seed.cidade())
                                    .estado(seed.estado())
                                    .build())
                            .build()));

            Usuario usuario = criarUsuarioSeNaoExistir(
                    seed.nome(),
                    seed.email(),
                    seed.senha(),
                    Set.of(roleCliente),
                    cliente
            );
            if (usuario.getCliente() == null) {
                usuario.setCliente(cliente);
                usuarioRepository.save(usuario);
            }
        }
    }

    private record ClienteSeed(
            String nome,
            String cnh,
            String telefone,
            String email,
            String senha,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cep,
            String cidade,
            String estado
    ) {}

    private Permissao buscarOuCriarPermissao(String nome) {
        return permissaoRepository.findByNome(nome)
                .orElseGet(() -> permissaoRepository.save(new Permissao(nome)));
    }

    private Cliente buscarOuCriarClienteDemo() {
        return clienteRepository.findByCnh("90010020033")
                .orElseGet(() -> clienteRepository.save(Cliente.builder()
                        .nome("Cliente Teste")
                        .cnh("90010020033")
                        .telefone("(92) 99100-2003")
                        .ativo(true)
                        .endereco(Endereco.builder()
                                .logradouro("Av. Darcy Vargas")
                                .numero("1200")
                                .complemento("Bloco A")
                                .bairro("Parque 10")
                                .cep("69050-020")
                                .cidade("Manaus")
                                .estado("AM")
                                .build())
                        .build()));
    }

    private void sementarFrotaInicial() {
        if (categoriaRepository.count() > 0 || veiculoRepository.count() > 0) {
            return;
        }
        Categoria economico = categoriaRepository.save(new Categoria("Econômico", new BigDecimal("149.90")));
        Categoria suv = categoriaRepository.save(new Categoria("SUV", new BigDecimal("289.90")));
        Categoria luxo = categoriaRepository.save(new Categoria("Luxo", new BigDecimal("449.90")));

        veiculoRepository.save(Veiculo.builder()
                .placa("DEV1A01")
                .modelo("Onix")
                .marca("Chevrolet")
                .ano(2025)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(economico)
                .build());
        veiculoRepository.save(Veiculo.builder()
                .placa("DEV2B02")
                .modelo("Creta")
                .marca("Hyundai")
                .ano(2026)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(suv)
                .build());
        veiculoRepository.save(Veiculo.builder()
                .placa("DEV3C03")
                .modelo("Corolla")
                .marca("Toyota")
                .ano(2026)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(luxo)
                .build());
    }

    private Usuario criarUsuarioSeNaoExistir(
            String nome,
            String email,
            String senhaPlana,
            Set<Permissao> permissoes,
            Cliente cliente) {
        return usuarioRepository.findByEmail(email)
                .orElseGet(() -> {
                    String senhaCodificada = passwordEncoder.encode(senhaPlana);
                    Usuario usuario = new Usuario(nome, email, senhaCodificada, permissoes);
                    usuario.setCliente(cliente);
                    return usuarioRepository.save(usuario);
                });
    }
}
