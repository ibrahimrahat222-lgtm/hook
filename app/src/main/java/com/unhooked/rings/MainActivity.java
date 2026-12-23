package com.unhooked.rings;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import com.google.android.gms.ads.*;
import com.google.android.gms.ads.interstitial.*;
import com.google.android.gms.ads.rewarded.*;
import android.webkit.WebView;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private WebView web;
    // Debug builds use Google's test units; only release builds show real ads.
    private String full_id = "ca-app-pub-4571798716927366/6135189466";
    private String reward_id = "ca-app-pub-4571798716927366/2723246423";
    private InterstitialAd full;
    private RewardedAd reward;

    private void loadFull() {
        InterstitialAd.load(this, full_id, new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
            @Override public void onAdLoaded(InterstitialAd ad) { full = ad; }
        });
    }

    private void loadReward() {
        RewardedAd.load(this, reward_id, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override public void onAdLoaded(RewardedAd ad) { reward = ad; }
        });
    }

    private void hint() { web.evaluateJavascript("showHint()", null); }

    // Called from the game's JavaScript
    private class Bridge {
        @JavascriptInterface public void interstitial() {
            runOnUiThread(() -> {
                if (full != null) { full.show(MainActivity.this); full = null; }
                loadFull();
            });
        }
        @JavascriptInterface public void rewardedHint() {
            runOnUiThread(() -> {
                if (reward == null) { hint(); loadReward(); return; } // no ad: free hint
                reward.show(MainActivity.this, item -> hint());
                reward = null;
                loadReward();
            });
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF27B4FF);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true); // saves the level
        root.addView(web);
        web.addJavascriptInterface(new Bridge(), "Android");
        // Child-directed, G-rated ads only. Set before loading any ad.
        MobileAds.setRequestConfiguration(MobileAds.getRequestConfiguration().toBuilder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build());
        MobileAds.initialize(this, status -> {});
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            full_id = "ca-app-pub-3940256099942544/1033173712";
            reward_id = "ca-app-pub-3940256099942544/5224354917";
        }
        loadFull();
        loadReward();
        // Keep the game clear of the status and navigation bars
        root.setOnApplyWindowInsetsListener((v, i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
        });
        setContentView(root);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
}
