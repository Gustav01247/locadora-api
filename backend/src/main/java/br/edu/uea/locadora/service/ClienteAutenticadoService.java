package br.edu.uea.locadora.service;

import br.edu.uea.locadora.model.Reserva;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClienteAutenticadoService {

    private final UsuarioRepository usuarioRepository;

    public Optional<Long> obterClienteCodigoSeVinculado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return usuarioRepository.findByEmail(authentication.getName())
                .map(Usuario::getCliente)
                .map(cliente -> cliente.getCodigo());
    }

    public boolean isApenasCliente() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return roles.contains("ROLE_CLIENTE")
                && !roles.contains("ROLE_ADMIN")
                && !roles.contains("ROLE_ATENDENTE");
    }

    public Long obterClienteCodigoAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }
        Usuario usuario = usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Usuário autenticado não encontrado."));
        if (usuario.getCliente() == null) {
            throw new AccessDeniedException("Conta de cliente sem cadastro de locatário vinculado.");
        }
        return usuario.getCliente().getCodigo();
    }

    public Long resolverClienteParaCriacaoReserva(Long clienteCodigoInformado) {
        if (isApenasCliente()) {
            Long proprioCodigo = obterClienteCodigoAutenticado();
            if (clienteCodigoInformado != null && !proprioCodigo.equals(clienteCodigoInformado)) {
                throw new AccessDeniedException("Cliente só pode criar reservas para o próprio cadastro.");
            }
            return proprioCodigo;
        }
        if (clienteCodigoInformado == null) {
            throw new IllegalArgumentException("O código do cliente é obrigatório.");
        }
        return clienteCodigoInformado;
    }

    public void validarAcessoReserva(Reserva reserva) {
        if (!isApenasCliente()) {
            return;
        }
        Long proprioCodigo = obterClienteCodigoAutenticado();
        if (reserva.getCliente() == null || !proprioCodigo.equals(reserva.getCliente().getCodigo())) {
            throw new AccessDeniedException("Você não possui permissão para acessar reservas de outro cliente.");
        }
    }
}
