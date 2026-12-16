package co.gloriosa;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class BusquedaService {

    private final JdbcTemplate jdbc;
    private final EmbeddingService embeddingService;

    public BusquedaService(JdbcTemplate jdbc,
                           EmbeddingService embeddingService) {
        this.jdbc = jdbc;
        this.embeddingService = embeddingService;
    }

    public List<Map<String, Object>> buscarProductos(String texto) {

        String vector = embeddingService.generarEmbedding(texto);

        String sql = """
            SELECT id_producto, nombre, descripcion, precio
            FROM productos
            WHERE disponible = TRUE
            AND embedding IS NOT NULL
            ORDER BY embedding <=> CAST(? AS vector)
            LIMIT 5
            """;

        return jdbc.queryForList(sql, vector);
    }
}