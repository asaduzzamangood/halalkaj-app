package com.halalkaj.app;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private LinearLayout noInternetLayout;
    private AdView mAdView;
    private InterstitialAd mInterstitialAd;
    private int navigationCounter = 0;

    private static final String HOME_URL = "https://www.halalkaj.com";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Google Mobile Ads
        MobileAds.initialize(this, initializationStatus -> {});
        mAdView = findViewById(R.id.adView);
        mAdView.loadAd(new AdRequest.Builder().build());
        loadInterstitialAd();

        // Views
        webView = findViewById(R.id.webView);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        progressBar = findViewById(R.id.progressBar);
        noInternetLayout = findViewById(R.id.noInternetLayout);
        Button btnRetry = findViewById(R.id.btnRetry);

        // Smooth WebView Configuration
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:") || url.startsWith("https://wa.me")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                        return true;
                    } catch (Exception ignored) {
                    }
                }

                navigationCounter++;
                if (navigationCounter % 6 == 0 && mInterstitialAd != null) {
                    mInterstitialAd.show(MainActivity.this);
                    loadInterstitialAd();
                }
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setProgress(15);
                noInternetLayout.setVisibility(View.GONE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setProgress(100);
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    noInternetLayout.setVisibility(View.VISIBLE);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                if (newProgress >= 100) {
                    progressBar.setVisibility(View.GONE);
                }
            }
        });

        // Initial Load
        loadWebsite(HOME_URL);

        // Swipe Down to Refresh
        swipeRefresh.setColorSchemeColors(0xFF0F9D58);
        swipeRefresh.setOnRefreshListener(() -> {
            if (isNetworkAvailable()) {
                webView.reload();
            } else {
                swipeRefresh.setRefreshing(false);
                noInternetLayout.setVisibility(View.VISIBLE);
            }
        });

        btnRetry.setOnClickListener(v -> loadWebsite(HOME_URL));

        // Bottom Bar Buttons
        findViewById(R.id.navBack).setOnClickListener(v -> {
            if (webView.canGoBack()) {
                webView.goBack();
            }
        });

        findViewById(R.id.navHome).setOnClickListener(v -> loadWebsite(HOME_URL));

        findViewById(R.id.navRefresh).setOnClickListener(v -> {
            if (isNetworkAvailable()) {
                webView.reload();
            } else {
                noInternetLayout.setVisibility(View.VISIBLE);
            }
        });

        findViewById(R.id.navShare).setOnClickListener(v -> shareApp());

        findViewById(R.id.navDeveloper).setOnClickListener(v -> showDeveloperInfo());
    }

    private void loadWebsite(String url) {
        if (isNetworkAvailable()) {
            noInternetLayout.setVisibility(View.GONE);
            webView.loadUrl(url);
        } else {
            progressBar.setVisibility(View.GONE);
            noInternetLayout.setVisibility(View.VISIBLE);
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnected();
    }

    private void loadInterstitialAd() {
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(this, getString(R.string.admob_interstitial_id), adRequest,
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd interstitialAd) {
                        mInterstitialAd = interstitialAd;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        mInterstitialAd = null;
                    }
                });
    }

    private void shareApp() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Halal Kaj");
        shareIntent.putExtra(Intent.EXTRA_TEXT, "ভিজিট করুন Halal Kaj: https://www.halalkaj.com");
        startActivity(Intent.createChooser(shareIntent, "শেয়ার করুন"));
    }

    private void showDeveloperInfo() {
        new AlertDialog.Builder(this)
                .setTitle("Halal Kaj - Developer Info")
                .setMessage("App Name: Halal Kaj\n" +
                        "Website: www.halalkaj.com\n\n" +
                        "Software Developer:\nMd. Asaduzzaman ShuvoS\n" +
                        "Phone: +8801789488115\n" +
                        "Email: asaduzzamangood@gmail.com")
                .setPositiveButton("Call", (dialog, which) ->
                        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:+8801789488115"))))
                .setNeutralButton("Email", (dialog, which) ->
                        startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:asaduzzamangood@gmail.com"))))
                .setNegativeButton("Close", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mAdView != null) mAdView.resume();
    }

    @Override
    protected void onPause() {
        if (mAdView != null) mAdView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (mAdView != null) mAdView.destroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (noInternetLayout.getVisibility() == View.VISIBLE) {
            loadWebsite(HOME_URL);
        } else if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}