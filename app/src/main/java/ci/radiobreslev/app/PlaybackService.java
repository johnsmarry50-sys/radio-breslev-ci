package ci.radiobreslev.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.audiofx.Equalizer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.ForwardingPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.session.DefaultMediaNotificationProvider;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lecture du direct en arrière-plan : notification, écran verrouillé, casque Bluetooth,
 * reconnexion automatique, minuteur de sommeil avec fondu et égaliseur.
 */
@OptIn(markerClass = UnstableApi.class)
public class PlaybackService extends MediaSessionService {

    public static volatile PlaybackService instance;

    /** Nombre d’essais de reconnexion en cours (0 quand tout va bien). */
    public volatile int retry;
    /** Heure (System.currentTimeMillis) de l’arrêt programmé, 0 si aucun minuteur. */
    public volatile long sleepAt;
    /** Vrai quand le lecteur joue les chants de la bibliothèque musicale (et non le direct). */
    public volatile boolean music;

    private static final int[] SEEK_COMMANDS = {
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_BACK, Player.COMMAND_SEEK_FORWARD,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM
    };

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private ExoPlayer exo;
    private MediaSession session;
    private String streamUrl;
    private boolean resolving;
    private long pausedAt;
    private MediaMetadata meta;
    private String lastTrackKey = "";
    private Equalizer eq;
    private float fadeVolume = 1f;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setUserAgent(Config.USER_AGENT)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15000)
                .setReadTimeoutMs(25000);

        exo = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(this, http)))
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(), true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build();
        exo.addListener(listener);

        meta = new MediaMetadata.Builder()
                .setTitle(getString(R.string.app_name))
                .setArtist(getString(R.string.en_direct))
                .setStation(getString(R.string.app_name))
                .build();

        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        session = new MediaSession.Builder(this, new LivePlayer(exo))
                .setSessionActivity(pi)
                .build();

        DefaultMediaNotificationProvider notifications =
                new DefaultMediaNotificationProvider.Builder(this)
                        .setChannelName(R.string.canal_radio)
                        .build();
        notifications.setSmallIcon(R.drawable.ic_stat_flamme);
        setMediaNotificationProvider(notifications);

        resolve();
    }

    @Nullable
    @Override
    public MediaSession onGetSession(@NonNull MediaSession.ControllerInfo controllerInfo) {
        return session;
    }

    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        if (exo == null || !exo.getPlayWhenReady() || exo.getMediaItemCount() == 0) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        instance = null;
        main.removeCallbacksAndMessages(null);
        io.shutdownNow();
        releaseEq();
        if (session != null) session.release();
        if (exo != null) exo.release();
        session = null;
        exo = null;
        super.onDestroy();
    }

    /* ------------------------------------------------------------------ direct */

    /** Lance (ou relance) le direct, en repartant du direct si la pause a été longue. */
    private void startLive() {
        if (exo == null) return;
        boolean stale = pausedAt > 0 && SystemClock.elapsedRealtime() - pausedAt > 20000;
        pausedAt = 0;
        exo.setPlayWhenReady(true);
        if (streamUrl == null || exo.getMediaItemCount() == 0) {
            resolve();
            return;
        }
        if (stale && exo.getPlaybackState() != Player.STATE_IDLE) exo.stop();
        int state = exo.getPlaybackState();
        if (state == Player.STATE_IDLE || state == Player.STATE_ENDED) exo.prepare();
    }

    /** Lit la liste de lecture RadioKing pour obtenir l’adresse du flux, puis prépare le lecteur. */
    private void resolve() {
        if (resolving) return;
        resolving = true;
        io.execute(() -> {
            final String url = Net.resolveStream(Config.STREAM_PLAYLIST);
            main.post(() -> {
                resolving = false;
                if (exo == null) return;
                if (url != null) streamUrl = url;
                if (music) return;
                if (streamUrl == null) {
                    if (exo.getPlayWhenReady()) scheduleRetry();
                    return;
                }
                if (exo.getMediaItemCount() == 0 || !streamUrl.equals(currentUri())) {
                    exo.setMediaItem(buildItem());
                }
                int state = exo.getPlaybackState();
                if (exo.getPlayWhenReady() && (state == Player.STATE_IDLE || state == Player.STATE_ENDED)) {
                    exo.prepare();
                }
            });
        });
    }

    private MediaItem buildItem() {
        return new MediaItem.Builder()
                .setUri(streamUrl)
                .setMediaId("direct")
                .setMediaMetadata(meta)
                .build();
    }

    @Nullable
    private String currentUri() {
        MediaItem item = exo.getCurrentMediaItem();
        return item != null && item.localConfiguration != null ? item.localConfiguration.uri.toString() : null;
    }

    private final Runnable retryRun = () -> {
        if (exo != null && exo.getPlayWhenReady()) resolve();
    };

    private void scheduleRetry() {
        retry++;
        long delay = Math.min(30000L, 2000L * retry);
        main.removeCallbacks(retryRun);
        main.postDelayed(retryRun, delay);
    }

    private final Player.Listener listener = new Player.Listener() {
        @Override
        public void onPlayerError(@NonNull PlaybackException error) {
            if (music) {
                // Chant illisible : on passe au suivant.
                if (exo != null && exo.hasNextMediaItem()) {
                    exo.seekToNextMediaItem();
                    exo.prepare();
                    exo.play();
                }
                return;
            }
            if (exo != null && exo.getPlayWhenReady()) scheduleRetry();
        }

        @Override
        public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
            // Pause demandée, casque débranché, appel… : au retour, on repart du direct.
            if (!playWhenReady) pausedAt = SystemClock.elapsedRealtime();
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            main.removeCallbacks(pollRun);
            if (isPlaying) {
                retry = 0;
                main.removeCallbacks(retryRun);
                if (!music) main.post(pollRun);
            }
        }

        @Override
        public void onAudioSessionIdChanged(int audioSessionId) {
            releaseEq();
            applyEq();
        }
    };

    /** Lecteur vu par la notification et l’application : un direct, sans avance ni retour. */
    private final class LivePlayer extends ForwardingPlayer {
        LivePlayer(Player player) {
            super(player);
        }

        @Override
        public void play() {
            if (music) super.play();
            else startLive();
        }

        @Override
        public void setPlayWhenReady(boolean playWhenReady) {
            if (music) super.setPlayWhenReady(playWhenReady);
            else if (playWhenReady) startLive();
            else pause();
        }

        @Override
        public void prepare() {
            if (!music && exo.getMediaItemCount() == 0) resolve();
            else super.prepare();
        }

        @Override
        public void pause() {
            pausedAt = SystemClock.elapsedRealtime();
            main.removeCallbacks(retryRun);
            super.pause();
        }

        @NonNull
        @Override
        public Player.Commands getAvailableCommands() {
            if (music) return super.getAvailableCommands();
            return super.getAvailableCommands().buildUpon().removeAll(SEEK_COMMANDS).build();
        }

        @Override
        public boolean isCommandAvailable(int command) {
            if (music) return super.isCommandAvailable(command);
            for (int c : SEEK_COMMANDS) if (c == command) return false;
            return super.isCommandAvailable(command);
        }
    }

    /* ------------------------------------------- titre en cours (RadioKing) */

    private final Runnable pollRun = new Runnable() {
        @Override
        public void run() {
            io.execute(PlaybackService.this::pollTrack);
            main.postDelayed(this, 20000);
        }
    };

    private void pollTrack() {
        try {
            Net.Result r = Net.get(Config.TRACK_CURRENT, 256 * 1024);
            if (r.status < 200 || r.status >= 300) return;
            JSONObject j = new JSONObject(r.body);
            final String title = j.optString("title", "");
            final String artist = j.optString("artist", "");
            final String cover = j.optString("cover", ""); // pochette envoyée par RadioKing (avec la flamme par défaut)
            main.post(() -> updateMetadata(title, artist, cover));
        } catch (Exception ignored) {
        }
    }

    private void updateMetadata(String title, String artist, String cover) {
        if (music) return;
        String key = title + "|" + artist + "|" + cover;
        if (exo == null || key.equals(lastTrackKey) || exo.getMediaItemCount() == 0) return;
        lastTrackKey = key;
        String station = getString(R.string.app_name);
        MediaMetadata.Builder b = new MediaMetadata.Builder()
                .setTitle(title.isEmpty() ? station : title)
                .setArtist(artist.isEmpty() ? station : artist)
                .setAlbumTitle(station)
                .setStation(station);
        if (cover.startsWith("https://")) b.setArtworkUri(Uri.parse(cover));
        meta = b.build();
        MediaItem current = exo.getCurrentMediaItem();
        if (current != null) exo.replaceMediaItem(0, current.buildUpon().setMediaMetadata(meta).build());
    }

    /* ------------------------------------------------- chants (musique) */

    /**
     * Joue une liste de chants à partir de {@code index}. Chaque élément : adresse, titre, artiste, pochette.
     * Le direct s’arrête ; {@link #backToLive()} le reprend.
     */
    public void playMusic(String[][] songs, int index) {
        if (exo == null || songs == null || songs.length == 0) return;
        music = true;
        retry = 0;
        main.removeCallbacks(retryRun);
        main.removeCallbacks(pollRun);
        String album = getString(R.string.app_name);
        List<MediaItem> items = new ArrayList<>();
        for (int i = 0; i < songs.length; i++) {
            String[] s = songs[i];
            MediaMetadata.Builder m = new MediaMetadata.Builder()
                    .setTitle(s[1])
                    .setArtist(s[2])
                    .setAlbumTitle(album);
            if (s.length > 3 && s[3] != null && !s[3].isEmpty()) m.setArtworkUri(Uri.parse(s[3]));
            items.add(new MediaItem.Builder()
                    .setUri(s[0])
                    .setMediaId("chant:" + i)
                    .setMediaMetadata(m.build())
                    .build());
        }
        exo.setRepeatMode(Player.REPEAT_MODE_ALL);
        exo.setMediaItems(items, Math.max(0, Math.min(index, items.size() - 1)), 0L);
        exo.prepare();
        exo.play();
    }

    /** Quitte les chants et relance le direct. */
    public void backToLive() {
        if (exo == null) return;
        boolean was = music;
        music = false;
        lastTrackKey = "";
        if (was) {
            exo.stop();
            exo.clearMediaItems();
            exo.setRepeatMode(Player.REPEAT_MODE_OFF);
            if (streamUrl != null) exo.setMediaItem(buildItem());
        }
        startLive();
    }

    /* ------------------------------------------------------ minuteur */

    private final Runnable fadeRun = new Runnable() {
        @Override
        public void run() {
            if (exo == null) return;
            fadeVolume -= 0.05f;
            if (fadeVolume <= 0f) {
                pausedAt = SystemClock.elapsedRealtime();
                exo.pause();
                exo.setVolume(1f);
                fadeVolume = 1f;
                sleepAt = 0;
                return;
            }
            exo.setVolume(fadeVolume);
            main.postDelayed(this, 500);
        }
    };

    private final Runnable sleepRun = () -> {
        fadeVolume = 1f;
        main.post(fadeRun);
    };

    /** Arrête la radio dans {@code minutes} minutes (fondu sur les 10 dernières secondes) ; 0 annule. */
    public void setSleep(int minutes) {
        main.removeCallbacks(sleepRun);
        main.removeCallbacks(fadeRun);
        fadeVolume = 1f;
        if (exo != null) exo.setVolume(1f);
        if (minutes <= 0) {
            sleepAt = 0;
            return;
        }
        long ms = minutes * 60000L;
        sleepAt = System.currentTimeMillis() + ms;
        main.postDelayed(sleepRun, Math.max(0L, ms - 10000L));
    }

    /* ----------------------------------------------------- égaliseur */

    private SharedPreferences prefs() {
        return getSharedPreferences("radio", Context.MODE_PRIVATE);
    }

    private void ensureEq() {
        if (eq != null || exo == null) return;
        int sid = exo.getAudioSessionId();
        if (sid == C.AUDIO_SESSION_ID_UNSET) return;
        try {
            eq = new Equalizer(0, sid);
        } catch (Throwable t) {
            eq = null;
        }
    }

    private void releaseEq() {
        if (eq != null) {
            try {
                eq.release();
            } catch (Throwable ignored) {
            }
            eq = null;
        }
    }

    private void applyEq() {
        int preset = prefs().getInt("eq", -1);
        if (preset < 0 && eq == null) return;
        try {
            ensureEq();
            if (eq == null) return;
            if (preset < 0) {
                eq.setEnabled(false);
            } else if (preset < eq.getNumberOfPresets()) {
                eq.usePreset((short) preset);
                eq.setEnabled(true);
            }
        } catch (Throwable ignored) {
        }
    }

    public String eqJson() {
        try {
            ensureEq();
            JSONObject o = new JSONObject();
            JSONArray presets = new JSONArray();
            if (eq != null) {
                short n = eq.getNumberOfPresets();
                for (short i = 0; i < n; i++) presets.put(eq.getPresetName(i));
            }
            o.put("ok", eq != null);
            o.put("presets", presets);
            o.put("current", prefs().getInt("eq", -1));
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":false,\"presets\":[],\"current\":-1}";
        }
    }

    public void setEq(int preset) {
        prefs().edit().putInt("eq", preset).apply();
        applyEq();
    }
}
