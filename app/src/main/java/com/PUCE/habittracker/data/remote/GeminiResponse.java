// data/remote/GeminiResponse.java
package com.PUCE.habittracker.data.remote;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Respuesta de la API de Gemini.
 * El texto está en: candidates[0].content.parts[0].text
 */
public class GeminiResponse {

    @SerializedName("candidates")
    private List<Candidate> candidates;

    /**
     * Extrae el texto del primer candidato.
     * @return El texto generado, o null si la respuesta está vacía/malformada.
     */
    public String extractText() {
        if (candidates == null || candidates.isEmpty()) return null;
        Candidate first = candidates.get(0);
        if (first.content == null) return null;
        if (first.content.parts == null || first.content.parts.isEmpty()) return null;
        return first.content.parts.get(0).text;
    }

    // ── Clases internas ───────────────────────────────────────────

    public static class Candidate {
        @SerializedName("content")
        public Content content;
    }

    public static class Content {
        @SerializedName("parts")
        public List<Part> parts;
    }

    public static class Part {
        @SerializedName("text")
        public String text;
    }
}