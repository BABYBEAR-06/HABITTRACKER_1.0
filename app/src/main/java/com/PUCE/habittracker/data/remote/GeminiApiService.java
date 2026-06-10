// data/remote/GeminiApiService.java
package com.PUCE.habittracker.data.remote;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Contrato Retrofit para la API de Gemini.
 * Usamos Call<> en lugar de suspend porque el proyecto es Java puro.
 */
public interface GeminiApiService {

    @POST("v1beta/models/gemini-1.5-flash:generateContent")
    Call<GeminiResponse> generateContent(
            @Query("key") String apiKey,
            @Body GeminiRequest request
    );
}