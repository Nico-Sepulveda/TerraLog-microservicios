package cl.induztek.ms_usuarios.servicio;

import cl.induztek.ms_usuarios.modelo.Usuario;
import cl.induztek.ms_usuarios.repositorio.UsuarioRepositorio;
import java.security.SecureRandom;
import java.util.Optional;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioServicio {

    private static final long VIGENCIA = 10 * 60 * 1000L;

    private final UsuarioRepositorio repo;
    private final PasswordEncoder codificador;
    private final SecureRandom azar = new SecureRandom();

    public UsuarioServicio(UsuarioRepositorio repo, PasswordEncoder codificador) {
        this.repo = repo;
        this.codificador = codificador;
    }

    public Optional<Usuario> login(String correo, String clave) {
        if (correo == null || clave == null) return Optional.empty();
        return repo.findByCorreo(correo).filter(u -> u.isActivo() && codificador.matches(clave, u.getClave()));
    }

    public Usuario crear(Usuario usuario) {
        if (vacio(usuario.getClave())) throw error(400, "La clave es obligatoria");
        usuario.setId(null);
        usuario.setClave(codificador.encode(usuario.getClave()));
        return repo.save(usuario);
    }

    public Usuario actualizar(Long id, Usuario datos) {
        Usuario actual = buscar(id);
        datos.setId(id);
        datos.setClave(vacio(datos.getClave()) ? actual.getClave() : codificador.encode(datos.getClave()));
        datos.setCodigoRecuperacion(actual.getCodigoRecuperacion());
        datos.setCodigoExpira(actual.getCodigoExpira());
        return repo.save(datos);
    }

    public Usuario registrar(String nombre, String rut, String correo, String clave) {
        if (vacio(nombre) || vacio(correo) || vacio(clave) || clave.length() < 6) {
            throw error(400, "Datos incompletos o clave menor a 6 caracteres");
        }
        if (repo.findByCorreo(correo.trim()).isPresent()) throw error(409, "El correo ya está registrado");
        return repo.save(new Usuario(nombre.trim(), rut, correo.trim(), codificador.encode(clave), "TECNICO", null));
    }

    public void solicitarCodigo(String correo) {
        if (vacio(correo)) return;
        repo.findByCorreo(correo.trim()).filter(Usuario::isActivo).ifPresent(u -> {
            String codigo = String.format("%06d", azar.nextInt(1_000_000));
            u.setCodigoRecuperacion(codificador.encode(codigo));
            u.setCodigoExpira(System.currentTimeMillis() + VIGENCIA);
            repo.save(u);
            System.out.println("[CORREO SIMULADO] Para: " + u.getCorreo() + " | Código de recuperación: " + codigo + " (vence en 10 minutos)");
        });
    }

    public void restablecer(String correo, String codigo, String nuevaClave) {
        if (vacio(nuevaClave) || nuevaClave.length() < 6) throw error(400, "La clave nueva debe tener 6 o más caracteres");
        Usuario u = repo.findByCorreo(vacio(correo) ? "" : correo.trim()).filter(Usuario::isActivo)
                .orElseThrow(() -> error(400, "Código inválido o vencido"));
        boolean valido = !vacio(codigo) && u.getCodigoRecuperacion() != null && u.getCodigoExpira() != null
                && u.getCodigoExpira() > System.currentTimeMillis()
                && codificador.matches(codigo.trim(), u.getCodigoRecuperacion());
        if (!valido) throw error(400, "Código inválido o vencido");
        u.setClave(codificador.encode(nuevaClave));
        u.setCodigoRecuperacion(null);
        u.setCodigoExpira(null);
        repo.save(u);
    }

    public Usuario actualizarPerfil(Long id, String nombre, String correo) {
        if (vacio(nombre) || vacio(correo)) throw error(400, "Nombre y correo son obligatorios");
        Usuario u = buscar(id);
        repo.findByCorreo(correo.trim()).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw error(409, "El correo ya está en uso");
        });
        u.setNombre(nombre.trim());
        u.setCorreo(correo.trim());
        return repo.save(u);
    }

    public void cambiarClave(Long id, String actual, String nueva) {
        if (vacio(nueva) || nueva.length() < 6) throw error(400, "La clave nueva debe tener 6 o más caracteres");
        Usuario u = buscar(id);
        if (vacio(actual) || !codificador.matches(actual, u.getClave())) throw error(401, "La clave actual no es correcta");
        u.setClave(codificador.encode(nueva));
        repo.save(u);
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> error(404, "Usuario no encontrado"));
    }

    private boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private ResponseStatusException error(int codigo, String mensaje) {
        return new ResponseStatusException(HttpStatusCode.valueOf(codigo), mensaje);
    }
}