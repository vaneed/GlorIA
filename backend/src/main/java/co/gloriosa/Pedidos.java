package co.gloriosa;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;
import static co.gloriosa.Menu.validar;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
public class Pedidos {

    private final MenuService menuService;
    private final PedidoService pedidoService;
    private final Asistente asistente;

    @Value("${admin.clave}")
    private String clave;

    public Pedidos(MenuService menuService,
                   PedidoService pedidoService,
                   Asistente asistente) {

        this.menuService = menuService;
        this.pedidoService = pedidoService;
        this.asistente = asistente;
    }

    @GetMapping("/menu")
    public Menu menu() {
        return menuService.obtenerMenu();
    }

    @PostMapping("/asistente")
    public Object sugerir(
            @RequestBody Map<String, String> consulta) {

        String texto = consulta.get("texto");

        validar(texto != null
                && !texto.isBlank()
                && texto.length() <= 500);

        return asistente.consultar(
                texto,
                menuService.obtenerMenu()
        );
    }

    @PostMapping("/pedidos")
    public Pedido confirmar(@RequestBody Solicitud s) {

        validar(s.codigo() != null);

        validar(s.nombre() != null
                && !s.nombre().isBlank()
                && s.nombre().length() <= 80);

        validar(s.telefono() != null
                && s.telefono().matches("[0-9]{10}"));

        validar(s.direccion() != null
                && s.direccion().length() <= 150);

        validar(!s.domicilio() || !s.direccion().isBlank());

        Menu menu = menuService.obtenerMenu();

        menu.calcular(s.items());

        return pedidoService.guardar(s, menu);
    }

    @GetMapping("/pedidos/{id}")
    public Map<String, String> estado(
            @PathVariable UUID id) {

        return Map.of("estado", pedidoService.estado(id));
    }

    private void autorizar(String valor) {

        if (clave.isBlank() || !clave.equals(valor)) {
            throw new ResponseStatusException(UNAUTHORIZED);
        }
    }

    @GetMapping("/pedidos")
    public List<Pedido> listar(
            @RequestHeader("X-Admin") String valor) {

        autorizar(valor);

        return pedidoService.listar();
    }

    @PutMapping("/pedidos/{id}")
    public void cambiar(
            @RequestHeader("X-Admin") String valor,
            @PathVariable UUID id,
            @RequestParam String estado) {

        autorizar(valor);

        validar(List.of(
                "Recibido",
                "En preparación",
                "Listo",
                "En camino",
                "Entregado",
                "Cancelado"
        ).contains(estado));

        pedidoService.cambiar(id, estado);
    }
}