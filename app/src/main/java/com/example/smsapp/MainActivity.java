package com.example.smsapp;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

// 🔹 Import AdMob SDK
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.AdListener;

// 🔹 For Interstitial
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.FullScreenContentCallback;
import androidx.annotation.NonNull;

public class MainActivity extends AppCompatActivity {

    private static final int SMS_PERMISSION_CODE = 100;
    private static final String PREFS_NAME = "SMSAppPrefs";
    private static final String KEY_CHAT = "chat_history";
    private static final String KEY_NUMBER = "saved_number";

    private EditText etPhone, etMessage;
    private Button btnSend, btnSetNumber, btnChangeNumber;
    private LinearLayout chatLayout;
    private TextView tvSavedNumber;

    private String savedNumber = "";

    // 🔹 AdMob Banner
    private AdView mAdView;

    // 🔹 Interstitial Ad
    private InterstitialAd mInterstitialAd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etPhone = findViewById(R.id.etPhone);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        chatLayout = findViewById(R.id.chatLayout);
        btnSetNumber = findViewById(R.id.btnSetNumber);
        btnChangeNumber = findViewById(R.id.btnChangeNumber);
        tvSavedNumber = findViewById(R.id.tvSavedNumber);

        // 🔹 Initialize AdMob
        MobileAds.initialize(this, initializationStatus -> {});

        // 🔹 Load Banner Ad
        mAdView = findViewById(R.id.adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        mAdView.loadAd(adRequest);

        mAdView.setAdListener(new AdListener() {
            @Override
            public void onAdLoaded() {
                Toast.makeText(MainActivity.this, "Banner Ad loaded ✅", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAdFailedToLoad(com.google.android.gms.ads.LoadAdError adError) {
                Toast.makeText(MainActivity.this, "Banner failed: " + adError.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // 🔹 Load Interstitial Ad
        loadInterstitialAd();

        // Load saved number + chat history
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        savedNumber = prefs.getString(KEY_NUMBER, "");
        loadChatHistory();

        if (!savedNumber.isEmpty()) {
            showSavedNumberUI();
        }

        // Set number
        btnSetNumber.setOnClickListener(v -> {
            String number = etPhone.getText().toString().trim();
            if (!number.isEmpty()) {
                savedNumber = number;
                prefs.edit().putString(KEY_NUMBER, savedNumber).apply();
                showSavedNumberUI();
                Toast.makeText(this, "Number saved!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Enter a valid number", Toast.LENGTH_SHORT).show();
            }
        });

        // Change number
        btnChangeNumber.setOnClickListener(v -> {
            savedNumber = "";
            prefs.edit().remove(KEY_NUMBER).apply();
            showNumberInputUI();
        });

        // Send SMS
        btnSend.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
            } else {
                sendSMS();
            }
        });
    }

    // 🔹 Load Interstitial
    private void loadInterstitialAd() {
        AdRequest adRequest = new AdRequest.Builder().build();

        InterstitialAd.load(this,
                "ca-app-pub-3940256099942544/1033173712", // ✅ Google test ID
                adRequest,
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd interstitialAd) {
                        mInterstitialAd = interstitialAd;

                        mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                            @Override
                            public void onAdDismissedFullScreenContent() {
                                mInterstitialAd = null;
                                loadInterstitialAd(); // Load next ad
                            }
                        });
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull com.google.android.gms.ads.LoadAdError loadAdError) {
                        mInterstitialAd = null;
                    }
                });
    }

    // 📌 Send SMS
    private void sendSMS() {
        String message = etMessage.getText().toString().trim();

        if (savedNumber.isEmpty()) {
            Toast.makeText(this, "Please set a number first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (message.isEmpty()) {
            Toast.makeText(this, "Enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(savedNumber, null, message, null, null);

            addMessageToChat("You: " + message, true);
            etMessage.setText("");
            saveChatHistory();
            Toast.makeText(this, "Message sent", Toast.LENGTH_SHORT).show();

            // 🔹 Show Interstitial Ad after sending
            if (mInterstitialAd != null) {
                mInterstitialAd.show(MainActivity.this);
            } else {
                loadInterstitialAd(); // Try again next time
            }

        } catch (Exception e) {
            Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // 📌 Add message to chat
    public void addMessageToChat(String text, boolean isSent) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextSize(16f);
        textView.setPadding(20, 20, 20, 20);

        if (isSent) {
            textView.setBackgroundColor(0xFFBBDEFB); // Blue for sent
            textView.setTextAlignment(TextView.TEXT_ALIGNMENT_VIEW_END);
        } else {
            textView.setBackgroundColor(0xFFC8E6C9); // Green for received
            textView.setTextAlignment(TextView.TEXT_ALIGNMENT_VIEW_START);
        }

        chatLayout.addView(textView);
    }

    // 📌 Save chat history
    private void saveChatHistory() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chatLayout.getChildCount(); i++) {
            TextView tv = (TextView) chatLayout.getChildAt(i);
            boolean isSent = (tv.getTextAlignment() == TextView.TEXT_ALIGNMENT_VIEW_END);
            sb.append(isSent ? "SENT::" : "RECEIVED::")
                    .append(tv.getText().toString())
                    .append("##END##");
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_CHAT, sb.toString()).apply();
    }

    // 📌 Load chat history
    private void loadChatHistory() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedChat = prefs.getString(KEY_CHAT, "");
        if (!savedChat.isEmpty()) {
            String[] messages = savedChat.split("##END##");
            for (String msg : messages) {
                if (!msg.trim().isEmpty()) {
                    boolean isSent = msg.startsWith("SENT::");
                    String text = msg.replaceFirst("SENT::", "")
                            .replaceFirst("RECEIVED::", "");
                    addMessageToChat(text, isSent);
                }
            }
        }
    }

    // 📌 Show saved number UI
    private void showSavedNumberUI() {
        etPhone.setVisibility(View.GONE);
        btnSetNumber.setVisibility(View.GONE);
        tvSavedNumber.setVisibility(View.VISIBLE);
        btnChangeNumber.setVisibility(View.VISIBLE);
        tvSavedNumber.setText("Sending to: " + savedNumber);
    }

    // 📌 Show number input UI
    private void showNumberInputUI() {
        etPhone.setVisibility(View.VISIBLE);
        btnSetNumber.setVisibility(View.VISIBLE);
        tvSavedNumber.setVisibility(View.GONE);
        btnChangeNumber.setVisibility(View.GONE);
    }
}
