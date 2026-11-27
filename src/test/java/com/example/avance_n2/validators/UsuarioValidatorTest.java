package com.example.avance_n2.validators;

import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioValidatorTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Test
    void rechazaCorreoUsadoPorOtroUsuario() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(10);
        usuario.setCorreoUsu("duplicado@ejemplo.com");

        Usuario existente = new Usuario();
        existente.setIdUsuario(20);
        existente.setCorreoUsu("duplicado@ejemplo.com");

        when(usuarioRepository.findByCorreoUsu("duplicado@ejemplo.com"))
            .thenReturn(Optional.of(existente));

        UsuarioValidator validator =
            new UsuarioValidator(usuarioRepository);
        Errors errors =
            new BeanPropertyBindingResult(usuario, "usuario");

        validator.validate(usuario, errors);

        assertTrue(errors.hasFieldErrors("correoUsu"));
        assertTrue(errors.getFieldError("correoUsu").getCode()
            .equals("correo.duplicado"));
    }

    @Test
    void aceptaCorreoDelMismoUsuario() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(10);
        usuario.setCorreoUsu("propio@ejemplo.com");

        Usuario existente = new Usuario();
        existente.setIdUsuario(10);
        existente.setCorreoUsu("propio@ejemplo.com");

        when(usuarioRepository.findByCorreoUsu("propio@ejemplo.com"))
            .thenReturn(Optional.of(existente));

        UsuarioValidator validator =
            new UsuarioValidator(usuarioRepository);
        Errors errors =
            new BeanPropertyBindingResult(usuario, "usuario");

        validator.validate(usuario, errors);

        assertFalse(errors.hasErrors());
    }

    @Test
    void noConsultaCorreoVacio() {
        Usuario usuario = new Usuario();
        usuario.setCorreoUsu(" ");
        UsuarioValidator validator =
            new UsuarioValidator(usuarioRepository);
        Errors errors =
            new BeanPropertyBindingResult(usuario, "usuario");

        validator.validate(usuario, errors);

        assertFalse(errors.hasErrors());
    }
}
