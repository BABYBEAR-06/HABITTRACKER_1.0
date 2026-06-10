// data/remote/GeminiRequest.java
package com.PUCE.habittracker.data.remote;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Cuerpo de la petición POST a Gemini.
 * Estructura: { contents: [{ role, parts: [{ text }] }], generationConfig: {...} }
 */
public class GeminiRequest {

    @SerializedName("contents")
    private final List<Content> contents;

    @SerializedName("generationConfig")
    private final GenerationConfig generationConfig;

    public GeminiRequest(List<Content> contents, GenerationConfig generationConfig) {
        this.contents         = contents;
        this.generationConfig = generationConfig;
    }

    // Constructor con config por defecto
    public GeminiRequest(List<Content> contents) {
        this(contents, new GenerationConfig(0.85f, 512));
    }

    // ── Clases internas ───────────────────────────────────────────

    public static class Content {
        @SerializedName("role")
        private final String role;

        @SerializedName("parts")
        private final List<Part> parts;

        public Content(String role, List<Part> parts) {
            this.role  = role;
            this.parts = parts;
        }
    }

    public static class Part {
        @SerializedName("text")
        private final String text;

        public Part(String text) {
            this.text = text;
        }
    }

    public static class GenerationConfig {
        @SerializedName("temperature")
        private final float temperature;

        @SerializedName("maxOutputTokens")
        private final int maxOutputTokens;

        public GenerationConfig(float temperature, int maxOutputTokens) {
            this.temperature    = temperature;
            this.maxOutputTokens = maxOutputTokens;
        }
    }
}