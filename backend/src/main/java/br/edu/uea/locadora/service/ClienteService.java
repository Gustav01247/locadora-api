package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Cliente;
import br.edu.uea.locadora.repository.ClienteFavoritoRepository;
import br.edu.uea.locadora.repository.ClienteRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteFavoritoRepository clienteFavoritoRepository;

    public Cliente buscarPorCodigo(Long codigo) {
        return clienteRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado com o código: " + codigo));
    }

    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    public org.springframework.data.domain.Page<Cliente> listar(org.springframework.data.jpa.domain.Specification<Cliente> spec, org.springframework.data.domain.Pageable pageable) {
        return clienteRepository.findAll(spec, pageable);
    }

    @Transactional
    public Cliente salvar(Cliente cliente) {
        if (cliente.getCnh() != null && clienteRepository.existsByCnh(cliente.getCnh())) {
            throw new RegraDeNegocioException("Já existe um cliente cadastrado com a CNH: " + cliente.getCnh());
        }
        if (cliente.getAtivo() == null) {
            cliente.setAtivo(true);
        }
        return clienteRepository.save(cliente);
    }

    @Transactional
    public Cliente atualizar(Long codigo, Cliente dadosAtualizados) {
        Cliente clienteExistente = buscarPorCodigo(codigo);
        if (dadosAtualizados.getCnh() != null && !dadosAtualizados.getCnh().equals(clienteExistente.getCnh())) {
            if (clienteRepository.existsByCnh(dadosAtualizados.getCnh())) {
                throw new RegraDeNegocioException("Já existe outro cliente cadastrado com a CNH: " + dadosAtualizados.getCnh());
            }
            clienteExistente.setCnh(dadosAtualizados.getCnh());
        }
        clienteExistente.setNome(dadosAtualizados.getNome());
        clienteExistente.setTelefone(dadosAtualizados.getTelefone());
        if (dadosAtualizados.getEndereco() != null) {
            clienteExistente.setEndereco(dadosAtualizados.getEndereco());
        }
        return clienteRepository.save(clienteExistente);
    }

    @Transactional
    public Cliente alterarStatusAtivo(Long codigo, boolean ativo) {
        Cliente cliente = buscarPorCodigo(codigo);
        cliente.setAtivo(ativo);
        return clienteRepository.save(cliente);
    }

    @Transactional
    public void excluir(Long codigo) {
        Cliente cliente = buscarPorCodigo(codigo);
        clienteFavoritoRepository.deleteByClienteCodigo(codigo);
        clienteRepository.delete(cliente);
    }
}
