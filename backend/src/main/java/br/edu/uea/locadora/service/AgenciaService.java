package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Agencia;
import br.edu.uea.locadora.repository.AgenciaRepository;
import br.edu.uea.locadora.service.exception.RecursoNaoEncontradoException;
import br.edu.uea.locadora.service.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgenciaService {

    private final AgenciaRepository agenciaRepository;

    public List<Agencia> listarAtivas() {
        return agenciaRepository.findByAtivaTrueOrderByCodigoAsc();
    }

    public List<Agencia> listarTodas() {
        return agenciaRepository.findAll();
    }

    public Agencia buscarPorCodigo(Long codigo) {
        return agenciaRepository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agência não encontrada com o código: " + codigo));
    }

    public Optional<Agencia> buscarPadraoAtiva() {
        return agenciaRepository.findFirstByAtivaTrueOrderByCodigoAsc();
    }

    @Transactional
    public Agencia salvar(Agencia agencia) {
        if (!agencia.getHorarioAbertura().isBefore(agencia.getHorarioFechamento())) {
            throw new RegraDeNegocioException("O horário de abertura da agência deve ser anterior ao de fechamento.");
        }
        if (agencia.getAtiva() == null) {
            agencia.setAtiva(true);
        }
        return agenciaRepository.save(agencia);
    }

    @Transactional
    public Agencia atualizar(Long codigo, Agencia dados) {
        Agencia existente = buscarPorCodigo(codigo);
        if (!dados.getHorarioAbertura().isBefore(dados.getHorarioFechamento())) {
            throw new RegraDeNegocioException("O horário de abertura da agência deve ser anterior ao de fechamento.");
        }
        existente.setNome(dados.getNome());
        existente.setCidade(dados.getCidade());
        existente.setEstado(dados.getEstado().toUpperCase());
        existente.setEndereco(dados.getEndereco());
        existente.setTelefone(dados.getTelefone());
        existente.setHorarioAbertura(dados.getHorarioAbertura());
        existente.setHorarioFechamento(dados.getHorarioFechamento());
        if (dados.getAtiva() != null) {
            existente.setAtiva(dados.getAtiva());
        }
        return agenciaRepository.save(existente);
    }
}
