package com.rktech.ghostbox;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private MessageDatabase db;
    private MessageAdapter adapter;
    private String currentFilter = "ALL";

    private TextView tvEngineBadge, tvEngineDesc, tvFeedTitle, tvEmptyState, tvStatTotal, tvCountWA, tvCountIG;
    private Button btnEnableEngine;
    private RecyclerView rvMessages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new MessageDatabase(this);

        tvEngineBadge = findViewById(R.id.tvEngineBadge);
        tvEngineDesc = findViewById(R.id.tvEngineDesc);
        tvFeedTitle = findViewById(R.id.tvFeedTitle);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        tvStatTotal = findViewById(R.id.tvStatTotal);
        tvCountWA = findViewById(R.id.tvCountWA);
        tvCountIG = findViewById(R.id.tvCountIG);
        btnEnableEngine = findViewById(R.id.btnEnableEngine);
        rvMessages = findViewById(R.id.rvMessages);

        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(db.getMessages(currentFilter));
        rvMessages.setAdapter(adapter);

        btnEnableEngine.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        });

        findViewById(R.id.btnFilterWA).setOnClickListener(v -> {
            currentFilter = currentFilter.equals("WHATSAPP") ? "ALL" : "WHATSAPP";
            refreshMessages();
        });

        findViewById(R.id.btnFilterIG).setOnClickListener(v -> {
            currentFilter = currentFilter.equals("INSTAGRAM") ? "ALL" : "INSTAGRAM";
            refreshMessages();
        });

        findViewById(R.id.btnDirectChat).setOnClickListener(v -> showDirectChatDialog());

        findViewById(R.id.btnStatusSaver).setOnClickListener(v -> {
            Toast.makeText(this, "Status Saver: Coming in v2.1 update!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnClearAll).setOnClickListener(v -> {
            db.clearAll();
            refreshMessages();
            Toast.makeText(this, "Vault cleared", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateEngineStatus();
        refreshMessages();
    }

    private void updateEngineStatus() {
        Set<String> enabled = NotificationManagerCompat.getEnabledListenerPackages(this);
        boolean isActive = enabled.contains(getPackageName());

        if (isActive) {
            tvEngineBadge.setText("● ACTIVE");
            tvEngineBadge.setTextColor(ContextCompat.getColor(this, R.color.status_emerald));
            tvEngineBadge.setBackgroundResource(R.drawable.bg_badge_emerald);
            tvEngineDesc.setText("Monitoring notifications silently offline. Deleted chats and unsent DMs are captured locally in real-time.");
            btnEnableEngine.setText("ENGINE SETTINGS");
        } else {
            tvEngineBadge.setText("● INACTIVE");
            tvEngineBadge.setTextColor(ContextCompat.getColor(this, R.color.alert_red));
            tvEngineBadge.setBackgroundResource(R.drawable.bg_badge_red);
            tvEngineDesc.setText("Enable notification access to silently capture WhatsApp deleted & Instagram unsent messages.");
            btnEnableEngine.setText("ACTIVATE ENGINE");
        }
    }

    private void refreshMessages() {
        tvFeedTitle.setText("CAPTURED STREAM (" + currentFilter + ")");
        int total = db.getCount("ALL");
        int wa = db.getCount("WHATSAPP");
        int ig = db.getCount("INSTAGRAM");

        tvStatTotal.setText("⚡ Vaulted: " + total);
        tvCountWA.setText(wa + " Logs");
        tvCountIG.setText(ig + " Unsent");

        List<MessageItem> list = db.getMessages(currentFilter);
        adapter.updateData(list);
        if (list.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvMessages.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvMessages.setVisibility(View.VISIBLE);
        }
    }

    private void showDirectChatDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_direct_chat, null);
        EditText etPhone = view.findViewById(R.id.etPhone);
        EditText etMessage = view.findViewById(R.id.etMessage);

        new AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("OPEN CHAT", (d, w) -> {
                    String phone = etPhone.getText().toString().replaceAll("[^0-9]", "");
                    String msg = etMessage.getText().toString().trim();
                    if (phone.length() < 10) {
                        Toast.makeText(this, "Enter valid phone number", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String url = "https://wa.me/" + phone + (msg.isEmpty() ? "" : "?text=" + Uri.encode(msg));
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }
}
