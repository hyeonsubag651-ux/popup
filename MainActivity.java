package com.example.popup;

import android.app.Activity;
import android.app.AlertDialog;
import android.database.Cursor;
import android.provider.OpenableColumns;
import java.io.*;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    LinearLayout root;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);
        root.setFitsSystemWindows(true);

        EditText title = field("경고창 제목");
        EditText content = field("경고창 내용");
        EditText btn1 = field("버튼 1");
        EditText btn2 = field("버튼 2");
        btn2.setVisibility(View.GONE);
        Button add = button("+");
        add.setOnClickListener(v -> {
            btn2.setVisibility(View.VISIBLE);
            add.setVisibility(View.GONE);
        });
        CheckBox dark = new CheckBox(this);
        dark.setText("다크 테마");
        root.addView(dark);

        button("플로팅 버튼 켜기").setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "권한을 허용한 뒤 다시 눌러주세요", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            save(text(title, "경고!") + " / " + text(content, "내용을 입력하세요.")
                    + " / " + text(btn1, "확인")
                    + (btn2.getVisibility() == View.VISIBLE ? " / " + text(btn2, "취소") : ""));
            startForegroundService(new Intent(this, OverlayService.class)
                    .putExtra("title", text(title, "경고!"))
                    .putExtra("content", text(content, "내용을 입력하세요."))
                    .putExtra("btn1", text(btn1, "확인"))
                    .putExtra("btn2", btn2.getVisibility() == View.VISIBLE ? text(btn2, "취소") : null)
                    .putExtra("dark", dark.isChecked()));
            moveTaskToBack(true);
        });
        button("끄기").setOnClickListener(v -> stopService(new Intent(this, OverlayService.class)));

        button("제작자 인증").setOnClickListener(v -> startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain"), 2));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    // 앱 전용 내부 저장소: 루팅 없이는 다른 앱에서 접근 불가
    void save(String line) {
        try (FileOutputStream out = openFileOutput("history.txt", MODE_APPEND)) {
            out.write((line.replace("\n", " ") + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Toast.makeText(this, "기록 저장 실패", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != 2 || result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        boolean ok = false;
        try (Cursor c = getContentResolver().query(uri,
                     new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
             InputStream in = getContentResolver().openInputStream(uri)) {
            if (c != null && c.moveToFirst() && Normalizer.normalize(c.getString(0), Normalizer.Form.NFC)
                    .equals("제작자_인증키.txt")) {
                byte[] buf = new byte[256];
                int n = 0, r;
                while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
                String key = new String(buf, 0, n, StandardCharsets.UTF_8).replace("\uFEFF", "").trim();
                byte[] hash = MessageDigest.getInstance("SHA-256")
                        .digest(Normalizer.normalize(key, Normalizer.Form.NFC).getBytes(StandardCharsets.UTF_8));
                ok = String.format("%064x", new BigInteger(1, hash)).equals("0daadc1f566b825d41cd55ab637b3447e888f301f689fcf4599ac6a2a10c2809");
            }
        } catch (Exception e) {
            ok = false;
        }
        if (!ok) {
            Toast.makeText(this, "인증 실패", Toast.LENGTH_SHORT).show();
            return;
        }
        String history = "기록이 없어요";
        try (InputStream in = openFileInput("history.txt")) {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) > 0) all.write(buf, 0, r);
            history = new String(all.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // 아직 저장된 기록 없음
        }
        new AlertDialog.Builder(this).setTitle("만든 경고창 기록")
                .setMessage(history).setPositiveButton("닫기", null).show();
    }

    EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        root.addView(e);
        return e;
    }

    Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        root.addView(b);
        return b;
    }

    String text(EditText e, String fallback) {
        String s = e.getText().toString();
        return s.isEmpty() ? fallback : s;
    }
}
