package br.edu.uea.locadora.repository;

import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.Endereco;
import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusReserva;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class RepositorioIntegracaoTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Test
    @DisplayName("Deve persistir e reler Categoria, Veiculo, Cliente com Endereco e Reserva associada")
    void devePersistirERelerEntidadesComRelacionamentos() {
        // 1. Criar e persistir Categoria
        Categoria categoria = Categoria.builder()
                .nome("SUV")
                .valorDiaria(new BigDecimal("250.00"))
                .build();
        Categoria categoriaSalva = categoriaRepository.save(categoria);
        assertThat(categoriaSalva.getCodigo()).isNotNull();

        // 2. Criar e persistir Veículo associado à Categoria
        Veiculo veiculo = Veiculo.builder()
                .placa("ABC1D23")
                .modelo("Renegade Longitude")
                .marca("Jeep")
                .ano(2024)
                .status(StatusVeiculo.DISPONIVEL)
                .categoria(categoriaSalva)
                .build();
        Veiculo veiculoSalvo = veiculoRepository.save(veiculo);
        assertThat(veiculoSalvo.getCodigo()).isNotNull();

        // 3. Criar e persistir Cliente com Endereço residencial embutido
        Endereco endereco = Endereco.builder()
                .logradouro("Av. Djalma Batista")
                .numero("1000")
                .complemento("Bloco B, Sala 304")
                .bairro("Chapada")
                .cep("69050-010")
                .cidade("Manaus")
                .estado("AM")
                .build();

        Cliente cliente = Cliente.builder()
                .nome("Carlos Eduardo Souza")
                .cnh("98765432100")
                .telefone("(92) 99123-4567")
                .ativo(true)
                .endereco(endereco)
                .build();
        Cliente clienteSalvo = clienteRepository.save(cliente);
        assertThat(clienteSalvo.getCodigo()).isNotNull();

        // 4. Criar e persistir Reserva vinculando Cliente e Veículo
        LocalDate dataAtual = LocalDate.now();
        Reserva reserva = Reserva.builder()
                .dataReserva(dataAtual)
                .dataRetirada(dataAtual.plusDays(2))
                .dataDevolucao(dataAtual.plusDays(6))
                .valorTotal(new BigDecimal("1000.00"))
                .status(StatusReserva.PENDENTE)
                .cliente(clienteSalvo)
                .veiculo(veiculoSalvo)
                .build();
        Reserva reservaSalva = reservaRepository.save(reserva);
        assertThat(reservaSalva.getCodigo()).isNotNull();

        // 5. Limpar contexto de persistência para forçar leitura real do banco H2
        entityManager.flush();
        entityManager.clear();

        // 6. Reler e validar Reserva e seus relacionamentos
        Optional<Reserva> reservaConsultada = reservaRepository.findById(reservaSalva.getCodigo());
        assertThat(reservaConsultada).isPresent();

        Reserva r = reservaConsultada.get();
        assertThat(r.getStatus()).isEqualTo(StatusReserva.PENDENTE);
        assertThat(r.getValorTotal()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(r.getDataRetirada()).isEqualTo(dataAtual.plusDays(2));
        assertThat(r.getDataDevolucao()).isEqualTo(dataAtual.plusDays(6));

        // Validar integridade do Cliente e Endereço embutido
        assertThat(r.getCliente()).isNotNull();
        assertThat(r.getCliente().getNome()).isEqualTo("Carlos Eduardo Souza");
        assertThat(r.getCliente().getCnh()).isEqualTo("98765432100");
        assertThat(r.getCliente().getAtivo()).isTrue();
        assertThat(r.getCliente().getEndereco()).isNotNull();
        assertThat(r.getCliente().getEndereco().getLogradouro()).isEqualTo("Av. Djalma Batista");
        assertThat(r.getCliente().getEndereco().getCidade()).isEqualTo("Manaus");
        assertThat(r.getCliente().getEndereco().getEstado()).isEqualTo("AM");

        // Validar integridade do Veículo e Categoria
        assertThat(r.getVeiculo()).isNotNull();
        assertThat(r.getVeiculo().getPlaca()).isEqualTo("ABC1D23");
        assertThat(r.getVeiculo().getModelo()).isEqualTo("Renegade Longitude");
        assertThat(r.getVeiculo().getCategoria()).isNotNull();
        assertThat(r.getVeiculo().getCategoria().getNome()).isEqualTo("SUV");
        assertThat(r.getVeiculo().getCategoria().getValorDiaria()).isEqualByComparingTo(new BigDecimal("250.00"));

        // 7. Validar consulta de sobreposição de datas
        boolean sobreposicaoDetectada = reservaRepository.existsOverlappingReservation(
                veiculoSalvo.getCodigo(),
                List.of(StatusReserva.PENDENTE, StatusReserva.RESERVADA, StatusReserva.EM_ANDAMENTO),
                dataAtual.plusDays(3),
                dataAtual.plusDays(5)
        );
        assertThat(sobreposicaoDetectada).isTrue();

        boolean semSobreposicao = reservaRepository.existsOverlappingReservation(
                veiculoSalvo.getCodigo(),
                List.of(StatusReserva.RESERVADA, StatusReserva.EM_ANDAMENTO),
                dataAtual.plusDays(7),
                dataAtual.plusDays(10)
        );
        assertThat(semSobreposicao).isFalse();
    }
}
