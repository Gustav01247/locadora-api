package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Veiculo;
import br.edu.uea.locadora.model.enums.StatusVeiculo;
import br.edu.uea.locadora.model.enums.TipoCambio;
import br.edu.uea.locadora.repository.ClienteFavoritoRepository;
import br.edu.uea.locadora.repository.VeiculoRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VeiculoService {

    private final VeiculoRepository veiculoRepository;
    private final CategoriaService categoriaService;
    private final ClienteFavoritoRepository clienteFavoritoRepository;

    public Veiculo buscarPorCodigo(Long codigo) {
        return veiculoRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo não encontrado com o código: " + codigo));
    }

    public List<Veiculo> listarTodos() {
        return veiculoRepository.findAll();
    }

    public org.springframework.data.domain.Page<Veiculo> listar(org.springframework.data.jpa.domain.Specification<Veiculo> spec, org.springframework.data.domain.Pageable pageable) {
        return veiculoRepository.findAll(spec, pageable);
    }

    @Transactional
    public Veiculo salvar(Veiculo veiculo) {
        if (veiculo.getPlaca() != null && veiculoRepository.existsByPlaca(veiculo.getPlaca())) {
            throw new RegraDeNegocioException("Já existe um veículo cadastrado com a placa: " + veiculo.getPlaca());
        }
        if (veiculo.getCategoria() != null && veiculo.getCategoria().getCodigo() != null) {
            veiculo.setCategoria(categoriaService.buscarPorCodigo(veiculo.getCategoria().getCodigo()));
        }
        if (veiculo.getStatus() == null) {
            veiculo.setStatus(StatusVeiculo.DISPONIVEL);
        }
        aplicarPadroesFichaTecnica(veiculo);
        return veiculoRepository.save(veiculo);
    }

    @Transactional
    public Veiculo atualizar(Long codigo, Veiculo dadosAtualizados) {
        Veiculo veiculoExistente = buscarPorCodigo(codigo);
        if (dadosAtualizados.getPlaca() != null && !dadosAtualizados.getPlaca().equalsIgnoreCase(veiculoExistente.getPlaca())) {
            if (veiculoRepository.existsByPlaca(dadosAtualizados.getPlaca())) {
                throw new RegraDeNegocioException("Já existe outro veículo cadastrado com a placa: " + dadosAtualizados.getPlaca());
            }
            veiculoExistente.setPlaca(dadosAtualizados.getPlaca());
        }
        veiculoExistente.setModelo(dadosAtualizados.getModelo());
        veiculoExistente.setMarca(dadosAtualizados.getMarca());
        veiculoExistente.setAno(dadosAtualizados.getAno());
        if (dadosAtualizados.getStatus() != null) {
            veiculoExistente.setStatus(dadosAtualizados.getStatus());
        }
        if (dadosAtualizados.getCategoria() != null && dadosAtualizados.getCategoria().getCodigo() != null) {
            veiculoExistente.setCategoria(categoriaService.buscarPorCodigo(dadosAtualizados.getCategoria().getCodigo()));
        }
        if (dadosAtualizados.getImagemUrl() != null) {
            veiculoExistente.setImagemUrl(dadosAtualizados.getImagemUrl().isBlank() ? null : dadosAtualizados.getImagemUrl().trim());
        }
        if (dadosAtualizados.getCambio() != null) {
            veiculoExistente.setCambio(dadosAtualizados.getCambio());
        }
        if (dadosAtualizados.getLugares() != null) {
            veiculoExistente.setLugares(dadosAtualizados.getLugares());
        }
        if (dadosAtualizados.getPortas() != null) {
            veiculoExistente.setPortas(dadosAtualizados.getPortas());
        }
        if (dadosAtualizados.getCapacidadeMalas() != null) {
            veiculoExistente.setCapacidadeMalas(dadosAtualizados.getCapacidadeMalas());
        }
        if (dadosAtualizados.getCombustivel() != null && !dadosAtualizados.getCombustivel().isBlank()) {
            veiculoExistente.setCombustivel(dadosAtualizados.getCombustivel().trim());
        }
        if (dadosAtualizados.getArCondicionado() != null) {
            veiculoExistente.setArCondicionado(dadosAtualizados.getArCondicionado());
        }
        aplicarPadroesFichaTecnica(veiculoExistente);
        return veiculoRepository.save(veiculoExistente);
    }

    private void aplicarPadroesFichaTecnica(Veiculo veiculo) {
        if (veiculo.getCambio() == null) {
            veiculo.setCambio(TipoCambio.AUTOMATICO);
        }
        if (veiculo.getLugares() == null) {
            veiculo.setLugares(5);
        }
        if (veiculo.getPortas() == null) {
            veiculo.setPortas(4);
        }
        if (veiculo.getCapacidadeMalas() == null) {
            veiculo.setCapacidadeMalas(2);
        }
        if (veiculo.getCombustivel() == null || veiculo.getCombustivel().isBlank()) {
            veiculo.setCombustivel("Flex");
        }
        if (veiculo.getArCondicionado() == null) {
            veiculo.setArCondicionado(true);
        }
        if (veiculo.getImagemUrl() == null || veiculo.getImagemUrl().isBlank()) {
            String catNome = veiculo.getCategoria() != null && veiculo.getCategoria().getNome() != null
                    ? veiculo.getCategoria().getNome().toLowerCase()
                    : "";
            if (catNome.contains("suv")) {
                veiculo.setImagemUrl("/cars/suv-urbano.jpg");
            } else if (catNome.contains("sedan") || catNome.contains("luxo")) {
                veiculo.setImagemUrl("/cars/sedan-premium.jpg");
            } else {
                veiculo.setImagemUrl("/cars/hatch-economico.jpg");
            }
        }
    }

    @Transactional
    public Veiculo alterarStatus(Long codigo, StatusVeiculo novoStatus) {
        Veiculo veiculo = buscarPorCodigo(codigo);
        veiculo.setStatus(novoStatus);
        return veiculoRepository.save(veiculo);
    }

    @Transactional
    public void excluir(Long codigo) {
        Veiculo veiculo = buscarPorCodigo(codigo);
        clienteFavoritoRepository.deleteByVeiculoCodigo(codigo);
        veiculoRepository.delete(veiculo);
    }
}
