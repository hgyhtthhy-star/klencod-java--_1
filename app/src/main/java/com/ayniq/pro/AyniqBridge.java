package com.ayniq.pro;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Authenticator;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;

public class AyniqBridge {

    private static final String BASE_URL = "https://api.ayniq.app";
    private static final String PREFS_NAME = "ayniq_pro_v6_prefs";
    private static final String KEY_SESSIONS = "sessions_json";
    private static final String KEY_RECORDS = "booking_records_json";
    private static final String KEY_FIREBASE_TOKEN = "firebase_token";
    private static final String KEY_PROXY_URL = "proxy_url";
    private static final String KEY_PROXY_ENABLED = "proxy_enabled";

    private static final String DEFAULT_FIREBASE_TOKEN =
            "eyJraWQiOiJrMnhhbUEiLCJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIxOjY5NDAyODM2NTk0NzphbmRyb2lkOjllMGRlYTdmMWNlYzZkMjFiMzcyZGUiLCJhdWQiOlsicHJvamVjdHMvNjk0MDI4MzY1OTQ3IiwicHJvamVjdHMvYXluaXEtYzExZmMiXSwicHJvdmlkZXIiOiJwbGF5X2ludGVncml0eSIsImlzcyI6Imh0dHBzOi8vZmlyZWJhc2VhcHBjaGVjay5nb29nbGVhcGlzLmNvbS82OTQwMjgzNjU5NDciLCJleHAiOjE3ODQ3OTQ5MjUsImlhdCI6MTc4NDc5MTMyNSwianRpIjoiTnhGS1Itb3B6dDVWZXZaOGVJaGZHRDdCNVFSOFJObGVyaHQxNUhCek1sYyJ9.4PsSHun88RpL66T7dbc9fy7_EIMAcYPjFiEhwDWohPMk1tK02L7BCYNoF6YlvUD9ZwzoaVWsNY4YARLUSKcjT6ah8eeESW9nxv87DBODHaxUaaqtZCz_X_QvDVSHJyws9Qkrcp91sgEmsuWPRUq_Yo5gPGrVV4H2PNsve2aU5eB6CoraZXG1PVpEvT4g56LwKpwv60_thdaJFeqJABf7jiDYb3iMq46bbrS46ZA7IBja8UerjSuWGd9ApKawxcYG8FrRiUH89JqY-gyG9T-KFAfK_GQhFDo-EXhT7MuPksV2fmA0ikw7qBg-T7VPy6EnZHYA1XZF74Mur-AKJ6YGPvgo3TvFV5Ck-BX1wy8jccjlJoq6YrVrbLVxXGZ6VI4xBT2XWr8lVyvDHHSd35gpfwaCG3m1yMeMbxrftwiW3C99y4hOvgkIi1dMeNsgq-DwFuBr6vyP-Xav0lsPGItVAPty9bE00fwk89nstr1aop5EBxXwMc5f1cLpMH5a2qkr";

    private final Activity activity;
    private final WebView webView;
    private final SharedPreferences prefs;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public AyniqBridge(Activity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
        this.prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!prefs.contains(KEY_FIREBASE_TOKEN)) {
            prefs.edit().putString(KEY_FIREBASE_TOKEN, DEFAULT_FIREBASE_TOKEN).apply();
        }
        if (!prefs.contains(KEY_SESSIONS)) {
            prefs.edit().putString(KEY_SESSIONS, "{}").apply();
        }
        if (!prefs.contains(KEY_RECORDS)) {
            prefs.edit().putString(KEY_RECORDS, "[]").apply();
        }
    }

    @JavascriptInterface
    public String getInitialState() {
        try {
            JSONObject obj = new JSONObject();
            obj.put("sessions", new JSONObject(prefs.getString(KEY_SESSIONS, "{}")));
            obj.put("records", new JSONArray(prefs.getString(KEY_RECORDS, "[]")));
            obj.put("firebase_token", prefs.getString(KEY_FIREBASE_TOKEN, DEFAULT_FIREBASE_TOKEN));
            obj.put("proxy_url", prefs.getString(KEY_PROXY_URL, ""));
            obj.put("proxy_enabled", prefs.getBoolean(KEY_PROXY_ENABLED, false));
            return obj.toString();
        } catch (Exception e) {
            return "{\"sessions\":{},\"records\":[],\"firebase_token\":\"\",\"proxy_url\":\"\",\"proxy_enabled\":false}";
        }
    }

    @JavascriptInterface
    public void saveSessions(String sessionsJson) {
        try {
            JSONObject validated = new JSONObject(sessionsJson);
            prefs.edit().putString(KEY_SESSIONS, validated.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    @JavascriptInterface
    public void saveRecords(String recordsJson) {
        try {
            JSONArray validated = new JSONArray(recordsJson);
            prefs.edit().putString(KEY_RECORDS, validated.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    @JavascriptInterface
    public void saveSettings(String firebaseToken, String proxyUrl, boolean proxyEnabled) {
        prefs.edit()
                .putString(KEY_FIREBASE_TOKEN, firebaseToken != null ? firebaseToken.trim() : "")
                .putString(KEY_PROXY_URL, proxyUrl != null ? proxyUrl.trim() : "")
                .putBoolean(KEY_PROXY_ENABLED, proxyEnabled)
                .apply();
    }

    @JavascriptInterface
    public void copyToClipboard(String text) {
        activity.runOnUiThread(() -> {
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("AYNIQ_PRO", text));
                Toast.makeText(activity, "تم النسخ إلى الحافظة", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @JavascriptInterface
    public void openTelegram(String username) {
        activity.runOnUiThread(() -> {
            try {
                String clean = username.replace("@", "").trim();
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/" + clean));
                activity.startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(activity, "تعذر فتح تليجرام", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @JavascriptInterface
    public void showToast(String msg) {
        activity.runOnUiThread(() -> Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show());
    }

    @JavascriptInterface
    public void apiRequest(final String callbackId, final String method, final String pathOrUrl,
                           final String token, final String body, final String contentType,
                           final boolean useProxy) {
        executor.execute(() -> {
            JSONObject result = new JSONObject();
            HttpURLConnection conn = null;
            try {
                String targetUrl = pathOrUrl.startsWith("http") ? pathOrUrl : (BASE_URL + pathOrUrl);
                URL url = new URL(targetUrl);

                Proxy proxy = Proxy.NO_PROXY;
                Authenticator.setDefault(null);
                if (useProxy && prefs.getBoolean(KEY_PROXY_ENABLED, false)) {
                    String pUrl = prefs.getString(KEY_PROXY_URL, "").trim();
                    if (!pUrl.isEmpty()) {
                        if (!pUrl.contains("://")) {
                            pUrl = "http://" + pUrl;
                        }
                        URI uri = new URI(pUrl);
                        String host = uri.getHost();
                        int port = uri.getPort();
                        String userInfo = uri.getUserInfo();
                        if (host != null && port > 0) {
                            proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(host, port));
                            if (userInfo != null && userInfo.contains(":")) {
                                final String[] parts = userInfo.split(":", 2);
                                System.setProperty("jdk.http.auth.tunneling.disabledSchemes", "");
                                Authenticator.setDefault(new Authenticator() {
                                    @Override
                                    protected PasswordAuthentication getPasswordAuthentication() {
                                        return new PasswordAuthentication(parts[0], parts[1].toCharArray());
                                    }
                                });
                            }
                        }
                    }
                }

                conn = (HttpURLConnection) url.openConnection(proxy);
                conn.setRequestMethod(method);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(12000);
                conn.setUseCaches(false);

                if (targetUrl.startsWith(BASE_URL)) {
                    String fbToken = prefs.getString(KEY_FIREBASE_TOKEN, DEFAULT_FIREBASE_TOKEN);
                    conn.setRequestProperty("User-Agent", "com.moi.ayniq 1.11.21");
                    conn.setRequestProperty("Accept", "application/json");
                    conn.setRequestProperty("Accept-Encoding", "gzip");
                    conn.setRequestProperty("timezone", "Asia/Baghdad");
                    conn.setRequestProperty("accept-language", "ar-IQ");
                    conn.setRequestProperty("device-id", "TP1A.220624.014");
                    conn.setRequestProperty("x-firebase-messaging-token",
                            "e6roXU6aSduc0W0CcTDcsK:APA91bHsBElbzqMG3LJe-zF-yKkAqu0p2ilXaTMFYxsIvIfVf3zicDx8t930Hn98PTfTNtxZ6Zr1eqtM-2jW1dUKFkzN8yjj-wvxnT76JQufl0NyVrwuX4c");
                    conn.setRequestProperty("x-firebase-installations-id", "e6roXU6aSduc0W0CcTDcsK");
                    conn.setRequestProperty("x-firebase-appcheck", fbToken);
                    if (token != null && !token.isEmpty()) {
                        conn.setRequestProperty("Authorization", "Bearer " + token);
                    }
                }

                if ("POST".equalsIgnoreCase(method) && body != null) {
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type",
                            (contentType != null && !contentType.isEmpty())
                                    ? contentType
                                    : "application/x-www-form-urlencoded; charset=UTF-8");
                    byte[] out = body.getBytes(StandardCharsets.UTF_8);
                    conn.setFixedLengthStreamingMode(out.length);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(out);
                    }
                }

                int status = conn.getResponseCode();
                InputStream is = (status >= 200 && status < 400) ? conn.getInputStream() : conn.getErrorStream();
                String respText = "";
                if (is != null) {
                    String encoding = conn.getContentEncoding();
                    if ("gzip".equalsIgnoreCase(encoding)) {
                        is = new GZIPInputStream(is);
                    }
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();
                    respText = sb.toString();
                }

                result.put("ok", status >= 200 && status < 300);
                result.put("status", status);
                result.put("body", respText);
            } catch (Exception e) {
                try {
                    result.put("ok", false);
                    result.put("status", 0);
                    result.put("error", e.getMessage() != null ? e.getMessage() : "خطأ في الاتصال");
                } catch (Exception ignored) {
                }
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }

            final String payloadStr = JSONObject.quote(result.toString());
            activity.runOnUiThread(() -> {
                if (webView != null) {
                    webView.evaluateJavascript(
                            "window.__onNativeResponse && window.__onNativeResponse(" + JSONObject.quote(callbackId) + "," + payloadStr + ");",
                            null
                    );
                }
            });
        });
    }
}
