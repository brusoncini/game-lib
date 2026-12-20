package com.bruna.gamelib.controller;

import com.bruna.gamelib.entity.Usuario;
import com.bruna.gamelib.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação")
public class AuthController {
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder senhas;
    private final JwtEncoder encoder;
    private final String hashReserva;

    public AuthController(UsuarioRepository usuarios, BCryptPasswordEncoder senhas, JwtEncoder encoder) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.encoder = encoder;
        this.hashReserva = senhas.encode("reserva");
    }

    public record Credenciais(@NotBlank @Email @Size(max = 254) String email,
                              @NotBlank @Size(min = 8, max = 72) String senha) {
        public Credenciais {
            if (email != null) {
                email = email.strip().toLowerCase(Locale.ROOT);
            }
            if (senha != null && senha.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("A senha excede 72 bytes.");
            }
        }
    }

    public record Conta(Long id, String email) {}
    public record Sessao(String token, Instant expiraEm) {}

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar uma biblioteca individual")
    public Conta cadastrar(@Valid @RequestBody Credenciais dados) {
        if (usuarios.findByEmail(dados.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado.");
        }
        Usuario conta = usuarios.save(new Usuario(dados.email(), senhas.encode(dados.senha())));
        return new Conta(conta.getId(), conta.getEmail());
    }

    @PostMapping("/login")
    @Operation(summary = "Obter um token JWT válido por uma hora")
    public Sessao login(@Valid @RequestBody Credenciais dados) {
        var conta = usuarios.findByEmail(dados.email());
        if (!senhas.matches(dados.senha(), conta.map(Usuario::getSenhaHash).orElse(hashReserva))
                || conta.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos.");
        }
        Instant agora = Instant.now();
        Instant fim = agora.plusSeconds(3600);
        var claims = JwtClaimsSet.builder().issuer("gamelib").subject(conta.get().getId().toString())
                .issuedAt(agora).expiresAt(fim).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Sessao(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), fim);
    }
}
