package co.madrigal.radio;

import android.Manifest;
import android.content.ComponentName;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

public class MainActivity extends AppCompatActivity {
    // Shoutcast v2: el audio real está en /stream (la raíz devuelve una página web)
    static final String STREAM_URL = "https://streaming.radiosenlinea.com.ar/8096/stream";
    private ListenableFuture<MediaController> future;
    private MediaController controller;
    private ImageButton btn;
    private TextView status;

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundResource(R.drawable.bg_main);
        root.setPadding(dp(24), dp(24), dp(24), dp(24));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        logo.setElevation(dp(12));
        root.addView(logo, new LinearLayout.LayoutParams(dp(180), dp(180)));

        TextView title = text("Madrigal FM", 34, Color.WHITE);
        title.setPadding(0, dp(28), 0, 0);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);
        root.addView(text("88.1 FM · Barranquilla", 16, Color.parseColor("#FFD54F")));

        status = text("", 15, Color.parseColor("#B0B0C0"));
        status.setPadding(0, dp(36), 0, dp(20));
        root.addView(status);

        btn = new ImageButton(this);
        btn.setBackgroundResource(R.drawable.bg_btn);
        btn.setColorFilter(Color.WHITE);
        btn.setElevation(dp(10));
        btn.setEnabled(false);
        btn.setContentDescription("Reproducir o pausar");
        root.addView(btn, new LinearLayout.LayoutParams(dp(96), dp(96)));
        setContentView(root);
        btn.setOnClickListener(v -> toggle());
        refresh();
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
        return t;
    }

    @Override protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, PlaybackService.class));
        future = new MediaController.Builder(this, token).buildAsync();
        future.addListener(() -> {
            try { controller = future.get(); } catch (Exception e) { return; }
            controller.addListener(new Player.Listener() {
                @Override public void onEvents(Player p, Player.Events e) { refresh(); }
            });
            btn.setEnabled(true); refresh();
        }, MoreExecutors.directExecutor());
    }

    private void toggle() {
        if (controller == null) return;
        if (controller.getPlayWhenReady() && controller.getPlaybackState() != Player.STATE_IDLE) {
            controller.pause();
        } else {
            controller.setMediaItem(new MediaItem.Builder().setUri(STREAM_URL)
                .setMediaMetadata(new MediaMetadata.Builder()
                    .setTitle("Madrigal FM 88.1").setArtist("En vivo").build()).build());
            controller.prepare(); controller.play();
        }
    }

    private void refresh() {
        boolean on = controller != null && controller.getPlayWhenReady()
            && controller.getPlaybackState() != Player.STATE_IDLE;
        btn.setImageResource(on ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
        int s = controller == null ? Player.STATE_IDLE : controller.getPlaybackState();
        status.setText(!on ? "Toca para escuchar"
            : s == Player.STATE_BUFFERING ? "Conectando…"
            : s == Player.STATE_READY ? "● EN VIVO" : "");
    }

    @Override protected void onStop() {
        if (future != null) MediaController.releaseFuture(future);
        controller = null; super.onStop();
    }
}
