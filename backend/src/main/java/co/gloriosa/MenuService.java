package co.gloriosa;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class MenuService {

    private final JdbcTemplate jdbc;

    public MenuService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Menu obtenerMenu() {

        String sql = """
            SELECT p.id_producto, p.codigo, p.nombre,
                   p.precio, p.imagen, c.nombre AS categoria
            FROM productos p
            INNER JOIN categorias c
            ON p.id_categoria = c.id_categoria
            WHERE p.disponible = TRUE
            ORDER BY p.id_producto
            """;

        List<Producto> productos = new ArrayList<>();

        var filas = jdbc.queryForList(sql);

        for (var fila : filas) {

            int id = (Integer) fila.get("id_producto");

            String codigo = (String) fila.get("codigo");
            String nombre = (String) fila.get("nombre");
            int precio = (Integer) fila.get("precio");
            String imagen = (String) fila.get("imagen");
            String categoria = (String) fila.get("categoria");

            List<String> ingredientes = obtenerIngredientes(id);
            List<String> sabores = obtenerOpciones(id);

            if (imagen == null) {
                imagen = "";
            } else {
                imagen = imagen.replace(".webp", "");
            }

            Producto producto = new Producto(
                    codigo,
                    nombre,
                    precio,
                    ingredientes,
                    imagen,
                    categoria,
                    sabores
            );

            productos.add(producto);
        }

        return new Menu(productos, obtenerAdicionales(), 5000);
    }

    public List<String> obtenerIngredientes(int id) {

        String sql = """
            SELECT i.nombre
            FROM ingredientes i
            INNER JOIN producto_ingrediente pi
            ON i.id_ingrediente = pi.id_ingrediente
            WHERE pi.id_producto = ?
            ORDER BY i.id_ingrediente
            """;

        return jdbc.queryForList(sql, String.class, id);
    }

    public List<String> obtenerOpciones(int id) {

        String sql = """
            SELECT nombre
            FROM opciones_producto
            WHERE id_producto = ?
            ORDER BY id_opcion
            """;

        return jdbc.queryForList(sql, String.class, id);
    }

    public Map<String, Integer> obtenerAdicionales() {

        String sql = """
            SELECT nombre, precio_adicional
            FROM ingredientes
            WHERE precio_adicional > 0
            AND disponible = TRUE
            ORDER BY id_ingrediente
            """;

        Map<String, Integer> adicionales = new LinkedHashMap<>();

        var filas = jdbc.queryForList(sql);

        for (var fila : filas) {

            String nombre = (String) fila.get("nombre");
            int precio = (Integer) fila.get("precio_adicional");

            adicionales.put(nombre, precio);
        }

        return adicionales;
    }
}