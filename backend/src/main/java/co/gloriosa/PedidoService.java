package co.gloriosa;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

@Service
public class PedidoService {

    private final JdbcTemplate db;

    public PedidoService(JdbcTemplate db) {
        this.db = db;
    }

    @Transactional
    public Pedido guardar(Solicitud s, Menu menu) {

        // Evitar pedidos duplicados
        db.execute("SELECT pg_advisory_xact_lock("
                + (long) s.codigo().hashCode() + ")");

        var previos = buscar(" WHERE p.codigo = ?", s.codigo());

        if (!previos.isEmpty()) {

            Pedido previo = previos.get(0);

            if (!ordenar(previo.datos()).equals(ordenar(s))) {
                throw new ResponseStatusException(CONFLICT);
            }

            return previo;
        }

        // Calcular el total
        int envio = s.domicilio() ? menu.domicilio() : 0;
        int total = menu.calcular(s.items()) + envio;

        // Guardar cliente
        int cliente = db.queryForObject("""
            INSERT INTO clientes(nombre, telefono, direccion)
            VALUES (?, ?, ?)
            RETURNING id_cliente
            """,
                Integer.class,
                s.nombre(),
                s.telefono(),
                s.direccion()
        );

        // Guardar pedido
        int pedido = db.queryForObject("""
            INSERT INTO pedidos(
                codigo, id_cliente, tipo_entrega,
                direccion_entrega, costo_envio, total
            )
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id_pedido
            """,
                Integer.class,
                s.codigo(),
                cliente,
                s.domicilio() ? "Domicilio" : "Recogida",
                s.direccion(),
                envio,
                total
        );

        // Guardar los productos del pedido
        for (Linea linea : s.items()) {
            guardarDetalle(pedido, linea, menu);
        }

        return new Pedido(s, total, "Recibido");
    }

    // Ordenar modificaciones para comparar pedidos repetidos
    private Solicitud ordenar(Solicitud s) {

        var lineas = s.items().stream()
                .map(l -> new Linea(
                        l.id(),
                        l.cantidad(),
                        l.sabor(),
                        l.sin().stream().sorted().toList(),
                        l.extras().stream().sorted().toList()
                )).toList();

        return new Solicitud(
                s.codigo(), s.nombre(), s.telefono(),
                s.domicilio(), s.direccion(), lineas
        );
    }

    private void guardarDetalle(int pedido, Linea l, Menu menu) {

        int producto = db.queryForObject("""
            SELECT id_producto
            FROM productos
            WHERE codigo = ?
            """,
                Integer.class, l.id()
        );

        // Buscar el sabor elegido
        Integer opcion = null;

        if (!l.sabor().isEmpty()) {

            opcion = db.queryForObject("""
                SELECT id_opcion
                FROM opciones_producto
                WHERE id_producto = ? AND nombre = ?
                """,
                    Integer.class, producto, l.sabor()
            );
        }

        int subtotal = menu.calcular(List.of(l));

        int base = menu.productos().stream()
                .filter(p -> p.id().equals(l.id()))
                .findFirst()
                .orElseThrow()
                .precio();

        // Registrar detalle del pedido
        int detalle = db.queryForObject("""
            INSERT INTO detalle_pedido(
                id_pedido, id_producto, cantidad,
                precio_unitario, subtotal, id_opcion
            )
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id_detalle
            """,
                Integer.class,
                pedido,
                producto,
                l.cantidad(),
                base,
                subtotal,
                opcion
        );

        // Registrar adicionales
        for (String extra : l.extras()) {

            db.update("""
                INSERT INTO detalle_adicional(
                    id_detalle,
                    id_ingrediente,
                    precio_adicional
                )
                VALUES (?, ?, ?)
                """,
                    detalle,
                    ingrediente(extra),
                    menu.adicionales().get(extra)
            );
        }

        // Registrar ingredientes retirados
        for (String sin : l.sin()) {

            db.update("""
                INSERT INTO ingredientes_retirados(
                    id_detalle, id_ingrediente
                )
                VALUES (?, ?)
                """,
                    detalle,
                    ingrediente(sin)
            );
        }
    }

    private int ingrediente(String nombre) {

        return db.queryForObject("""
            SELECT id_ingrediente
            FROM ingredientes
            WHERE nombre = ?
            """,
                Integer.class, nombre
        );
    }

    @Transactional(readOnly = true)
    public List<Pedido> listar() {
        return buscar("");
    }

    private List<Pedido> buscar(String filtro, Object... args) {

        String sql = """
            SELECT p.*, c.nombre, c.telefono
            FROM pedidos p
            INNER JOIN clientes c USING(id_cliente)
            """ + filtro + " ORDER BY p.id_pedido";

        return db.query(sql, (r, n) -> {

            Solicitud solicitud = new Solicitud(
                    r.getObject("codigo", UUID.class),
                    r.getString("nombre"),
                    r.getString("telefono"),
                    "Domicilio".equals(r.getString("tipo_entrega")),
                    r.getString("direccion_entrega"),
                    detalles(r.getInt("id_pedido"))
            );

            return new Pedido(
                    solicitud,
                    r.getInt("total"),
                    r.getString("estado")
            );

        }, args);
    }

    private List<Linea> detalles(int pedido) {

        String sql = """
            SELECT d.*, p.codigo,
                   COALESCE(o.nombre, '') AS sabor
            FROM detalle_pedido d
            INNER JOIN productos p USING(id_producto)
            LEFT JOIN opciones_producto o
            ON o.id_opcion = d.id_opcion
            WHERE id_pedido = ?
            ORDER BY d.id_detalle
            """;

        return db.query(sql, (r, n) -> {

            int id = r.getInt("id_detalle");

            List<String> sin = db.queryForList("""
                SELECT nombre
                FROM ingredientes_retirados
                INNER JOIN ingredientes USING(id_ingrediente)
                WHERE id_detalle = ?
                ORDER BY nombre
                """,
                    String.class, id
            );

            List<String> extras = db.queryForList("""
                SELECT nombre
                FROM detalle_adicional
                INNER JOIN ingredientes USING(id_ingrediente)
                WHERE id_detalle = ?
                ORDER BY nombre
                """,
                    String.class, id
            );

            return new Linea(
                    r.getString("codigo"),
                    r.getInt("cantidad"),
                    r.getString("sabor"),
                    sin,
                    extras
            );

        }, pedido);
    }

    public String estado(UUID id) {

        var lista = db.queryForList("""
            SELECT estado
            FROM pedidos
            WHERE codigo = ?
            """,
                String.class, id
        );

        if (lista.isEmpty()) {
            throw new ResponseStatusException(NOT_FOUND);
        }

        return lista.get(0);
    }

    public void cambiar(UUID id, String estado) {

        int filas = db.update("""
            UPDATE pedidos
            SET estado = ?
            WHERE codigo = ?
            """,
                estado, id
        );

        if (filas == 0) {
            throw new ResponseStatusException(NOT_FOUND);
        }
    }
}