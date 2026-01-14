package com.flashcard.service;

import com.flashcard.dto.FlashcardResponse;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class FlashcardServiceImpl implements FlashcardService {

    @Value("${gemini.api.key:}")
    private String defaultApiKey;

    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent";

    private final OkHttpClient httpClient;
    private final Gson gson;

    public FlashcardServiceImpl() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();
    }

    @Override
    public FlashcardResponse generateFlashcards(MultipartFile file, String apiKey) throws Exception {
        // Determine which API key to use
        String key = (apiKey != null && !apiKey.isBlank()) ? apiKey : defaultApiKey;

        if (key == null || key.isBlank()) {
            return new FlashcardResponse("API key is required");
        }

        // Extract text from PDF
        String pdfText = extractTextFromPdf(file);

        if (pdfText == null || pdfText.isBlank()) {
            return new FlashcardResponse("No text found in PDF");
        }

        // Limit text to prevent token overflow (roughly 15000 chars like Python
        // version)
        if (pdfText.length() > 15000) {
            pdfText = pdfText.substring(0, 15000);
        }

        // Generate flashcards using Gemini
        String geminiResponse = callGeminiApi(key, pdfText);

        // Parse flashcards from response
        List<String> cards = parseFlashcards(geminiResponse);

        return new FlashcardResponse(cards);
    }

    private String extractTextFromPdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String callGeminiApi(String apiKey, String pdfText) throws IOException {
        String prompt = String.format("""
                Create 20 simple flashcards from this text.
                Format each as: Q: question | A: answer
                One flashcard per line. Keep it simple.

                Text:
                %s
                """, pdfText);

        // Build request body
        JsonObject requestBody = new JsonObject();
        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();

        part.addProperty("text", prompt);
        parts.add(part);
        content.add("parts", parts);
        contents.add(content);
        requestBody.add("contents", contents);

        // Make API call
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json"));

        Request request = new Request.Builder()
                .url(GEMINI_API_URL + "?key=" + apiKey)
                .post(body)
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Gemini API error: " + response.code() + " - " + response.message());
            }

            String responseBody = response.body().string();
            return extractTextFromGeminiResponse(responseBody);
        }
    }

    private String extractTextFromGeminiResponse(String responseJson) {
        try {
            JsonObject response = gson.fromJson(responseJson, JsonObject.class);
            JsonArray candidates = response.getAsJsonArray("candidates");

            if (candidates != null && candidates.size() > 0) {
                JsonObject candidate = candidates.get(0).getAsJsonObject();
                JsonObject content = candidate.getAsJsonObject("content");
                JsonArray parts = content.getAsJsonArray("parts");

                if (parts != null && parts.size() > 0) {
                    return parts.get(0).getAsJsonObject().get("text").getAsString();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    private List<String> parseFlashcards(String response) {
        List<String> cards = new ArrayList<>();

        if (response == null || response.isBlank()) {
            return cards;
        }

        String[] lines = response.split("\n");
        for (String line : lines) {
            line = line.trim();
            if (line.contains("Q:") && line.contains("A:")) {
                cards.add(line);
            }
        }

        return cards;
    }
}
