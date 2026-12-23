package com.example.popup;

import android.app.*;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class OverlayService extends Service {
    WindowManager wm;
    View bubble, dialog;
    Intent data;

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || "stop".equals(intent.getAction()) || !Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        data = intent;
        NotificationChannel ch = new NotificationChannel("popup", "경고창", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, OverlayService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "popup")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("경고창 생성기 실행 중")
                .setContentText("누르면 종료")
                .setContentIntent(stop).build());
        wm = getSystemService(WindowManager.class);
        if (bubble == null) showBubble();
        return START_NOT_STICKY;
    }

    WindowManager.LayoutParams params(int size) {
        return new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
    }

    void showBubble() {
        TextView b = new TextView(this);
        b.setText("!");
        b.setTextSize(28);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(0xFFE53935);
        WindowManager.LayoutParams p = params((int) (56 * getResources().getDisplayMetrics().density));
        b.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX();
                    downY = e.getRawY();
                    startX = p.x;
                    startY = p.y;
                    moved = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(dx) > 15 || Math.abs(dy) > 15) moved = true;
                    if (moved) {
                        p.x = startX + (int) dx;
                        p.y = startY + (int) dy;
                        wm.updateViewLayout(v, p);
                    }
                } else if (e.getAction() == MotionEvent.ACTION_UP && !moved) {
                    showDialog();
                }
                return true;
            }
        });
        bubble = b;
        wm.addView(bubble, p);
    }

    void showDialog() {
        closeDialog();
        boolean dark = data.getBooleanExtra("dark", false);
        int fg = dark ? Color.WHITE : Color.BLACK;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(60, 50, 60, 30);
        card.setBackgroundColor(dark ? 0xFF333333 : Color.WHITE);
        card.setClickable(true);
        card.addView(label(data.getStringExtra("title"), 20, fg));
        card.addView(label(data.getStringExtra("content"), 16, fg));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.END);
        for (String key : new String[]{"btn2", "btn1"}) {
            String s = data.getStringExtra(key);
            if (s == null) continue;
            TextView t = label(s, 16, 0xFF009688);
            t.setPadding(40, 30, 10, 20);
            t.setOnClickListener(v -> closeDialog());
            row.addView(t);
        }
        card.addView(row);

        FrameLayout back = new FrameLayout(this);
        back.setBackgroundColor(0x80000000);
        back.setOnClickListener(v -> closeDialog());
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        lp.setMargins(80, 0, 80, 0);
        back.addView(card, lp);
        dialog = back;
        wm.addView(dialog, params(-1));
    }

    TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0, 0, 0, 30);
        return t;
    }

    void closeDialog() {
        if (dialog != null) wm.removeView(dialog);
        dialog = null;
    }

    @Override
    public void onDestroy() {
        closeDialog();
        if (bubble != null) wm.removeView(bubble);
        bubble = null;
    }
}
