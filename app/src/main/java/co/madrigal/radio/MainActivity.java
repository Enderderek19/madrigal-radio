package co.madrigal.radio;

import android.Manifest;
import android.content.ComponentName;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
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
    static final String STREAM_URL = "https://streaming.radiosenlinea.com.ar/8096";
    private ListenableFuture<MediaController> future;
    private MediaController controller;
    private Button btn;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#121212"));
        TextView title = new TextView(this);
        title.setText("Madrigal FM 88.1"); title.setTextSize(30); title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        status = new TextView(this);
        status.setTextColor(Color.LTGRAY); status.setGravity(Gravity.CENTER); status.setPadding(0, 20, 0, 60);
        btn = new Button(this); btn.setText("▶  Escuchar");
        btn.setEnabled(false);
        root.addView(title); root.addView(status); root.addView(btn);
        setContentView(root);
        btn.setOnClickListener(v -> toggle());
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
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
            if (controller.getMediaItemCount() == 0) {
                controller.setMediaItem(new MediaItem.Builder().setUri(STREAM_URL)
                    .setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle("Madrigal FM 88.1").setArtist("En vivo").build()).build());
            }
            controller.prepare(); controller.play();
        }
    }

    private void refresh() {
        if (controller == null) return;
        boolean on = controller.getPlayWhenReady();
        btn.setText(on ? "⏸  Pausar" : "▶  Escuchar");
        int s = controller.getPlaybackState();
        status.setText(!on ? "Detenido" : s == Player.STATE_BUFFERING ? "Conectando…" : s == Player.STATE_READY ? "En vivo" : "");
    }

    @Override protected void onStop() {
        if (future != null) MediaController.releaseFuture(future);
        controller = null; super.onStop();
    }
}
