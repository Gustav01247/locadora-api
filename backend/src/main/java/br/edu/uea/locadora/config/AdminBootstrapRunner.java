package br.edu.uea.locadora.config;

import br.edu.uea.locadora.model.Permissao;
import br.edu.uea.locadora.model.Usuario;
import br.edu.uea.locadora.repository.PermissaoRepository;
import br.edu.uea.locadora.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Order(1)
public class AdminBootstrapRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UsuarioRepository usuarioRepository;
    private final PermissaoRepository permissaoRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.bootstrap.email:admin@gmail.com}")
    private String bootstrapEmail;

    @Value("${admin.bootstrap.password:admin123}")
    private String bootstrapPassword;

    @Value("${admin.bootstrap.nome:Administrador do Sistema}")
    private String bootstrapNome;

    public AdminBootstrapRunner(
            UsuarioRepository usuarioRepository,
            PermissaoRepository permissaoRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.permissaoRepository = permissaoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            log.info("Tabela de usuários vazia. Executando bootstrap automático do primeiro administrador: {}", bootstrapEmail);
            Permissao roleAdmin = permissaoRepository.findByNome("ROLE_ADMIN")
                    .orElseGet(() -> permissaoRepository.save(new Permissao("ROLE_ADMIN")));

            Usuario admin = new Usuario(
                    bootstrapNome,
                    bootstrapEmail,
                    passwordEncoder.encode(bootstrapPassword),
                    Set.of(roleAdmin)
            );
            usuarioRepository.save(admin);
            log.info("Administrador inicial cadastrado com sucesso com perfil ROLE_ADMIN.");
        }
    }
}
