package org.dpdns.echoxun.rtc;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;

public final class MainActivity extends Activity {
    private static final String HOST = "114.132.103.191";
    private static final String SCHEME = "http";
    private static final String CHANNEL_ID = "rtc-chat";
    private WebView web;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(20, 20, 18));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.addJavascriptInterface(new RtcBridge(), "RTCAndroid");
        web.setWebViewClient(new LocalClient());
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            web.setOnApplyWindowInsetsListener((view, insets) -> {
                int mask = WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime();
                android.graphics.Insets edges = insets.getInsets(mask);
                view.setPadding(edges.left, edges.top, edges.right, edges.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(web);
        createNotificationChannel();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
        }
        web.loadUrl(SCHEME + "://" + HOST + "/");
    }

    @Override public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openPendingChat();
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else moveTaskToBack(true);
    }

    @Override protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "团队聊天", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("团队成员的新消息");
        channel.enableVibration(true);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    private void openPendingChat() {
        if (web == null) return;
        Intent intent = getIntent();
        if (!intent.hasExtra("teamId") || !intent.hasExtra("conversationId")) return;
        int teamId = intent.getIntExtra("teamId", 0);
        int conversationId = intent.getIntExtra("conversationId", 0);
        web.postDelayed(() -> {
            web.evaluateJavascript("window.__RTC_OPEN_CHAT__ && window.__RTC_OPEN_CHAT__(" + teamId + "," + conversationId + ")", null);
            intent.removeExtra("teamId");
            intent.removeExtra("conversationId");
        }, 350);
    }

    private final class RtcBridge {
        @JavascriptInterface
        public void showNotification(String title, String text, int teamId, int conversationId, int messageId) {
            Intent open = new Intent(MainActivity.this, MainActivity.class)
                .putExtra("teamId", teamId)
                .putExtra("conversationId", conversationId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent action = PendingIntent.getActivity(MainActivity.this, conversationId, open, flags);
            Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(MainActivity.this, CHANNEL_ID)
                : new Notification.Builder(MainActivity.this);
            builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(action)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setPriority(Notification.PRIORITY_HIGH);
            getSystemService(NotificationManager.class).notify(messageId, builder.build());
        }
    }

    private final class LocalClient extends WebViewClient {
        private boolean sameSite(Uri uri) {
            return SCHEME.equals(uri.getScheme()) && HOST.equals(uri.getAuthority());
        }

        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return !sameSite(request.getUrl());
        }

        @Override public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            openPendingChat();
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            String path = uri.getPath();
            if (!sameSite(uri) || path == null || path.contains("..")) return missing();
            if (path.startsWith("/api/") && !request.isForMainFrame()) return null;
            if (path.equals("/")) path = "/index.html";
            try {
                return new WebResourceResponse(contentType(path), "UTF-8", 200, "OK",
                    Collections.singletonMap("Cache-Control", "no-store"), getAssets().open("www" + path));
            } catch (IOException e) {
                return missing();
            }
        }

        private WebResourceResponse missing() {
            return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
        }

        private String contentType(String name) {
            if (name.endsWith(".js")) return "text/javascript";
            if (name.endsWith(".css")) return "text/css";
            if (name.endsWith(".html")) return "text/html";
            if (name.endsWith(".webp")) return "image/webp";
            if (name.endsWith(".png")) return "image/png";
            if (name.endsWith(".svg")) return "image/svg+xml";
            if (name.endsWith(".woff2")) return "font/woff2";
            return "application/octet-stream";
        }
    }
}
