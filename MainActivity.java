package com.example.popup;

import android.app.Activity;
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
            startForegroundService(new Intent(this, OverlayService.class)
                    .putExtra("title", text(title, "경고!"))
                    .putExtra("content", text(content, "내용을 입력하세요."))
                    .putExtra("btn1", text(btn1, "확인"))
                    .putExtra("btn2", btn2.getVisibility() == View.VISIBLE ? text(btn2, "취소") : null)
                    .putExtra("dark", dark.isChecked()));
            moveTaskToBack(true);
        });
        button("끄기").setOnClickListener(v -> stopService(new Intent(this, OverlayService.class)));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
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
