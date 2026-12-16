package co.gloriosa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
public class Gloriosa {

    public static void main(String[] args) {
        SpringApplication.run(Gloriosa.class, args);
    }

    @Bean
    public CommandLineRunner generarEmbeddings(
            JdbcTemplate jdbc,
            EmbeddingService embeddingService) {

        return args -> {

            String sql = "SELECT id_producto, nombre, descripcion " +
                    "FROM productos WHERE embedding IS NULL " +
                    "ORDER BY id_producto";

            var productos = jdbc.queryForList(sql);

            for (var producto : productos) {

                Integer id = (Integer) producto.get("id_producto");
                String nombre = (String) producto.get("nombre");
                String descripcion = (String) producto.get("descripcion");

                String texto = nombre + " " + descripcion;

                try {
                    String vector = embeddingService.generarEmbedding(texto);

                    jdbc.update(
                            "UPDATE productos SET embedding = CAST(? AS vector) " +
                                    "WHERE id_producto = ?",
                            vector, id
                    );

                    System.out.println("Embedding guardado: " + nombre);

                    Thread.sleep(1000);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.out.println("Error al procesar: " + nombre);
                    System.out.println(e.getClass().getSimpleName());
                    break;
                }
            }

            System.out.println("Proceso de embeddings finalizado");
        };
    }

}