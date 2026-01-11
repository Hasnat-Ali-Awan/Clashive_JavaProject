package com.example.clashive.ai;

import androidx.annotation.NonNull;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.util.Random;
import java.util.UUID;

public class GroqManager {
    private static final String API_KEY = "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";
    private static final String URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.3-70b-versatile";
    private final OkHttpClient client = new OkHttpClient();

    public interface GroqCallback {
        void onSuccess(String response);
        void onFailure(Exception e);
    }

    private void makeApiCall(String systemPrompt, String userPrompt, double temperature, GroqCallback callback) {
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("model", MODEL);
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "system").put("content", systemPrompt));
            messages.put(new JSONObject().put("role", "user").put("content", userPrompt));
            jsonBody.put("messages", messages);
            jsonBody.put("temperature", temperature);
            jsonBody.put("top_p", 1.0); // Maximum variety
            jsonBody.put("presence_penalty", 0.6); // Encourage new topics
            jsonBody.put("frequency_penalty", 0.5); // Discourage repetition
        } catch (JSONException e) {
            callback.onFailure(e);
            return;
        }

        RequestBody body = RequestBody.create(
                jsonBody.toString(), MediaType.parse("application/json; charset=utf-8"));

        Request request = new Request.Builder()
                .url(URL)
                .addHeader("Authorization", "Bearer " + API_KEY)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        String content = json.getJSONArray("choices")
                                .getJSONObject(0).getJSONObject("message").getString("content");
                        callback.onSuccess(content.trim().replace("\"", ""));
                    } catch (Exception e) {
                        callback.onFailure(e);
                    }
                } else {
                    callback.onFailure(new Exception("API Error: " + response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                callback.onFailure(e);
            }
        });
    }

    public void generateGamingBio(String username, String pubgId, GroqCallback callback) {
        String systemPrompt = "You are a professional e-sports commentator. Create a short, epic, 1-line gaming bio for a PUBG player. Be creative and cool. Use only text, no emojis.";
        String userPrompt = "Generate a bio for player: " + username + " (ID: " + pubgId + ")";
        makeApiCall(systemPrompt, userPrompt, 0.8, callback);
    }

    public void generateTournamentTitle(String mode, GroqCallback callback) {
        String systemPrompt = "You are a cutting-edge gaming brand consultant. Generate a legendary, ultra-cool tournament title for a PUBG Mobile event.\n" +
                "Requirements:\n" +
                "1. Length: 1 to 3 words.\n" +
                "2. Style: Mix styles like futuristic, aggressive, mythical, or tactical.\n" +
                "3. Forbidden words: Avoid generic words like 'Tournament', 'Battle', 'Championship', 'Match', 'Game' unless paired with something incredibly unique.\n" +
                "4. Uniqueness: Ensure it sounds like a high-stakes pro event. Provide a completely fresh idea every time.\n" +
                "5. Content: Return ONLY the title text, nothing else.";
        
        String entropy = UUID.randomUUID().toString().substring(0, 8);
        String userPrompt = "Generate a legendary 1-3 word title for a '" + mode + "' event. Entropy: " + entropy;
        
        makeApiCall(systemPrompt, userPrompt, 1.2, callback); // High temperature for maximum coolness/variety
    }

    public void generateTournamentRules(String title, String mode, String description, GroqCallback callback) {
        String systemPrompt = "You are an elite tournament organizer. Generate a concise set of rules for a PUBG Mobile tournament. " +
                "Requirements: Use small bullet points, keep points very brief, and do not exceed 10 points in total. " +
                "Cover essential conduct, gameplay, and disqualification criteria. Be creative and vary the phrasing."+
                "Donot send back the seed in my description";
        long seed = System.currentTimeMillis();
        String userPrompt = "Generate unique bulleted rules for tournament: " + title + " (Mode: " + mode + "). Description context: " + description + ". Seed: " + seed;
        makeApiCall(systemPrompt, userPrompt, 0.95, callback);
    }

    public void generateTournamentDescription(String title, String mode, GroqCallback callback) {
        String systemPrompt = "You are a marketing expert for a gaming platform. Write a brief, high-energy tournament description. " +
                "Requirements: Use small bullet points, keep it punchy, and do not exceed 10 points in total. " +
                "Focus on why players should join. Use different marketing angles each time.";
        long seed = System.currentTimeMillis();
        String userPrompt = "Write a unique bulleted description for a '" + mode + "' tournament titled '" + title + "'. Variation Token: " + seed;
        makeApiCall(systemPrompt, userPrompt, 0.95, callback);
    }
}
