package com.noor.dafq;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class CrashActivity extends Activity {
    static File file(Context c) {
        return new File(c.getFilesDir(), "last_error.txt");
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String report;
        try {
            report = new String(Files.readAllBytes(file(this).toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            report = "لم أجد تفاصيل الخطأ";
        }
        int p = Ui.dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(p, Ui.dp(40), p, p);
        root.setBackgroundColor(getColor(R.color.bg));
        TextView title = new TextView(this);
        title.setText("توقف دفق بسبب خطأ");
        title.setTextColor(getColor(R.color.text));
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView sub = new TextView(this);
        sub.setText("أرسل هذا النص لمن يصلح التطبيق، ثم اضغط «متابعة».");
        sub.setTextColor(getColor(R.color.muted));
        sub.setPadding(0, Ui.dp(6), 0, Ui.dp(10));
        root.addView(sub);
        ScrollView scroll = new ScrollView(this);
        TextView body = new TextView(this);
        body.setText(report);
        body.setTextIsSelectable(true);
        body.setTextSize(11);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextColor(getColor(R.color.text));
        body.setGravity(Gravity.START);
        body.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        body.setBackgroundColor(getColor(R.color.surface));
        body.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, Ui.dp(10), 0, 0);
        String text = report;
        row.addView(button("مشاركة", () -> {
            Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(i, "مشاركة الخطأ"));
        }));
        row.addView(button("نسخ", () -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("error", text));
            Ui.toast(this, "نُسخ النص");
        }));
        row.addView(button("متابعة", () -> {
            file(this).delete();
            startActivity(new Intent(this, StartActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        }));
        root.addView(row);
        setContentView(root);
    }

    private Button button(String label, Runnable r) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> r.run());
        b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return b;
    }
}
