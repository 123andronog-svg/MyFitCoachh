package com.example.myfitcoach.exercise;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiExercise extends BasicExercise {

    private String aiExplanation;

    public interface AiExerciseCallback {
        void onSuccess(AiExercise aiExercise);
        void onError(Exception e);
    }

    public AiExercise() {
        super();
    }

    public AiExercise(String exName, String targetMuscle, String video, int sets, int reps, int strengthOrCardio, String aiExplanation) {
        super(exName, targetMuscle, video, sets, reps, strengthOrCardio);
        this.aiExplanation = aiExplanation;
    }

    public String getAiExplanation() {
        return aiExplanation;
    }

    public void setAiExplanation(String aiExplanation) {
        this.aiExplanation = aiExplanation;
    }

    /**
     * Asks Gemini to decide the most efficient exercise for the target muscle,
     * and saves the result directly into this AiExercise object.
     *
     * @param apiKey       Gemini API key
     * @param targetMuscle Target muscle group (e.g. "Chest", "Biceps", "Quads")
     * @param callback     Callback for async result
     */
    public void fetchFromGemini(String apiKey, String targetMuscle, AiExerciseCallback callback) {
        fetchFromGemini(apiKey, targetMuscle, null, callback);
    }

    /**
     * Asks Gemini to decide the most efficient exercise for the target muscle given a user goal,
     * and saves the result directly into this AiExercise object.
     *
     * @param apiKey       Gemini API key
     * @param targetMuscle Target muscle group
     * @param userGoal     User's fitness goal (optional, e.g., "Hypertrophy", "Fat Loss")
     * @param callback     Callback for async result
     */
    public void fetchFromGemini(String apiKey, String targetMuscle, String userGoal, AiExerciseCallback callback) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final AiExercise result = askGeminiSync(apiKey, targetMuscle, userGoal);

                    // Save properties into this object
                    exName = result.getExName();
                    AiExercise.this.targetMuscle = result.getTargetMuscle();
                    video = result.getVideo();
                    sets = result.getSets();
                    reps = result.getReps();
                    strengthOrCardio = result.getStrengthOrCardio();
                    aiExplanation = result.getAiExplanation();

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                callback.onSuccess(AiExercise.this);
                            }
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                callback.onError(e);
                            }
                        }
                    });
                } finally {
                    executor.shutdown();
                }
            }
        });
    }

    /**
     * Static helper method to ask Gemini and return a newly created AiExercise object.
     */
    public static void askGeminiForTargetMuscle(String apiKey, String targetMuscle, AiExerciseCallback callback) {
        askGeminiForTargetMuscle(apiKey, targetMuscle, null, callback);
    }

    /**
     * Static helper method to ask Gemini with user goal and return a newly created AiExercise object.
     */
    public static void askGeminiForTargetMuscle(String apiKey, String targetMuscle, String userGoal, AiExerciseCallback callback) {
        AiExercise exercise = new AiExercise();
        exercise.fetchFromGemini(apiKey, targetMuscle, userGoal, callback);
    }

    /**
     * Synchronous call to Gemini API using HttpURLConnection.
     */
    private static AiExercise askGeminiSync(String apiKey, String targetMuscle, String userGoal) throws Exception {
        String endpointUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + apiKey;

        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("You are an expert fitness coach. ");
        promptBuilder.append("Determine the single most efficient and proper exercise for the target muscle: '").append(targetMuscle).append("'. ");
        if (userGoal != null && !userGoal.trim().isEmpty()) {
            promptBuilder.append("Consider the user's fitness goal: '").append(userGoal).append("'. ");
        }
        promptBuilder.append("Respond STRICTLY in JSON format without any markdown wrappers or additional text outside the JSON object. ")
                .append("The JSON object must contain the following keys:\n")
                .append("{\n")
                .append("  \"exName\": \"String (Name of the exercise)\",\n")
                .append("  \"targetMuscle\": \"String (Target muscle)\",\n")
                .append("  \"video\": \"String (Search URL or video reference for the exercise)\",\n")
                .append("  \"sets\": int,\n")
                .append("  \"reps\": int,\n")
                .append("  \"strengthOrCardio\": int (1 for Strength, 2 for Cardio),\n")
                .append("  \"aiExplanation\": \"String (Detailed explanation of why this exercise is most efficient and proper for the target muscle)\"\n")
                .append("}");

        JSONObject promptObject = new JSONObject();
        JSONArray contentsArray = new JSONArray();
        JSONObject contentObject = new JSONObject();
        JSONArray partsArray = new JSONArray();
        JSONObject partObject = new JSONObject();

        partObject.put("text", promptBuilder.toString());
        partsArray.put(partObject);
        contentObject.put("parts", partsArray);
        contentsArray.put(contentObject);
        promptObject.put("contents", contentsArray);

        byte[] requestBody = promptObject.toString().getBytes(StandardCharsets.UTF_8);

        URL url = new URL(endpointUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setDoOutput(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(requestBody);
        }

        int responseCode = conn.getResponseCode();
        InputStream is = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();

        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder responseBuilder = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            responseBuilder.append(line);
        }
        reader.close();

        if (responseCode < 200 || responseCode >= 300) {
            throw new Exception("Gemini API Error (" + responseCode + "): " + responseBuilder.toString());
        }

        JSONObject responseJson = new JSONObject(responseBuilder.toString());
        JSONArray candidates = responseJson.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new Exception("Gemini returned empty response candidates.");
        }

        JSONObject firstCandidate = candidates.getJSONObject(0);
        JSONObject content = firstCandidate.optJSONObject("content");
        if (content == null) {
            throw new Exception("Invalid response structure from Gemini.");
        }

        JSONArray parts = content.optJSONArray("parts");
        if (parts == null || parts.length() == 0) {
            throw new Exception("No text parts in Gemini response.");
        }

        String rawText = parts.getJSONObject(0).optString("text", "").trim();

        // Strip markdown fences if present
        if (rawText.startsWith("```json")) {
            rawText = rawText.substring(7);
        } else if (rawText.startsWith("```")) {
            rawText = rawText.substring(3);
        }
        if (rawText.endsWith("```")) {
            rawText = rawText.substring(0, rawText.length() - 3);
        }
        rawText = rawText.trim();

        JSONObject exerciseJson = new JSONObject(rawText);

        String exName = exerciseJson.optString("exName", "Exercise");
        String resMuscle = exerciseJson.optString("targetMuscle", targetMuscle);
        String video = exerciseJson.optString("video", "");
        int sets = exerciseJson.optInt("sets", 3);
        int reps = exerciseJson.optInt("reps", 10);
        int strengthOrCardio = exerciseJson.optInt("strengthOrCardio", 1);
        String explanation = exerciseJson.optString("aiExplanation", "");

        return new AiExercise(exName, resMuscle, video, sets, reps, strengthOrCardio, explanation);
    }

    @NonNull
    @Override
    public String toString() {
        return "AiExercise{" +
                "exName='" + exName + '\'' +
                ", targetMuscle='" + targetMuscle + '\'' +
                ", video='" + video + '\'' +
                ", sets=" + sets +
                ", reps=" + reps +
                ", strengthOrCardio=" + strengthOrCardio +
                ", aiExplanation='" + aiExplanation + '\'' +
                '}';
    }
}
