package com.wattwise.ai.ai;

import android.os.Handler;
import android.os.Looper;

import com.wattwise.ai.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CLOUD AI CLIENT.
 *
 * Runs in LOCAL MODE out of the box (no key shipped). When an API key is
 * provided via local.properties (AI_API_KEY=...), the assistant sends the
 * question to a cloud LLM and labels the answer "from cloud AI".
 *
 * HOW TO ENABLE (see AI_SETUP.md):
 *   1. Create local.properties in the app module folder (git-ignored).
 *   2. Add: AI_API_KEY=sk-...  (your OpenRouter/OpenAI-compatible key)
 *   3. Rebuild. AiClient.isConfigured() becomes true automatically.
 *
 * No key is ever hardcoded here.
 */
public final class AiClient {

    /** OpenAI-compatible Chat Completions endpoint (change per provider). */
    private static final String ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";
    private static final String MODEL = "meta-llama/llama-3.3-70b-instruct";

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onAnswer(String text);

        void onError(String reason);
    }

    private AiClient() {
    }

    /** True only when a real key has been provided - never faked. */
    public static boolean isConfigured() {
        String key = BuildConfig.AI_API_KEY;
        return key != null && !key.trim().isEmpty();
    }

    /**
     * Asks the cloud model. Runs on a background executor; the callback is
     * delivered on the main thread. Falls back to onError (local mode) on
     * any failure or when no key is configured.
     */
    public static void ask(String prompt, Callback callback) {
        if (!isConfigured()) {
            MAIN.post(() -> callback.onError(
                "AI API not configured - add AI_API_KEY in local.properties "
                    + "and rebuild (see AI_SETUP.md). Using local mode instead."));
            return;
        }
        IO.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ENDPOINT);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Authorization", "Bearer " + BuildConfig.AI_API_KEY);
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);

                JSONObject body = new JSONObject();
                body.put("model", MODEL);
                JSONArray msgs = new JSONArray();
                JSONObject sys = new JSONObject();
                sys.put("role", "system");
                sys.put("content", "You are WattWise AI's energy assistant for Tunisian households. "
                    + "Answer concisely about electricity consumption, saving tips and bills. "
                    + "Be honest: estimates are not measurements.");
                msgs.put(sys);
                JSONObject user = new JSONObject();
                user.put("role", "user");
                user.put("content", prompt);
                msgs.put(user);
                body.put("messages", msgs);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes("UTF-8"));
                }

                int code = conn.getResponseCode();
                BufferedReader reader = new BufferedReader(new InputStreamReader(
                    code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream(),
                    "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                if (code < 200 || code >= 300) {
                    final String err = "Cloud call failed (HTTP " + code + "). Using local mode.";
                    MAIN.post(() -> callback.onError(err));
                    return;
                }
                JSONObject resp = new JSONObject(sb.toString());
                String reply = resp.getJSONArray("choices")
                    .getJSONObject(0).getJSONObject("message").getString("content").trim();
                MAIN.post(() -> callback.onAnswer(reply));
            } catch (Exception e) {
                final String err = "Cloud call error: " + e.getMessage() + ". Using local mode.";
                MAIN.post(() -> callback.onError(err));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }
}