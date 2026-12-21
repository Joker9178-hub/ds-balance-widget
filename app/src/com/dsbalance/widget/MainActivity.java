package com.dsbalance.widget;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

public class MainActivity extends Activity {
    private EditText input;
    private SharedPreferences prefs;
    private boolean autoTried;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = getSharedPreferences(BalanceWidget.PREFS, MODE_PRIVATE);
        input = (EditText) findViewById(R.id.key_input);
        String key = prefs.getString("key", "");
        if (!key.isEmpty()) input.setText(key);

        findViewById(R.id.paste).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String clip = clipboardText();
                if (clip == null || clip.isEmpty()) {
                    Toast.makeText(MainActivity.this, "剪贴板为空",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                input.setText(clip);
                input.setSelection(clip.length());
                Toast.makeText(MainActivity.this, "已粘贴", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String newKey = input.getText().toString().trim();
                if (newKey.isEmpty()) {
                    Toast.makeText(MainActivity.this, "请输入 API Key",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                String oldKey = prefs.getString("key", "");
                SharedPreferences.Editor ed = prefs.edit();
                ed.putString("key", newKey);
                if (!newKey.equals(oldKey)) {
                    ed.remove("total").remove("currency").remove("granted")
                      .remove("toppedUp").remove("updatedAt").remove("error");
                }
                ed.apply();
                BalanceWidget.requestRefresh(MainActivity.this);
                Toast.makeText(MainActivity.this, "已保存", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        findViewById(R.id.clear).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().clear().apply();
                input.setText("");
                BalanceWidget.requestRefresh(MainActivity.this);
                Toast.makeText(MainActivity.this, "已清除", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.donate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DonateActivity.class));
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !autoTried) {
            autoTried = true;
            if (input.getText().length() == 0) {
                String clip = clipboardText();
                if (clip != null && clip.startsWith("sk-")) {
                    input.setText(clip);
                    input.setSelection(clip.length());
                    Toast.makeText(this, "已填入剪贴板内容", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private String clipboardText() {
        try {
            ClipboardManager manager = (ClipboardManager) getSystemService(
                    Context.CLIPBOARD_SERVICE);
            if (manager == null || !manager.hasPrimaryClip()) return null;
            ClipData clip = manager.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return null;
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            return text == null ? null : text.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }
}
