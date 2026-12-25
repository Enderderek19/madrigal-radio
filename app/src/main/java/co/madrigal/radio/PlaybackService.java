package co.madrigal.radio;

import android.content.Intent;
import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

public class PlaybackService extends MediaSessionService {
    private MediaSession session;

    @Override public void onCreate() {
        super.onCreate();
        ExoPlayer player = new ExoPlayer.Builder(this)
            .setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true) // pausa en llamadas
            .setHandleAudioBecomingNoisy(true)   // pausa al desconectar audífonos
            .setWakeMode(C.WAKE_MODE_NETWORK)    // mantiene CPU y WiFi con pantalla bloqueada
            .build();
        session = new MediaSession.Builder(this, player).build();
    }

    @Nullable @Override public MediaSession onGetSession(MediaSession.ControllerInfo c) { return session; }

    @Override public void onTaskRemoved(@Nullable Intent rootIntent) {
        // Sigue sonando aunque se cierre la app desde recientes; solo se detiene si estaba en pausa
        if (!session.getPlayer().getPlayWhenReady()) stopSelf();
    }

    @Override public void onDestroy() {
        session.getPlayer().release(); session.release(); session = null; super.onDestroy();
    }
}
