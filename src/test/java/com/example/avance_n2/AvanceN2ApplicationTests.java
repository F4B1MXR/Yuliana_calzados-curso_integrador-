package com.example.avance_n2;

import com.example.avance_n2.models.SesionUsuario;
import com.example.avance_n2.models.Cliente;
import com.example.avance_n2.models.Trabajador;
import com.example.avance_n2.models.Usuario;
import com.example.avance_n2.repository.ClienteRepository;
import com.example.avance_n2.repository.TrabajadorRepository;
import com.example.avance_n2.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AvanceN2ApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private TrabajadorRepository trabajadorRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void sellerAccountLinkReturnsToSalesView() throws Exception {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(
			"usuarioSesion",
			new SesionUsuario(1, "vendedor@ejemplo.com", "Vendedor", "Vendedor")
		);

		mockMvc.perform(get("/index").session(session))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString(
				"href=\"/ventas-fisicas\""
			)));
	}

	@Test
	void collectionExposesSignedInUserIdForCartRequests() throws Exception {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(
			"usuarioSesion",
			new SesionUsuario(42, "cliente@ejemplo.com", "Cliente", "Cliente")
		);

		mockMvc.perform(get("/coleccion").session(session))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString(
				"data-id-usuario=\"42\""
			)));
	}

	@Test
	void registrationViewRendersClientFields() throws Exception {
		mockMvc.perform(get("/registro"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"correo\"")))
			.andExpect(content().string(containsString("name=\"contrasena\"")))
			.andExpect(content().string(containsString("name=\"nombre\"")))
			.andExpect(content().string(containsString("name=\"apellido\"")))
			.andExpect(content().string(containsString("name=\"telefono\"")));
	}

	@Test
	void loginOffersRegistrationLink() throws Exception {
		mockMvc.perform(get("/login"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/registro\"")));
	}

	@Test
	void unifiedUserCreationFormShowsProfileAndWorkerRoleFields()
			throws Exception {
		mockMvc.perform(get("/usuarios/nuevo")
				.session(sessionForRole("Administrador")))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"tipoPerfil\"")))
			.andExpect(content().string(containsString("name=\"nombre\"")))
			.andExpect(content().string(containsString("name=\"apellido\"")))
			.andExpect(content().string(containsString("name=\"telefono\"")))
			.andExpect(content().string(containsString("Vendedor")))
			.andExpect(content().string(containsString("Administrador")));
	}

	@Test
	void usersTableShowsRoleAndOnlyTheUnifiedCreateAction() throws Exception {
		mockMvc.perform(get("/usuarios")
				.session(sessionForRole("Administrador")))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("<th>Cargo</th>")))
			.andExpect(content().string(containsString("Crear usuario")))
			.andExpect(content().string(
				containsString("confirmarEliminarUsuario")
			))
			.andExpect(content().string(not(containsString("Gestionar clientes"))))
			.andExpect(content().string(not(
				containsString("Gestionar trabajadores")
			)))
			.andExpect(content().string(not(containsString("confirm("))))
			.andExpect(content().string(not(
				containsString("/js/chat-faq.js")
			)));
	}

	@Test
	@Transactional
	void editFormRendersFieldsForTheLinkedProfileType() throws Exception {
		Usuario clienteUsuario = crearUsuarioPrueba();
		Cliente cliente = new Cliente();
		cliente.setUsuario(clienteUsuario);
		cliente.setNombreCli("Ana");
		cliente.setApellidoCli("Lopez");
		cliente.setTelefonoCli("987654321");
		clienteRepository.saveAndFlush(cliente);
		clienteUsuario.setCliente(cliente);

		mockMvc.perform(get("/usuarios/editar/{id}", clienteUsuario.getIdUsuario())
				.session(sessionForRole("Administrador")))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Datos del cliente")))
			.andExpect(content().string(containsString("value=\"Ana\"")))
			.andExpect(content().string(containsString("value=\"Lopez\"")))
			.andExpect(content().string(containsString("987654321")))
			.andExpect(content().string(not(containsString("id=\"cargo\""))))
			.andExpect(content().string(not(
				containsString("encoded-password")
			)));

		Usuario trabajadorUsuario = crearUsuarioPrueba();
		Trabajador trabajador = new Trabajador();
		trabajador.setUsuario(trabajadorUsuario);
		trabajador.setNombreTra("Luis");
		trabajador.setApellidoTra("Perez");
		trabajador.setTelefonoTra("912345678");
		trabajador.setCargoTra(Trabajador.CargoTrabajador.Vendedor);
		trabajadorRepository.saveAndFlush(trabajador);
		trabajadorUsuario.setTrabajador(trabajador);

		mockMvc.perform(get("/usuarios/editar/{id}", trabajadorUsuario.getIdUsuario())
				.session(sessionForRole("Administrador")))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Datos del trabajador")))
			.andExpect(content().string(containsString("id=\"cargo\"")))
			.andExpect(content().string(containsString("Luis")))
			.andExpect(content().string(containsString("Vendedor")));
	}

	@Test
	void vendedorQueIntentaEntrarAAdministracionEsRedirigidoAlInicio()
			throws Exception {
		mockMvc.perform(get("/admin").session(sessionForRole("Vendedor")))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/index"));
	}

	@Test
	void administradorQueIntentaEntrarAVentasFisicasEsRedirigidoAlInicio()
			throws Exception {
		mockMvc.perform(get("/ventas-fisicas")
				.session(sessionForRole("Administrador")))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/index"));
	}

	private MockHttpSession sessionForRole(String role) {
		SecurityContext securityContext =
			SecurityContextHolder.createEmptyContext();
		securityContext.setAuthentication(
			new UsernamePasswordAuthenticationToken(
				"usuario@ejemplo.com",
				"password",
				List.of(new SimpleGrantedAuthority("ROLE_" + role))
			)
		);

		MockHttpSession session = new MockHttpSession();
		session.setAttribute(
			HttpSessionSecurityContextRepository
				.SPRING_SECURITY_CONTEXT_KEY,
			securityContext
		);
		return session;
	}

	private Usuario crearUsuarioPrueba() {
		Usuario usuario = new Usuario();
		usuario.setCorreoUsu(UUID.randomUUID() + "@ejemplo.com");
		usuario.setContrasenaUsu("encoded-password");
		usuario.setEstadoUsu(Usuario.EstadoUsuario.Activo);
		Usuario guardado = usuarioRepository.saveAndFlush(usuario);
		assertNotNull(guardado.getIdUsuario());
		return guardado;
	}
}
