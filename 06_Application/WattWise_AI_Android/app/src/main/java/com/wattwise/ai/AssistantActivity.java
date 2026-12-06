package com.wattwise.ai;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.ai.AiClient;
import com.wattwise.ai.data.AssistantEngine;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;

import java.util.ArrayList;
import java.util.List;

/**
 * AI ENERGY ASSISTANT (chat).
 *
 * The answer comes from AssistantEngine: a local rule-based engine that
 * computes replies from the user's OWN data (rooms, appliances, tariff).
 * HONESTY: the status line always says "local mode" until an AI API key
 * is configured (see AI_SETUP.md) - we never pretend a cloud AI talked
 * to the user. The conversation is saved in the SQLite database.
 */
public class AssistantActivity extends AppCompatActivity {

    private WattWiseDb db;
    private TariffStore tariffStore;

    private ListView messagesList;
    private TextView txtEmpty;
    private EditText inputQuestion;
    private final List<String[]> messages = new ArrayList<>();
    private MessagesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_assistant);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        tariffStore = TariffStore.getInstance(this);

        messagesList = findViewById(R.id.messagesList);
        txtEmpty = findViewById(R.id.txtEmpty);
        inputQuestion = findViewById(R.id.inputQuestion);
        TextView txtAiStatus = findViewById(R.id.txtAiStatus);

        // Honest status: cloud AI if a key is configured, otherwise local mode.
        if (AiClient.isConfigured()) {
            txtAiStatus.setText("Cloud AI configured - answers may come from the cloud model.");
        } else {
            txtAiStatus.setText(getString(R.string.ai_local_mode));
        }

        adapter = new MessagesAdapter();
        messagesList.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSend).setOnClickListener(v -> send());
        findViewById(R.id.btnClear).setOnClickListener(v -> {
            db.clearChat();
            messages.clear();
            adapter.notifyDataSetChanged();
            txtEmpty.setVisibility(View.VISIBLE);
            Toast.makeText(this, getString(R.string.toast_conversation_cleared),
                Toast.LENGTH_SHORT).show();
        });

        loadHistory();
    }

    /** Restores the conversation from the database. */
    private void loadHistory() {
        messages.clear();
        messages.addAll(db.getChatMessages());
        adapter.notifyDataSetChanged();
        txtEmpty.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
        scrollToBottom();
    }

    /** Sends the question: cloud AI if configured, otherwise the local engine. */
    private void send() {
        String question = inputQuestion.getText().toString().trim();
        if (question.isEmpty()) return;

        db.addChatMessage("user", question);
        inputQuestion.setText("");
        loadHistory();

        if (AiClient.isConfigured()) {
            final List<com.wattwise.ai.data.model.Appliance> apps = db.getAllAppliances();
            final com.wattwise.ai.data.TariffConfig tariff = tariffStore.getConfig();
            // Build a context-rich prompt from the user's own data.
            StringBuilder ctx = new StringBuilder();
            final String role = com.wattwise.ai.authentication.AuthStore.getInstance(this).getCurrentRole();
            ctx.append("User role: ").append(role).append(" (limit answers to this role's data and permissions).\n");
            ctx.append("User question: ").append(question).append("\n");
            ctx.append("Home data - appliances: ");
            if (apps.isEmpty()) ctx.append("none");
            else for (com.wattwise.ai.data.model.Appliance a : apps)
                ctx.append(a.getName()).append(" (").append(a.getPowerWatts()).append(" W, ")
                    .append(a.getHoursPerDay()).append(" h/day); ");
            ctx.append("\nTotal monthly kWh: ").append(com.wattwise.ai.data.EnergyCalculator.formatKwh(
                com.wattwise.ai.data.EnergyCalculator.homeMonthlyKwh(apps)));
            ctx.append("\nTariff configured: ").append(tariff.isConfigured());
            AiClient.ask(ctx.toString(), new AiClient.Callback() {
                @Override
                public void onAnswer(String text) {
                    db.addChatMessage("assistant", text + "\n(from cloud AI)");
                    loadHistory();
                }

                @Override
                public void onError(String reason) {
                    // Fall back to the local engine on any failure.
                    AssistantEngine.Answer a = AssistantEngine.ask(question, apps, tariff);
                    db.addChatMessage("assistant", a.text);
                    loadHistory();
                }
            });
        } else {
            AssistantEngine.Answer answer = AssistantEngine.ask(
                question, db.getAllAppliances(), tariffStore.getConfig());
            db.addChatMessage("assistant", answer.text);
            loadHistory();
        }
    }

    private void scrollToBottom() {
        if (messages.size() > 0) {
            messagesList.setSelection(messages.size() - 1);
        }
    }

    /** Simple chat adapter: user messages right, assistant messages left. */
    private class MessagesAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return messages.size();
        }

        @Override
        public Object getItem(int position) {
            return messages.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            String[] entry = messages.get(position);
            boolean isUser = "user".equals(entry[0]);

            TextView bubble = new TextView(AssistantActivity.this);
            bubble.setText(entry[1]);
            bubble.setTextSize(14);
            bubble.setPadding(dp(12), dp(8), dp(12), dp(8));

            if (isUser) {
                bubble.setTextColor(Color.WHITE);
                bubble.setBackgroundColor(getResources().getColor(R.color.primary_light, getTheme()));
                bubble.setGravity(Gravity.END);
            } else {
                bubble.setTextColor(Color.BLACK);
                bubble.setBackgroundColor(getResources().getColor(R.color.surface_light, getTheme()));
                bubble.setGravity(Gravity.START);
            }

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(isUser ? dp(48) : 0, dp(4), isUser ? 0 : dp(48), dp(4));
            bubble.setLayoutParams(params);
            return bubble;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
