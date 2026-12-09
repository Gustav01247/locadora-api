package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Categoria;
import br.edu.uea.locadora.repository.CategoriaRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public Categoria buscarPorCodigo(Long codigo) {
        return categoriaRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada com o código: " + codigo));
    }

    public List<Categoria> listarTodos() {
        return categoriaRepository.findAll();
    }

    public org.springframework.data.domain.Page<Categoria> listarPaginado(org.springframework.data.domain.Pageable pageable) {
        return categoriaRepository.findAll(pageable);
    }

    @Transactional
    public Categoria salvar(Categoria categoria) {
        return categoriaRepository.save(categoria);
    }

    @Transactional
    public Categoria atualizar(Long codigo, Categoria dadosAtualizados) {
        Categoria categoriaExistente = buscarPorCodigo(codigo);
        categoriaExistente.setNome(dadosAtualizados.getNome());
        categoriaExistente.setValorDiaria(dadosAtualizados.getValorDiaria());
        return categoriaRepository.save(categoriaExistente);
    }

    @Transactional
    public void excluir(Long codigo) {
        Categoria categoria = buscarPorCodigo(codigo);
        categoriaRepository.delete(categoria);
    }
}
