package co.gloriosa;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class EmbeddingService {

    @Value("${gemini.key}")
    private String apiKey;

    @Value("${gemini.embedding.modelo}")
    private String modelo;

    @Value("${gemini.embedding.dimensiones}")
    private int dimensiones;

    public String generarEmbedding(String texto) {

        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + modelo + ":embedContent";

        var cuerpo = Map.of(
                "content", Map.of(
                        "parts", List.of(
                                Map.of("text", texto)
                        )
                ),
                "outputDimensionality", dimensiones
        );

        JsonNode respuesta = RestClient.create()
                .post()
                .uri(url)
                .header("x-goog-api-key", apiKey)
                .body(cuerpo)
                .retrieve()
                .body(JsonNode.class);

        JsonNode vector = respuesta.path("embedding").path("values");

        if (!vector.isArray() || vector.size() != dimensiones) {
            throw new IllegalStateException("Embedding incorrecto");
        }

        System.out.println("Dimensiones: " + vector.size());

        return vector.toString();
    }
}