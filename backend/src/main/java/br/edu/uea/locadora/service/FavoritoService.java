package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.model.ClienteFavorito;
import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.repository.ClienteFavoritoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FavoritoService {

    private final ClienteFavoritoRepository clienteFavoritoRepository;
    private final ClienteService clienteService;
    private final VeiculoService veiculoService;

    public List<Veiculo> listarVeiculosFavoritos(Long clienteCodigo) {
        return clienteFavoritoRepository.findByClienteCodigoOrderByDataCadastroDesc(clienteCodigo)
                .stream()
                .map(ClienteFavorito::getVeiculo)
                .toList();
    }

    public List<Long> listarCodigosFavoritos(Long clienteCodigo) {
        return clienteFavoritoRepository.findVeiculoCodigosByClienteCodigo(clienteCodigo);
    }

    @Transactional
    public void favoritar(Long clienteCodigo, Long veiculoCodigo) {
        Cliente cliente = clienteService.buscarPorCodigo(clienteCodigo);
        Veiculo veiculo = veiculoService.buscarPorCodigo(veiculoCodigo);

        if (clienteFavoritoRepository.existsByClienteCodigoAndVeiculoCodigo(clienteCodigo, veiculoCodigo)) {
            return;
        }

        ClienteFavorito favorito = ClienteFavorito.builder()
                .cliente(cliente)
                .veiculo(veiculo)
                .build();
        clienteFavoritoRepository.save(favorito);
    }

    @Transactional
    public void desfavoritar(Long clienteCodigo, Long veiculoCodigo) {
        veiculoService.buscarPorCodigo(veiculoCodigo);
        clienteFavoritoRepository.deleteByClienteCodigoAndVeiculoCodigo(clienteCodigo, veiculoCodigo);
    }
}
