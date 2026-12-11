package cl.induztek.ms_usuarios.controlador;

import cl.induztek.ms_usuarios.modelo.Usuario;
import cl.induztek.ms_usuarios.repositorio.UsuarioRepositorio;
import cl.induztek.ms_usuarios.servicio.UsuarioServicio;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/usuarios")
public class UsuarioControlador {

    private final UsuarioRepositorio repo;
    private final UsuarioServicio servicio;

    public UsuarioControlador(UsuarioRepositorio repo, UsuarioServicio servicio) {
        this.repo = repo;
        this.servicio = servicio;
    }

    @GetMapping
    public List<Usuario> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Usuario> obtener(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Usuario crear(@RequestBody Usuario usuario) {
        return servicio.crear(usuario);
    }

    @PutMapping("/{id}")
    public Usuario actualizar(@PathVariable Long id, @RequestBody Usuario usuario) {
        return servicio.actualizar(id, usuario);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<Usuario> login(@RequestBody Map<String, String> datos) {
        return servicio.login(datos.get("correo"), datos.get("clave"))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(401).build());
    }

    @PostMapping("/registro")
    public Usuario registro(@RequestBody Map<String, String> datos) {
        return servicio.registrar(datos.get("nombre"), datos.get("rut"), datos.get("correo"), datos.get("clave"));
    }

    @PostMapping("/recuperar/solicitar")
    public ResponseEntity<Void> solicitar(@RequestBody Map<String, String> datos) {
        servicio.solicitarCodigo(datos.get("correo"));
        return ResponseEntity.ok().build();
    }

    @PostMapping("/recuperar/confirmar")
    public ResponseEntity<Void> confirmar(@RequestBody Map<String, String> datos) {
        servicio.restablecer(datos.get("correo"), datos.get("codigo"), datos.get("nuevaClave"));
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/perfil")
    public Usuario perfil(@PathVariable Long id, @RequestBody Map<String, String> datos) {
        return servicio.actualizarPerfil(id, datos.get("nombre"), datos.get("correo"));
    }

    @PutMapping("/{id}/clave")
    public ResponseEntity<Void> clave(@PathVariable Long id, @RequestBody Map<String, String> datos) {
        servicio.cambiarClave(id, datos.get("actual"), datos.get("nueva"));
        return ResponseEntity.ok().build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> error(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("mensaje", String.valueOf(e.getReason())));
    }
}