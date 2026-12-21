package ir.postlabels.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.*;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/** مرورگر داخل برنامه برای رهگیری مرسوله؛ فقط دامنه‌ی tracking.post.ir را داخل خودش باز می‌کند. */
public class TrackActivity extends Activity {
    private WebView web;
    private ProgressBar bar;
    private String code, httpsUrl, httpUrl;
    private boolean triedHttp = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        code = getIntent().getStringExtra("code");
        if (code == null || !code.matches("[0-9A-Za-z]{10,30}")) { finish(); return; }
        httpsUrl = "https://tracking.post.ir/?id=" + code;
        httpUrl = "http://tracking.post.ir/?id=" + code;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(Color.parseColor("#1e40af"));
        top.setPadding(16, 8, 16, 8);

        Button close = new Button(this);
        close.setText("بستن");
        close.setOnClickListener(v -> finish());
        TextView title = new TextView(this);
        title.setText("رهگیری مرسوله");
        title.setTextColor(Color.WHITE);
        title.setTextSize(16);
        title.setPadding(16, 0, 16, 0);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        Button ext = new Button(this);
        ext.setText("مرورگر");
        ext.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(httpsUrl))); } catch (Exception ignored) {}
        });
        top.addView(close);
        top.addView(title, tp);
        top.addView(ext);

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String h = u.getHost() == null ? "" : u.getHost();
                if (h.equals("post.ir") || h.endsWith(".post.ir")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (!r.isForMainFrame()) return;
                if (!triedHttp) { triedHttp = true; v.loadUrl(httpUrl); return; }
                Toast.makeText(TrackActivity.this, "صفحه‌ی رهگیری باز نشد. اینترنت را بررسی کنید یا «مرورگر» را بزنید.", Toast.LENGTH_LONG).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p);
                bar.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            }
        });

        root.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 8));
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        if (b == null) web.loadUrl(httpsUrl); else web.restoreState(b);
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); if (web != null) web.saveState(out); }
    @Override public void onBackPressed() { if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
    @Override protected void onDestroy() { if (web != null) { web.destroy(); } super.onDestroy(); }
}
