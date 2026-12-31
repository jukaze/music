package com.tukain.musicplayer;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.backup.BackupAgentHelper;
import android.app.backup.BackupManager;
import android.app.backup.SharedPreferencesBackupHelper;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadata;
import android.media.MediaMetadataRetriever;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.Spannable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.ReplacementSpan;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class MusicPlayer extends Activity {

    private static final String PREFS_NAME = "musicplayer_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_ACCENT_INDEX = "accent_index";
    private static final String KEY_SORT_MODE = "sort_mode";
    private static final String KEY_PRECISE_SEEK = "precise_seek";
    private static final String KEY_SHOW_FILE_INFO = "show_file_info";
    private static final String KEY_REPEAT_ONE = "repeat_one";
    private static final String KEY_WELCOME_SEEN = "welcome_seen";
    private static final String KEY_FAVORITES = "favorites_json";
    private static final String KEY_PLAYLISTS = "playlists_json";

    private static final int THEME_AUTO = 0;
    private static final int THEME_LIGHT = 1;
    private static final int THEME_DARK = 2;

    private static final int SORT_TITLE = 0;
    private static final int SORT_ARTIST = 1;
    private static final int SORT_DURATION_DESC = 2;
    private static final int SORT_DURATION_ASC = 3;

    private static final int PAGE_LIBRARY = 0;
    private static final int PAGE_FAVORITES = 1;
    private static final int PAGE_QUEUE = 2;
    private static final int PAGE_CHANGELOG = 3;
    private static final int PAGE_SETTINGS = 4;
    private static final int PAGE_PLAYLIST = 5;
    private static final int PAGE_ALBUMS = 6;
    private static final int PAGE_ALBUM_DETAIL = 7;

    private static final int REQ_PERMISSION = 101;
    private static final int REQ_EXPORT_JSON = 102;
    private static final int REQ_IMPORT_JSON = 103;
    private static final int REQ_EXPORT_M3U = 104;
    private static final int REQ_IMPORT_M3U = 105;

    private static final String CHANNEL_ID = "music_playback_channel";
    private static final int NOTIFICATION_ID = 1001;
    private static final String ACTION_PREV = "com.tukain.musicplayer.ACTION_PREV";
    private static final String ACTION_PLAY_PAUSE = "com.tukain.musicplayer.ACTION_PLAY_PAUSE";
    private static final String ACTION_NEXT = "com.tukain.musicplayer.ACTION_NEXT";
    private static final String ACTION_START_FG = "com.tukain.musicplayer.ACTION_START_FG";
    private static final String ACTION_UPDATE_FG = "com.tukain.musicplayer.ACTION_UPDATE_FG";
    private static final String ACTION_STOP_FG = "com.tukain.musicplayer.ACTION_STOP_FG";

    private static final String APP_VERSION = "4.4.0";
    private static final int MAX_PLAYBACK_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 350L;
    private static final int[] ACCENT_COLORS = {
            0xFFFFD866,
            0xFFFF6188,
            0xFFA9DC76,
            0xFF78DCE8,
            0xFFAB9DF2,
            0xFFFC9867
    };
    private static final String[] ACCENT_NAMES = {
            "Amarelo",
            "Rosa",
            "Verde",
            "Azul",
            "Roxo",
            "Laranja"
    };
    private static final String[] THEME_NAMES = {
            "Automático (Sistema)",
            "Claro",
            "Escuro"
    };
    private static final String[] SORT_NAMES = {
            "Título (A–Z)",
            "Artista (A–Z)",
            "Maior duração",
            "Menor duração"
    };

    public static class MusicBackupAgent extends BackupAgentHelper {
        @Override
        public void onCreate() {
            addHelper("prefs", new SharedPreferencesBackupHelper(this, PREFS_NAME));
        }
    }

    public static class PlaybackService extends Service {
        static volatile boolean fgActive = false;
        static volatile Notification lastNotification = null;
        static volatile MusicPlayer uiRef = null;
        static volatile Context appCtx = null;
        static volatile MediaSession sharedSession = null;
        static volatile NativeAudioEngine sharedEngine = null;
        static volatile AudioManager sharedAudioManager = null;
        static volatile AudioFocusRequest sharedFocusRequest = null;
        static volatile boolean sharedHasFocus = false;
        static volatile boolean sharedResumeOnFocusGain = false;
        static volatile boolean sharedIsPlaying = false;
        static volatile boolean sharedIsPrepared = false;
        static volatile boolean sharedIsRepeatOne = false;
        static volatile boolean sharedIsShuffleOn = false;
        static volatile boolean sharedPreciseSeek = false;
        static volatile int sharedQueueIndex = -1;
        static volatile int sharedGeneration = 0;
        static volatile int sharedRetryCount = 0;
        static volatile int sharedLastPosMs = 0;
        static volatile int sharedLastRetryStartMs = 0;
        static volatile Bitmap sharedArt = null;
        static final List<Song> sharedQueue = new ArrayList<>();
        static final List<Song> sharedOriginalQueue = new ArrayList<>();
        static final Handler bgHandler = new Handler(Looper.getMainLooper());
        static Runnable bgRetryRunnable = null;
        static PowerManager.WakeLock bgWakeLock = null;
        static BroadcastReceiver bgNoisyReceiver = null;
        static boolean bgNoisyRegistered = false;

        private static final AudioManager.OnAudioFocusChangeListener bgFocusListener = focusChange -> {
            MusicPlayer ui = uiRef;
            if (ui != null && !ui.isDestroyedState) {
                ui.handleAudioFocusChange(focusChange);
                return;
            }
            switch (focusChange) {
                case AudioManager.AUDIOFOCUS_GAIN:
                    sharedHasFocus = true;
                    if (sharedEngine != null) sharedEngine.setVolume(1.0f);
                    if (sharedResumeOnFocusGain) {
                        sharedResumeOnFocusGain = false;
                        bgResume();
                    }
                    break;
                case AudioManager.AUDIOFOCUS_LOSS:
                    sharedHasFocus = false;
                    sharedResumeOnFocusGain = false;
                    bgPause(true);
                    break;
                case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                    sharedHasFocus = false;
                    sharedResumeOnFocusGain = sharedIsPlaying;
                    bgPause(false);
                    break;
                case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                    if (sharedEngine != null) sharedEngine.setVolume(0.2f);
                    break;
                default:
                    break;
            }
        };

        static boolean hasLiveSession() {
            return (sharedEngine != null && (sharedIsPlaying || sharedResumeOnFocusGain || sharedIsPrepared))
                    || bgRetryRunnable != null;
        }

        static void ensureChannel(Context ctx) {
            if (ctx == null) return;
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID, "Reprodução de Música", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                nm.createNotificationChannel(ch);
            }
        }

        static void ensureNoisyReceiver(Context ctx) {
            if (ctx == null || bgNoisyRegistered) return;
            if (bgNoisyReceiver == null) {
                bgNoisyReceiver = new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        if (!AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) return;
                        MusicPlayer ui = uiRef;
                        if (ui != null && !ui.isDestroyedState) {
                            if (ui.isPlaying) {
                                ui.resumeOnFocusGain = false;
                                ui.pausePlaybackInternal(true);
                                ui.showToast("Áudio pausado (saída desconectada)");
                            }
                        } else if (sharedIsPlaying) {
                            sharedResumeOnFocusGain = false;
                            bgPause(true);
                        }
                    }
                };
            }
            try {
                IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
                if (Build.VERSION.SDK_INT >= 33) {
                    ctx.getApplicationContext().registerReceiver(bgNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
                } else {
                    ctx.getApplicationContext().registerReceiver(bgNoisyReceiver, filter);
                }
                bgNoisyRegistered = true;
            } catch (Exception ignored) {
            }
        }

        static void unregisterNoisy(Context ctx) {
            if (!bgNoisyRegistered || bgNoisyReceiver == null || ctx == null) return;
            try {
                ctx.getApplicationContext().unregisterReceiver(bgNoisyReceiver);
            } catch (Exception ignored) {
            }
            bgNoisyRegistered = false;
        }

        static void acquireWakeLock(Context ctx) {
            if (ctx == null) return;
            try {
                if (bgWakeLock == null) {
                    PowerManager pm = (PowerManager) ctx.getApplicationContext().getSystemService(Context.POWER_SERVICE);
                    if (pm != null) {
                        bgWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Músicas:PlaybackService");
                        bgWakeLock.setReferenceCounted(false);
                    }
                }
                if (bgWakeLock != null) {
                    if (bgWakeLock.isHeld()) {
                        bgWakeLock.release();
                    }
                    bgWakeLock.acquire(60 * 60 * 1000L);
                }
            } catch (Exception ignored) {
            }
        }

        static void releaseWakeLock() {
            try {
                if (bgWakeLock != null && bgWakeLock.isHeld()) {
                    bgWakeLock.release();
                }
            } catch (Exception ignored) {
            }
        }

        static void cancelBgRetry() {
            if (bgRetryRunnable != null) {
                bgHandler.removeCallbacks(bgRetryRunnable);
                bgRetryRunnable = null;
            }
        }

        static void syncFromActivity(MusicPlayer act) {
            appCtx = act.getApplicationContext();
            sharedSession = act.mediaSession;
            sharedEngine = act.audioEngine;
            sharedAudioManager = act.audioManager;
            sharedFocusRequest = act.audioFocusRequest;
            sharedHasFocus = act.hasAudioFocus;
            sharedResumeOnFocusGain = act.resumeOnFocusGain;
            sharedIsPlaying = act.isPlaying;
            sharedIsPrepared = act.isPrepared;
            sharedIsRepeatOne = act.isRepeatOne;
            sharedIsShuffleOn = act.isShuffleOn;
            sharedPreciseSeek = act.preciseSeek;
            sharedQueueIndex = act.currentQueueIndex;
            sharedGeneration = act.playbackGeneration;
            sharedRetryCount = act.playbackRetryCount;
            sharedLastPosMs = act.lastKnownPlaybackPositionMs;
            sharedLastRetryStartMs = act.lastRetryStartMs;
            sharedQueue.clear();
            sharedQueue.addAll(act.queue);
            sharedOriginalQueue.clear();
            sharedOriginalQueue.addAll(act.originalQueue);
            if (act.currentQueueIndex >= 0 && act.currentQueueIndex < act.queue.size() && act.artCache != null) {
                Song current = act.queue.get(act.currentQueueIndex);
                Bitmap art = act.artCache.get(current.id);
                if (art != null) {
                    sharedArt = art;
                }
            }
        }

        static void restoreToActivity(MusicPlayer act) {
            act.mediaSession = sharedSession;
            act.audioEngine = sharedEngine;
            act.audioFocusRequest = sharedFocusRequest;
            act.hasAudioFocus = sharedHasFocus;
            act.resumeOnFocusGain = sharedResumeOnFocusGain;
            act.isPlaying = sharedIsPlaying;
            act.isPrepared = sharedIsPrepared;
            act.isRepeatOne = sharedIsRepeatOne;
            act.isShuffleOn = sharedIsShuffleOn;
            act.currentQueueIndex = sharedQueueIndex;
            act.playbackGeneration = sharedGeneration;
            act.playbackRetryCount = sharedRetryCount;
            act.lastKnownPlaybackPositionMs = sharedLastPosMs;
            act.lastRetryStartMs = sharedLastRetryStartMs;
            act.queue.clear();
            act.queue.addAll(sharedQueue);
            act.originalQueue.clear();
            act.originalQueue.addAll(sharedOriginalQueue);
            if (sharedArt != null && act.currentQueueIndex >= 0 && act.currentQueueIndex < act.queue.size() && act.artCache != null) {
                act.artCache.put(act.queue.get(act.currentQueueIndex).id, sharedArt);
            }
            if (act.mediaSession != null) {
                act.attachMediaSessionCallback();
            }
        }

        static Notification buildServiceNotification(Context ctx, Song song, boolean playing, Bitmap art) {
            ensureChannel(ctx);
            Intent openIntent = new Intent(ctx, MusicPlayer.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent contentPi = PendingIntent.getActivity(
                    ctx, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            int iconRes = ctx.getResources().getIdentifier("ic_notification", "drawable", ctx.getPackageName());
            if (iconRes == 0) {
                iconRes = android.R.drawable.ic_media_play;
            }

            PendingIntent prevPi = PendingIntent.getService(
                    ctx, 1, new Intent(ctx, PlaybackService.class).setAction(ACTION_PREV),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            PendingIntent playPi = PendingIntent.getService(
                    ctx, 2, new Intent(ctx, PlaybackService.class).setAction(ACTION_PLAY_PAUSE),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            PendingIntent nextPi = PendingIntent.getService(
                    ctx, 3, new Intent(ctx, PlaybackService.class).setAction(ACTION_NEXT),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder nb = new Notification.Builder(ctx, CHANNEL_ID)
                    .setContentTitle(song != null ? song.title : "Músicas")
                    .setContentText(song != null ? song.artist : "Reprodução em segundo plano")
                    .setSmallIcon(iconRes)
                    .setContentIntent(contentPi)
                    .setOngoing(playing)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .addAction(android.R.drawable.ic_media_previous, "Anterior", prevPi)
                    .addAction(
                            playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                            playing ? "Pausar" : "Reproduzir",
                            playPi)
                    .addAction(android.R.drawable.ic_media_next, "Próxima", nextPi);

            if (sharedSession != null) {
                nb.setStyle(new Notification.MediaStyle()
                        .setMediaSession(sharedSession.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
            }
            if (art != null) {
                nb.setLargeIcon(art);
            }
            return nb.build();
        }

        static void syncServiceState(Context ctx, Notification notif, boolean keepForeground) {
            if (ctx == null) return;
            Context app = ctx.getApplicationContext();
            appCtx = app;
            lastNotification = notif;
            try {
                if (keepForeground) {
                    Intent i = new Intent(app, PlaybackService.class);
                    i.setAction(ACTION_START_FG);
                    app.startForegroundService(i);
                } else if (fgActive) {
                    Intent i = new Intent(app, PlaybackService.class);
                    i.setAction(ACTION_UPDATE_FG);
                    app.startService(i);
                } else if (notif != null) {
                    if (Build.VERSION.SDK_INT < 33
                            || app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm != null) {
                            nm.notify(NOTIFICATION_ID, notif);
                        }
                    }
                }
            } catch (Exception ignored) {
                try {
                    if (notif != null && (Build.VERSION.SDK_INT < 33
                            || app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
                        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm != null) {
                            nm.notify(NOTIFICATION_ID, notif);
                        }
                    }
                } catch (Exception ignored2) {
                }
            }
        }

        static void stopAndRelease(Context ctx) {
            cancelBgRetry();
            releaseWakeLock();
            if (sharedEngine != null) {
                NativeAudioEngine old = sharedEngine;
                sharedEngine = null;
                old.release();
            }
            sharedIsPlaying = false;
            sharedIsPrepared = false;
            sharedResumeOnFocusGain = false;
            bgAbandonFocus();
            if (sharedSession != null) {
                try {
                    sharedSession.setActive(false);
                    sharedSession.release();
                } catch (Exception ignored) {
                }
                sharedSession = null;
            }
            if (ctx != null) {
                unregisterNoisy(ctx);
                try {
                    Intent i = new Intent(ctx.getApplicationContext(), PlaybackService.class);
                    i.setAction(ACTION_STOP_FG);
                    ctx.getApplicationContext().startService(i);
                } catch (Exception ignored) {
                }
                try {
                    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) {
                        nm.cancel(NOTIFICATION_ID);
                    }
                } catch (Exception ignored) {
                }
            }
        }

        static boolean bgRequestFocus() {
            if (appCtx == null) return false;
            if (sharedAudioManager == null) {
                sharedAudioManager = (AudioManager) appCtx.getSystemService(Context.AUDIO_SERVICE);
            }
            if (sharedAudioManager == null) return false;
            if (sharedFocusRequest == null) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build();
                sharedFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(attrs)
                        .setAcceptsDelayedFocusGain(true)
                        .setWillPauseWhenDucked(false)
                        .setOnAudioFocusChangeListener(bgFocusListener, bgHandler)
                        .build();
            }
            int res = sharedAudioManager.requestAudioFocus(sharedFocusRequest);
            sharedHasFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            return sharedHasFocus;
        }

        static void bgAbandonFocus() {
            if (sharedAudioManager != null && sharedFocusRequest != null) {
                try {
                    sharedAudioManager.abandonAudioFocusRequest(sharedFocusRequest);
                } catch (Exception ignored) {
                }
            }
            sharedHasFocus = false;
        }

        static void bgUpdateSessionMetadata(Song song, Bitmap art) {
            if (sharedSession == null || song == null) return;
            MediaMetadata.Builder mb = new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, song.title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, song.artist)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, song.album)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, song.durationMs);
            if (art != null) {
                mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
            }
            try {
                sharedSession.setMetadata(mb.build());
            } catch (Exception ignored) {
            }
        }

        static void bgUpdateSessionState() {
            if (sharedSession == null) return;
            long pos = 0;
            if (sharedEngine != null && sharedIsPrepared) {
                pos = Math.max(0, sharedEngine.getCurrentPositionMs());
            }
            long actions = PlaybackState.ACTION_PLAY
                    | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_STOP
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    | PlaybackState.ACTION_SEEK_TO;
            int state = sharedIsPlaying ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
            PlaybackState.Builder pb = new PlaybackState.Builder()
                    .setActions(actions)
                    .setState(state, pos, sharedIsPlaying ? 1.0f : 0.0f);
            try {
                sharedSession.setPlaybackState(pb.build());
            } catch (Exception ignored) {
            }
        }

        static void bgUpdateNotification() {
            if (appCtx == null) return;
            if (sharedQueueIndex < 0 || sharedQueueIndex >= sharedQueue.size()) return;
            Song song = sharedQueue.get(sharedQueueIndex);
            bgUpdateSessionState();
            Notification notif = buildServiceNotification(appCtx, song, sharedIsPlaying, sharedArt);
            syncServiceState(appCtx, notif, sharedIsPlaying);
        }

        static void bgPause(boolean abandonFocus) {
            cancelBgRetry();
            if (sharedEngine != null) {
                sharedEngine.pause();
            }
            sharedIsPlaying = false;
            releaseWakeLock();
            if (abandonFocus) {
                bgAbandonFocus();
            }
            bgUpdateNotification();
        }

        static void bgResume() {
            if (sharedEngine == null || !sharedIsPrepared) return;
            if (!bgRequestFocus()) {
                sharedResumeOnFocusGain = true;
                return;
            }
            if (appCtx != null) acquireWakeLock(appCtx);
            sharedEngine.setVolume(1.0f);
            sharedEngine.play();
            sharedIsPlaying = true;
            bgUpdateNotification();
        }

        static void bgTogglePlayPause() {
            if (bgRetryRunnable != null) {
                cancelBgRetry();
                sharedIsPlaying = false;
                releaseWakeLock();
                bgAbandonFocus();
                bgUpdateNotification();
                return;
            }
            if (sharedEngine == null) {
                if (!sharedQueue.isEmpty() && sharedQueueIndex >= 0) {
                    bgStartCurrentAt(0, false);
                }
                return;
            }
            if (!sharedIsPrepared) return;
            if (sharedIsPlaying) {
                sharedResumeOnFocusGain = false;
                bgPause(true);
            } else {
                bgResume();
            }
        }

        static void bgSeekTo(int ms) {
            if (sharedEngine == null || !sharedIsPrepared) return;
            int dur = Math.max(0, sharedEngine.getDurationMs());
            int safeMax = dur > 250 ? dur - 250 : dur;
            int target = Math.max(0, Math.min(ms, safeMax));
            sharedLastPosMs = target;
            sharedEngine.seekTo(target);
            bgUpdateSessionState();
        }

        static void bgPlayNext() {
            if (sharedQueue.isEmpty()) return;
            cancelBgRetry();
            sharedRetryCount = 0;
            sharedLastPosMs = 0;
            sharedQueueIndex = (sharedQueueIndex + 1) % sharedQueue.size();
            bgStartCurrentAt(0, false);
        }

        static void bgPlayPrevious() {
            if (sharedQueue.isEmpty()) return;
            if (sharedEngine != null && sharedIsPrepared && sharedEngine.getCurrentPositionMs() > 3000) {
                bgSeekTo(0);
                return;
            }
            cancelBgRetry();
            sharedRetryCount = 0;
            sharedLastPosMs = 0;
            sharedQueueIndex = (sharedQueueIndex - 1 + sharedQueue.size()) % sharedQueue.size();
            bgStartCurrentAt(0, false);
        }

        static void bgStartCurrentAt(int startPositionMs, boolean isRetry) {
            if (appCtx == null || sharedQueueIndex < 0 || sharedQueueIndex >= sharedQueue.size()) return;
            cancelBgRetry();
            sharedGeneration++;
            final int gen = sharedGeneration;
            sharedIsPrepared = false;
            if (sharedEngine != null) {
                NativeAudioEngine old = sharedEngine;
                sharedEngine = null;
                old.release();
            }
            final Song song = sharedQueue.get(sharedQueueIndex);
            if (!isRetry) {
                sharedArt = null;
            }
            sharedResumeOnFocusGain = false;
            sharedLastRetryStartMs = Math.max(0, startPositionMs);
            sharedLastPosMs = Math.max(0, startPositionMs);

            sharedEngine = new NativeAudioEngine(
                    appCtx,
                    song.uri,
                    song.durationMs,
                    gen,
                    sharedPreciseSeek,
                    bgHandler,
                    new EngineListener() {
                        @Override
                        public void onPrepared(int g, int durationMs) {
                            MusicPlayer ui = uiRef;
                            if (ui != null && !ui.isDestroyedState) {
                                ui.handleEnginePrepared(g, song, startPositionMs, durationMs);
                                return;
                            }
                            if (g != sharedGeneration || sharedEngine == null) return;
                            sharedIsPrepared = true;
                            int dur = Math.max(1, durationMs);
                            int safeMax = dur > 250 ? dur - 250 : dur;
                            int safeStart = Math.max(0, Math.min(startPositionMs, safeMax));
                            if (safeStart > 0) {
                                sharedEngine.seekTo(safeStart);
                                sharedLastPosMs = safeStart;
                            }
                            if (bgRequestFocus()) {
                                acquireWakeLock(appCtx);
                                sharedEngine.setVolume(1.0f);
                                sharedEngine.play();
                                sharedIsPlaying = true;
                            } else {
                                sharedEngine.pause();
                                sharedIsPlaying = false;
                                sharedResumeOnFocusGain = true;
                            }
                            bgUpdateSessionMetadata(song, sharedArt);
                            bgUpdateNotification();
                        }

                        @Override
                        public void onSeekComplete(int g, int positionMs) {
                            MusicPlayer ui = uiRef;
                            if (ui != null && !ui.isDestroyedState) {
                                ui.handleEngineSeekComplete(g, positionMs);
                                return;
                            }
                            if (g != sharedGeneration || sharedEngine == null) return;
                            int dur = Math.max(1, sharedEngine.getDurationMs());
                            sharedLastPosMs = Math.max(0, Math.min(positionMs, dur));
                            bgUpdateSessionState();
                        }

                        @Override
                        public void onCompleted(int g) {
                            MusicPlayer ui = uiRef;
                            if (ui != null && !ui.isDestroyedState) {
                                ui.handleEngineCompleted(g);
                                return;
                            }
                            if (g != sharedGeneration || sharedEngine == null) return;
                            sharedRetryCount = 0;
                            if (sharedIsRepeatOne) {
                                sharedIsPlaying = true;
                                sharedLastPosMs = 0;
                                sharedEngine.seekTo(0);
                                sharedEngine.play();
                                bgUpdateNotification();
                                return;
                            }
                            bgPlayNext();
                        }

                        @Override
                        public void onError(int g, String message) {
                            MusicPlayer ui = uiRef;
                            if (ui != null && !ui.isDestroyedState) {
                                ui.handleEngineError(g, song, message);
                                return;
                            }
                            if (g != sharedGeneration) return;
                            int resumePos = sharedLastPosMs;
                            if (sharedEngine != null) {
                                resumePos = Math.max(resumePos, sharedEngine.getCurrentPositionMs());
                            }
                            int safeMax = song.durationMs > 250 ? (int) (song.durationMs - 250) : Math.max(0, (int) song.durationMs);
                            resumePos = safeMax > 0 ? Math.max(0, Math.min(resumePos, safeMax)) : 0;

                            sharedGeneration++;
                            sharedIsPrepared = false;
                            if (sharedEngine != null) {
                                NativeAudioEngine old = sharedEngine;
                                sharedEngine = null;
                                old.release();
                            }

                            if (sharedRetryCount < MAX_PLAYBACK_RETRIES) {
                                sharedRetryCount++;
                                final int retryPos = resumePos;
                                final int retryGen = sharedGeneration;
                                final long retrySongId = song.id;
                                sharedLastPosMs = retryPos;
                                bgRetryRunnable = () -> {
                                    bgRetryRunnable = null;
                                    if (retryGen != sharedGeneration) return;
                                    if (sharedQueueIndex < 0 || sharedQueueIndex >= sharedQueue.size()
                                            || sharedQueue.get(sharedQueueIndex).id != retrySongId) {
                                        return;
                                    }
                                    bgStartCurrentAt(retryPos, true);
                                };
                                bgHandler.postDelayed(bgRetryRunnable, RETRY_DELAY_MS);
                                return;
                            }

                            sharedRetryCount = 0;
                            sharedIsPlaying = false;
                            releaseWakeLock();
                            bgAbandonFocus();
                            bgUpdateNotification();
                        }
                    }
            );
            sharedEngine.start();
        }

        private void promoteForeground(Notification notif) {
            Notification n = notif;
            if (n == null) {
                Song current = (sharedQueueIndex >= 0 && sharedQueueIndex < sharedQueue.size())
                        ? sharedQueue.get(sharedQueueIndex) : null;
                n = buildServiceNotification(this, current, sharedIsPlaying, sharedArt);
            }
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                } else {
                    startForeground(NOTIFICATION_ID, n);
                }
                fgActive = true;
            } catch (Exception ignored) {
            }
        }

        @Override
        public void onCreate() {
            super.onCreate();
            appCtx = getApplicationContext();
            ensureChannel(appCtx);
            ensureNoisyReceiver(appCtx);
        }

        @Override
        public int onStartCommand(Intent intent, int flags, int startId) {
            appCtx = getApplicationContext();
            ensureChannel(appCtx);
            ensureNoisyReceiver(appCtx);
            String action = intent != null ? intent.getAction() : null;

            if (ACTION_STOP_FG.equals(action)) {
                releaseWakeLock();
                fgActive = false;
                stopForeground(STOP_FOREGROUND_REMOVE);
                stopSelf();
                return START_NOT_STICKY;
            }

            if (ACTION_PREV.equals(action)) {
                MusicPlayer ui = uiRef;
                if (ui != null && !ui.isDestroyedState) ui.playPrevious();
                else bgPlayPrevious();
            } else if (ACTION_PLAY_PAUSE.equals(action)) {
                MusicPlayer ui = uiRef;
                if (ui != null && !ui.isDestroyedState) ui.togglePlayPause();
                else bgTogglePlayPause();
            } else if (ACTION_NEXT.equals(action)) {
                MusicPlayer ui = uiRef;
                if (ui != null && !ui.isDestroyedState) ui.playNext();
                else bgPlayNext();
            }

            if (ACTION_START_FG.equals(action) || sharedIsPlaying || sharedResumeOnFocusGain || bgRetryRunnable != null) {
                promoteForeground(lastNotification);
                if (sharedIsPlaying) {
                    acquireWakeLock(this);
                }
                return START_STICKY;
            }

            if (ACTION_UPDATE_FG.equals(action)) {
                releaseWakeLock();
                if (fgActive) {
                    stopForeground(STOP_FOREGROUND_DETACH);
                    fgActive = false;
                }
                if (lastNotification != null && (Build.VERSION.SDK_INT < 33
                        || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
                    try {
                        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm != null) {
                            nm.notify(NOTIFICATION_ID, lastNotification);
                        }
                    } catch (SecurityException ignored) {
                    }
                }
                return START_NOT_STICKY;
            }

            if (fgActive) {
                promoteForeground(lastNotification);
            }
            return START_NOT_STICKY;
        }

        @Override
        public void onTaskRemoved(Intent rootIntent) {
            if (sharedIsPlaying || sharedResumeOnFocusGain || bgRetryRunnable != null) {
                promoteForeground(lastNotification);
                return;
            }
            releaseWakeLock();
            fgActive = false;
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }

        @Override
        public void onDestroy() {
            releaseWakeLock();
            fgActive = false;
            super.onDestroy();
        }

        @Override
        public IBinder onBind(Intent intent) {
            return null;
        }
    }

    private static class Song {
        final long id;
        final String title;
        final String artist;
        final String album;
        final long albumId;
        final int trackNumber;
        final long durationMs;
        final long sizeBytes;
        final String mimeType;
        final Uri uri;
        final String path;
        String cachedCodec;
        String cachedContainer;
        int cachedBitrateKbps;
        boolean metaLoaded;

        Song(long id, String title, String artist, String album, long albumId, int trackNumber,
             long durationMs, long sizeBytes, String mimeType, Uri uri, String path) {
            this.id = id;
            this.title = title != null && !title.isEmpty() ? title : "Sem título";
            this.artist = artist != null && !artist.isEmpty() ? artist : "Desconhecido";
            this.album = album != null ? album : "";
            this.albumId = albumId;
            this.trackNumber = Math.max(0, trackNumber);
            this.durationMs = Math.max(0, durationMs);
            this.sizeBytes = Math.max(0, sizeBytes);
            this.mimeType = mimeType != null ? mimeType : "";
            this.uri = uri;
            this.path = path != null ? path : "";
        }
    }

    private static class Album {
        final String key;
        final String name;
        String artist;
        final long albumId;
        final List<Song> songs = new ArrayList<>();
        long totalDurationMs;

        Album(String key, String name, String artist, long albumId) {
            this.key = key;
            this.name = name;
            this.artist = artist;
            this.albumId = albumId;
        }
    }

    private static class Playlist {
        final String id;
        String name;
        final List<Long> songIds = new ArrayList<>();
        final List<String> rawEntries = new ArrayList<>();

        Playlist(String id, String name) {
            this.id = (id != null && !id.trim().isEmpty()) ? id.trim() : UUID.randomUUID().toString();
            this.name = (name != null && !name.trim().isEmpty()) ? name.trim() : "Playlist";
        }
    }

    private static class ThemeColors {
        final boolean dark;
        final int bg;
        final int surface;
        final int surfaceAlt;
        final int text;
        final int textDim;
        final int border;
        final int accent;
        final int accentText;
        final int accentYellow;
        final int accentPink;
        final int accentGreen;
        final int accentBlue;
        final int accentPurple;
        final int accentOrange;

        ThemeColors(boolean dark, int accent) {
            this.dark = dark;
            if (dark) {
                bg = 0xFF19181A;
                surface = 0xFF221F22;
                surfaceAlt = 0xFF2D2A2E;
                text = 0xFFFCFCFA;
                textDim = 0xFF939293;
                border = 0xFF403E41;
            } else {
                bg = 0xFFFCFCFA;
                surface = 0xFFF2F1EF;
                surfaceAlt = 0xFFE6E4E1;
                text = 0xFF2D2A2E;
                textDim = 0xFF727072;
                border = 0xFFD0CECB;
            }
            this.accent = accent;
            this.accentText = 0xFF2D2A2E;
            accentYellow = 0xFFFFD866;
            accentPink = 0xFFFF6188;
            accentGreen = 0xFFA9DC76;
            accentBlue = 0xFF78DCE8;
            accentPurple = 0xFFAB9DF2;
            accentOrange = 0xFFFC9867;
        }
    }

    private SharedPreferences prefs;
    private BackupManager backupManager;
    private ThemeColors theme;
    private int themeMode = THEME_AUTO;
    private int accentIndex = 0;
    private int sortMode = SORT_TITLE;
    private boolean preciseSeek = false;
    private boolean showFileInfo = false;
    private boolean welcomeSeen = false;
    private int currentPage = PAGE_LIBRARY;
    private boolean isLargeScreen = false;

    private final List<Song> allSongs = new ArrayList<>();
    private final List<Song> displayedSongs = new ArrayList<>();
    private final List<Album> allAlbums = new ArrayList<>();
    private final List<Album> displayedAlbums = new ArrayList<>();
    private final List<Song> displayedAlbumSongs = new ArrayList<>();
    private final List<Song> queue = new ArrayList<>();
    private final List<Song> originalQueue = new ArrayList<>();
    private final Set<Long> favoriteIds = new HashSet<>();
    private final List<Playlist> playlists = new ArrayList<>();
    private String activePlaylistId = null;
    private String activeAlbumKey = null;
    private String pendingExportPlaylistId = null;
    private int currentQueueIndex = -1;
    private boolean isShuffleOn = false;
    private String currentSearchQuery = "";

    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;
    private boolean hasAudioFocus = false;
    private boolean resumeOnFocusGain = false;

    private NativeAudioEngine audioEngine;
    private MediaSession mediaSession;
    private NotificationManager notificationManager;
    private int playbackGeneration = 0;
    private int playbackRetryCount = 0;
    private int lastKnownPlaybackPositionMs = 0;
    private int lastRetryStartMs = 0;
    private Runnable pendingRetryRunnable = null;
    private boolean isPlaying = false;
    private boolean isPrepared = false;
    private boolean isSeeking = false;
    private boolean isRepeatOne = false;
    private boolean isSearchOpen = false;
    private boolean isPlayerOpen = false;
    private boolean isQueueOpen = false;
    private boolean isDrawerOpen = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private LruCache<Long, Bitmap> artCache;

    private FrameLayout rootLayout;
    private LinearLayout shellRow;
    private LinearLayout sidebarContainer;
    private LinearLayout mainContainer;
    private LinearLayout headerLayout;
    private View menuBtn;
    private TextView pageTitleText;
    private TextView headerStatsText;
    private View searchIconBtn;
    private EditText searchInput;
    private View searchClearBtn;
    private View headerSpacer;
    private FrameLayout contentHost;
    private FrameLayout libraryPane;
    private HorizontalScrollView playlistActionScroll;
    private LinearLayout playlistActionBar;
    private ListView songListView;
    private TextView emptyListText;
    private SongAdapter songAdapter;
    private FrameLayout shuffleBtn;
    private FrameLayout albumsPane;
    private GridView albumsGridView;
    private TextView emptyAlbumsText;
    private AlbumAdapter albumAdapter;
    private FrameLayout albumDetailPane;
    private ListView albumSongsListView;
    private FrameLayout albumDetailArtFrame;
    private ImageView albumDetailArt;
    private TextView albumDetailTitle;
    private TextView albumDetailSubtitle;
    private AlbumSongAdapter albumSongAdapter;
    private FrameLayout queuePagePane;
    private ListView queuePageListView;
    private ScrollView changelogPane;
    private ScrollView settingsPane;

    private LinearLayout miniPlayer;
    private ImageView miniArt;
    private TextView miniTitle;
    private TextView miniArtist;
    private IconView miniPlayBtn;
    private View miniProgressTrack;
    private View miniProgressFill;

    private FrameLayout fullPlayerOverlay;
    private LinearLayout fullPlayerCard;
    private View fullPlayerTopSpacer;
    private View fullPlayerMidSpacer;
    private View fullPlayerBottomSpacer;
    private ImageView fullArt;
    private TextView fullTitle;
    private TextView fullArtist;
    private SeekBar fullSeekBar;
    private TextView fullElapsed;
    private TextView fullTotal;
    private LinearLayout fullControlsRow;
    private IconView fullPlayBtn;
    private IconView fullFavBtn;
    private IconView fullRepeatBtn;
    private IconView fullShuffleQueueBtn;
    private LinearLayout fullQueueBtn;
    private LinearLayout fileInfoContainer;
    private TextView pillCodec;
    private TextView pillContainer;
    private TextView pillBitrate;
    private TextView pillSize;

    private FrameLayout queueOverlay;
    private ListView queueListView;
    private QueueAdapter queueAdapter;

    private FrameLayout drawerBackdrop;
    private LinearLayout drawerPanel;
    private FrameLayout modalBackdrop;
    private FrameLayout toastContainer;
    private TextView toastText;

    private float miniTouchStartY;
    private float playerTouchStartY;
    private boolean miniDragging = false;
    private boolean playerDragging = false;
    private int touchSlop;
    private boolean isFormattingSearch = false;
    private boolean isDestroyedState = false;
    private int insetLeft = 0;
    private int insetTop = 0;
    private int insetRight = 0;
    private int insetBottom = 0;

    private final Runnable hideToastRunnable = () -> {
        if (toastContainer != null) {
            toastContainer.animate().alpha(0f).translationY(dp(14)).setDuration(180).withEndAction(() -> {
                if (toastContainer != null) {
                    toastContainer.setVisibility(View.GONE);
                }
            }).start();
        }
    };

    private final Runnable progressTicker = new Runnable() {
        @Override
        public void run() {
            if (isDestroyedState) return;
            updateProgressUi();
            handler.postDelayed(this, 180);
        }
    };

    private final AudioManager.OnAudioFocusChangeListener focusChangeListener = this::handleAudioFocusChange;

    private void handleAudioFocusChange(int focusChange) {
        if (isDestroyedState) return;
        switch (focusChange) {
            case AudioManager.AUDIOFOCUS_GAIN:
                hasAudioFocus = true;
                setPlayerVolume(1.0f);
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false;
                    resumePlaybackInternal();
                }
                break;
            case AudioManager.AUDIOFOCUS_LOSS:
                hasAudioFocus = false;
                resumeOnFocusGain = false;
                pausePlaybackInternal(true);
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                hasAudioFocus = false;
                resumeOnFocusGain = isPlaying;
                pausePlaybackInternal(false);
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                setPlayerVolume(0.2f);
                break;
            default:
                break;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        backupManager = new BackupManager(this);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();

        int maxMemoryKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSizeKb = Math.max(2048, maxMemoryKb / 8);
        artCache = new LruCache<Long, Bitmap>(cacheSizeKb) {
            @Override
            protected int sizeOf(Long key, Bitmap value) {
                return Math.max(1, value.getByteCount() / 1024);
            }
        };

        loadPreferences();
        resolveTheme();
        isLargeScreen = computeIsLargeScreen(getResources().getConfiguration());

        PlaybackService.appCtx = getApplicationContext();
        PlaybackService.uiRef = this;
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (PlaybackService.hasLiveSession()) {
            PlaybackService.restoreToActivity(this);
        }
        if (mediaSession == null) {
            initMediaSession();
        }
        createNotificationChannel();
        PlaybackService.ensureNoisyReceiver(getApplicationContext());
        buildUi();
        setContentView(rootLayout);
        applySystemBars();
        applySystemInsets();
        syncPlaybackToUi();
        if (isPlaying) {
            handler.removeCallbacks(progressTicker);
            handler.post(progressTicker);
        }
        checkPermissionsAndLoad();

        if (!welcomeSeen) {
            handler.post(this::showWelcomeModal);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        PlaybackService.uiRef = this;
        if (PlaybackService.sharedEngine != audioEngine || PlaybackService.sharedQueueIndex != currentQueueIndex) {
            if (PlaybackService.hasLiveSession()) {
                PlaybackService.restoreToActivity(this);
                syncPlaybackToUi();
                if (queueAdapter != null) queueAdapter.notifyDataSetChanged();
            }
        }
        if (isPlaying && isPrepared) {
            handler.removeCallbacks(progressTicker);
            handler.post(progressTicker);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean wasLarge = isLargeScreen;
        isLargeScreen = computeIsLargeScreen(newConfig);
        if (themeMode == THEME_AUTO || wasLarge != isLargeScreen) {
            resolveTheme();
            rebuildUiPreservingState();
        }
    }

    @Override
    protected void onDestroy() {
        isDestroyedState = true;
        handler.removeCallbacks(progressTicker);
        handler.removeCallbacks(hideToastRunnable);
        boolean keepAlive = isPlaying || resumeOnFocusGain || pendingRetryRunnable != null || PlaybackService.bgRetryRunnable != null;
        if (keepAlive) {
            PlaybackService.syncFromActivity(this);
            cancelPendingRetry();
            PlaybackService.uiRef = null;
            if (currentQueueIndex >= 0 && currentQueueIndex < queue.size()) {
                Song song = queue.get(currentQueueIndex);
                Bitmap art = artCache != null ? artCache.get(song.id) : PlaybackService.sharedArt;
                Notification notif = PlaybackService.buildServiceNotification(getApplicationContext(), song, isPlaying, art);
                PlaybackService.syncServiceState(getApplicationContext(), notif, true);
            }
        } else {
            PlaybackService.uiRef = null;
            cancelPendingRetry();
            releaseMediaPlayer();
            PlaybackService.stopAndRelease(getApplicationContext());
            mediaSession = null;
        }
        executor.shutdownNow();
        super.onDestroy();
    }

    private boolean computeIsLargeScreen(Configuration cfg) {
        return cfg.smallestScreenWidthDp >= 600 || cfg.screenWidthDp >= 720;
    }

    private void loadPreferences() {
        themeMode = prefs.getInt(KEY_THEME_MODE, THEME_AUTO);
        accentIndex = prefs.getInt(KEY_ACCENT_INDEX, 0);
        if (accentIndex < 0 || accentIndex >= ACCENT_COLORS.length) {
            accentIndex = 0;
        }
        sortMode = prefs.getInt(KEY_SORT_MODE, SORT_TITLE);
        preciseSeek = prefs.getBoolean(KEY_PRECISE_SEEK, false);
        showFileInfo = prefs.getBoolean(KEY_SHOW_FILE_INFO, false);
        isRepeatOne = prefs.getBoolean(KEY_REPEAT_ONE, false);
        welcomeSeen = prefs.getBoolean(KEY_WELCOME_SEEN, false);
        favoriteIds.clear();
        String favRaw = prefs.getString(KEY_FAVORITES, "[]");
        try {
            JSONArray arr = new JSONArray(favRaw);
            for (int i = 0; i < arr.length(); i++) {
                favoriteIds.add(arr.getLong(i));
            }
        } catch (Exception ignored) {
        }
        loadPlaylistsFromPrefsAndDisk();
    }

    private void savePreferencesAndNotifyBackup() {
        SharedPreferences.Editor ed = prefs.edit();
        ed.putInt(KEY_THEME_MODE, themeMode);
        ed.putInt(KEY_ACCENT_INDEX, accentIndex);
        ed.putInt(KEY_SORT_MODE, sortMode);
        ed.putBoolean(KEY_PRECISE_SEEK, preciseSeek);
        ed.putBoolean(KEY_SHOW_FILE_INFO, showFileInfo);
        ed.putBoolean(KEY_REPEAT_ONE, isRepeatOne);
        ed.putBoolean(KEY_WELCOME_SEEN, welcomeSeen);
        JSONArray favArr = new JSONArray();
        for (Long id : favoriteIds) {
            favArr.put(id);
        }
        ed.putString(KEY_FAVORITES, favArr.toString());
        ed.putString(KEY_PLAYLISTS, serializePlaylistsJson().toString());
        ed.apply();
        if (backupManager != null) {
            backupManager.dataChanged();
        }
    }

    private File getPlaylistsDir() {
        File dir = new File(getFilesDir(), "playlists");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private JSONArray serializePlaylistsJson() {
        JSONArray arr = new JSONArray();
        for (Playlist p : playlists) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                JSONArray ids = new JSONArray();
                for (Long sid : p.songIds) {
                    ids.put(sid);
                }
                o.put("songIds", ids);
                JSONArray raw = new JSONArray();
                for (String r : p.rawEntries) {
                    raw.put(r);
                }
                o.put("rawEntries", raw);
                arr.put(o);
            } catch (Exception ignored) {
            }
        }
        return arr;
    }

    private void loadPlaylistsFromPrefsAndDisk() {
        playlists.clear();
        Set<String> seenIds = new HashSet<>();
        String plRaw = prefs.getString(KEY_PLAYLISTS, "[]");
        try {
            JSONArray arr = new JSONArray(plRaw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String id = o.optString("id", UUID.randomUUID().toString());
                String name = o.optString("name", "Playlist");
                Playlist p = new Playlist(id, name);
                JSONArray ids = o.optJSONArray("songIds");
                if (ids != null) {
                    for (int j = 0; j < ids.length(); j++) {
                        long sid = ids.getLong(j);
                        if (!p.songIds.contains(sid)) {
                            p.songIds.add(sid);
                        }
                    }
                }
                JSONArray raw = o.optJSONArray("rawEntries");
                if (raw != null) {
                    for (int j = 0; j < raw.length(); j++) {
                        String entry = raw.optString(j, "").trim();
                        if (!entry.isEmpty()) {
                            p.rawEntries.add(entry);
                        }
                    }
                }
                playlists.add(p);
                seenIds.add(p.id);
            }
        } catch (Exception ignored) {
        }
        try {
            File dir = getPlaylistsDir();
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (!f.isFile() || !f.getName().toLowerCase(Locale.ROOT).endsWith(".m3u")) continue;
                    String id = f.getName().substring(0, f.getName().length() - 4);
                    if (seenIds.contains(id)) continue;
                    String text = readFileUtf8(f);
                    if (text != null && !text.trim().isEmpty()) {
                        Playlist p = parseM3uToPlaylist(id, text, id);
                        playlists.add(p);
                        seenIds.add(p.id);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private String readFileUtf8(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[2048];
            int n;
            while ((n = fis.read(buf)) >= 0) {
                bos.write(buf, 0, n);
            }
            return bos.toString(StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return null;
        }
    }

    private void savePlaylistM3uFile(Playlist p) {
        if (p == null) return;
        File f = new File(getPlaylistsDir(), p.id + ".m3u");
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(formatPlaylistAsM3u(p).getBytes(StandardCharsets.UTF_8));
            fos.flush();
        } catch (Exception ignored) {
        }
    }

    private void deletePlaylistM3uFile(String id) {
        if (id == null || id.isEmpty()) return;
        try {
            File f = new File(getPlaylistsDir(), id + ".m3u");
            if (f.exists()) {
                f.delete();
            }
        } catch (Exception ignored) {
        }
    }

    private String formatPlaylistAsM3u(Playlist p) {
        StringBuilder sb = new StringBuilder();
        sb.append("#EXTM3U\n");
        sb.append("#PLAYLIST:").append(p.name.replace('\n', ' ').replace('\r', ' ')).append('\n');
        for (Long sid : p.songIds) {
            Song s = findSongById(sid);
            if (s != null) {
                long sec = Math.max(0L, s.durationMs / 1000L);
                sb.append("#EXTINF:").append(sec).append(',')
                        .append(s.artist.replace('\n', ' '))
                        .append(" - ")
                        .append(s.title.replace('\n', ' '))
                        .append('\n');
                if (s.path != null && !s.path.isEmpty()) {
                    sb.append(s.path).append('\n');
                } else {
                    sb.append(s.uri.toString()).append('\n');
                }
            }
        }
        for (String raw : p.rawEntries) {
            if (raw != null && !raw.trim().isEmpty()) {
                sb.append(raw.trim()).append('\n');
            }
        }
        return sb.toString();
    }

    private Playlist parseM3uToPlaylist(String id, String rawContent, String fallbackName) {
        String content = rawContent;
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        String name = fallbackName != null && !fallbackName.trim().isEmpty() ? fallbackName.trim() : "Playlist";
        Playlist p = new Playlist(id, name);
        String pendingExtInf = null;
        String[] lines = content.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.startsWith("#PLAYLIST:")) {
                String parsedName = trimmed.substring(10).trim();
                if (!parsedName.isEmpty()) {
                    p.name = parsedName;
                }
                continue;
            }
            if (trimmed.startsWith("#EXTINF:")) {
                int comma = trimmed.indexOf(',');
                if (comma >= 0 && comma + 1 < trimmed.length()) {
                    pendingExtInf = trimmed.substring(comma + 1).trim();
                }
                continue;
            }
            if (trimmed.startsWith("#")) {
                continue;
            }
            Song matched = resolveSongForM3uEntry(trimmed, pendingExtInf);
            pendingExtInf = null;
            if (matched != null) {
                if (!p.songIds.contains(matched.id)) {
                    p.songIds.add(matched.id);
                }
            } else {
                p.rawEntries.add(trimmed);
            }
        }
        return p;
    }

    private Song resolveSongForM3uEntry(String entry, String extInf) {
        if (allSongs.isEmpty()) return null;
        String normalizedEntry = entry.replace('\\', '/');
        String baseName = normalizedEntry;
        int slash = normalizedEntry.lastIndexOf('/');
        if (slash >= 0 && slash + 1 < normalizedEntry.length()) {
            baseName = normalizedEntry.substring(slash + 1);
        }

        for (Song s : allSongs) {
            if (s.uri.toString().equals(entry)) {
                return s;
            }
        }
        for (Song s : allSongs) {
            if (!s.path.isEmpty() && s.path.replace('\\', '/').equalsIgnoreCase(normalizedEntry)) {
                return s;
            }
        }
        if (!baseName.isEmpty() && !entry.startsWith("content://")) {
            for (Song s : allSongs) {
                if (!s.path.isEmpty()) {
                    String sp = s.path.replace('\\', '/');
                    int ss = sp.lastIndexOf('/');
                    String sBase = ss >= 0 && ss + 1 < sp.length() ? sp.substring(ss + 1) : sp;
                    if (sBase.equalsIgnoreCase(baseName)) {
                        return s;
                    }
                }
            }
        }
        if (extInf != null && !extInf.isEmpty()) {
            String extLower = extInf.toLowerCase(Locale.ROOT);
            int dash = extInf.indexOf(" - ");
            if (dash > 0 && dash + 3 < extInf.length()) {
                String a = extInf.substring(0, dash).trim().toLowerCase(Locale.ROOT);
                String t = extInf.substring(dash + 3).trim().toLowerCase(Locale.ROOT);
                for (Song s : allSongs) {
                    if (s.title.toLowerCase(Locale.ROOT).equals(t)
                            && s.artist.toLowerCase(Locale.ROOT).equals(a)) {
                        return s;
                    }
                }
                for (Song s : allSongs) {
                    if (s.title.toLowerCase(Locale.ROOT).equals(t)) {
                        return s;
                    }
                }
            }
            for (Song s : allSongs) {
                if (s.title.toLowerCase(Locale.ROOT).equals(extLower)) {
                    return s;
                }
            }
        }
        return null;
    }

    private void resolveAllPlaylistRawEntries() {
        boolean changed = false;
        for (Playlist p : playlists) {
            if (p.rawEntries.isEmpty()) continue;
            boolean pChanged = false;
            List<String> remaining = new ArrayList<>();
            for (String entry : p.rawEntries) {
                Song matched = resolveSongForM3uEntry(entry, null);
                if (matched != null) {
                    if (!p.songIds.contains(matched.id)) {
                        p.songIds.add(matched.id);
                    }
                    pChanged = true;
                    changed = true;
                } else {
                    remaining.add(entry);
                }
            }
            p.rawEntries.clear();
            p.rawEntries.addAll(remaining);
            if (pChanged) {
                savePlaylistM3uFile(p);
            }
        }
        if (changed) {
            savePreferencesAndNotifyBackup();
        }
    }

    private Song findSongById(long id) {
        for (Song s : allSongs) {
            if (s.id == id) return s;
        }
        return null;
    }

    private Playlist findPlaylistById(String id) {
        if (id == null) return null;
        for (Playlist p : playlists) {
            if (p.id.equals(id)) return p;
        }
        return null;
    }

    private Playlist getActivePlaylist() {
        return findPlaylistById(activePlaylistId);
    }

    private String sanitizeFileName(String name) {
        String clean = name == null ? "playlist" : name.trim().replaceAll("[^a-zA-Z0-9._-]+", "_");
        if (clean.isEmpty()) clean = "playlist";
        return clean;
    }

    private void resolveTheme() {
        boolean dark;
        if (themeMode == THEME_DARK) {
            dark = true;
        } else if (themeMode == THEME_LIGHT) {
            dark = false;
        } else {
            dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
        }
        theme = new ThemeColors(dark, ACCENT_COLORS[accentIndex]);
    }

    private void applySystemBars() {
        Window window = getWindow();
        if (window == null) return;
        window.setStatusBarColor(theme.bg);
        window.setNavigationBarColor(theme.bg);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(theme.dark ? 0 : mask, mask);
            }
        } else {
            int flags = window.getDecorView().getSystemUiVisibility();
            if (!theme.dark) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void applySystemInsets() {
        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars()
                                | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.ime()
                );
                insetLeft = bars.left;
                insetTop = bars.top;
                insetRight = bars.right;
                insetBottom = bars.bottom;
            } else {
                insetLeft = insets.getSystemWindowInsetLeft();
                insetTop = insets.getSystemWindowInsetTop();
                insetRight = insets.getSystemWindowInsetRight();
                insetBottom = insets.getSystemWindowInsetBottom();
            }
            applyCurrentPadding();
            return insets;
        });
    }

    private void applyCurrentPadding() {
        if (shellRow != null) {
            shellRow.setPadding(insetLeft, insetTop, insetRight, insetBottom);
        }
        if (fullPlayerCard != null) {
            fullPlayerCard.setPadding(
                    insetLeft + dp(20),
                    insetTop + dp(14),
                    insetRight + dp(20),
                    insetBottom + dp(20)
            );
        }
        if (queueOverlay != null) {
            queueOverlay.setPadding(insetLeft, insetTop, insetRight, insetBottom);
        }
        if (drawerPanel != null) {
            drawerPanel.setPadding(insetLeft, insetTop, 0, insetBottom);
        }
        if (toastContainer != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) toastContainer.getLayoutParams();
            if (lp != null) {
                lp.bottomMargin = insetBottom + dp(isMiniPlayerVisible() ? 88 : 24);
                toastContainer.setLayoutParams(lp);
            }
        }
    }

    private boolean isMiniPlayerVisible() {
        return miniPlayer != null && miniPlayer.getVisibility() == View.VISIBLE;
    }

    private void rebuildUiPreservingState() {
        boolean wasPlayer = isPlayerOpen;
        boolean wasQueue = isQueueOpen;
        boolean wasSearch = isSearchOpen;
        String savedQuery = currentSearchQuery;
        applySystemBars();
        buildUi();
        setContentView(rootLayout);
        applySystemInsets();
        applyCurrentPadding();
        applyFilter();
        syncPlaybackToUi();
        if (wasSearch) {
            isSearchOpen = true;
            searchInput.setVisibility(View.VISIBLE);
            searchClearBtn.setVisibility(View.VISIBLE);
            headerSpacer.setVisibility(View.GONE);
            headerStatsText.setVisibility(View.GONE);
            isFormattingSearch = true;
            searchInput.setText(savedQuery);
            searchInput.setSelection(savedQuery.length());
            isFormattingSearch = false;
            applySearchHighlight(searchInput.getText(), savedQuery);
        }
        if (wasPlayer) {
            fullPlayerOverlay.setVisibility(View.VISIBLE);
            fullPlayerCard.setTranslationY(0f);
            isPlayerOpen = true;
        }
        if (wasQueue) {
            queueOverlay.setVisibility(View.VISIBLE);
            isQueueOpen = true;
        }
        switchPage(currentPage, false);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    private GradientDrawable roundBg(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) {
            d.setStroke(dp(strokeDp), strokeColor);
        }
        return d;
    }

    private GradientDrawable roundBgCorners(int color, int tl, int tr, int br, int bl, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        float[] radii = new float[]{
                dp(tl), dp(tl), dp(tr), dp(tr),
                dp(br), dp(br), dp(bl), dp(bl)
        };
        d.setCornerRadii(radii);
        if (strokeDp > 0) {
            d.setStroke(dp(strokeDp), strokeColor);
        }
        return d;
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private int darkenColor(int color, float factor) {
        int r = Math.max(0, Math.round(Color.red(color) * factor));
        int g = Math.max(0, Math.round(Color.green(color) * factor));
        int b = Math.max(0, Math.round(Color.blue(color) * factor));
        return Color.argb(255, r, g, b);
    }

    private void addPressBounce(View v) {
        v.setOnTouchListener((view, ev) -> {
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90).start();
            } else if (ev.getActionMasked() == MotionEvent.ACTION_UP
                    || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
            }
            return false;
        });
    }

    private void buildUi() {
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(theme.bg);

        shellRow = new LinearLayout(this);
        shellRow.setOrientation(LinearLayout.HORIZONTAL);
        rootLayout.addView(shellRow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (isLargeScreen) {
            sidebarContainer = new LinearLayout(this);
            sidebarContainer.setOrientation(LinearLayout.VERTICAL);
            sidebarContainer.setBackgroundColor(theme.surface);
            populateNavigationMenu(sidebarContainer, false);
            shellRow.addView(sidebarContainer, new LinearLayout.LayoutParams(
                    dp(256), ViewGroup.LayoutParams.MATCH_PARENT));
            View sideDiv = new View(this);
            sideDiv.setBackgroundColor(theme.border);
            shellRow.addView(sideDiv, new LinearLayout.LayoutParams(
                    dp(1), ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            sidebarContainer = null;
        }

        mainContainer = new LinearLayout(this);
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        shellRow.addView(mainContainer, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        buildHeader();
        mainContainer.addView(headerLayout, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View divider = new View(this);
        divider.setBackgroundColor(theme.border);
        mainContainer.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        contentHost = new FrameLayout(this);
        mainContainer.addView(contentHost, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildLibraryPane();
        buildAlbumsPane();
        buildAlbumDetailPane();
        buildQueuePagePane();
        buildChangelogPane();
        buildSettingsPane();

        contentHost.addView(libraryPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentHost.addView(albumsPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentHost.addView(albumDetailPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentHost.addView(queuePagePane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentHost.addView(changelogPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentHost.addView(settingsPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildMiniPlayer();
        mainContainer.addView(miniPlayer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildFullPlayer();
        rootLayout.addView(fullPlayerOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildQueueOverlay();
        rootLayout.addView(queueOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildDrawer();
        rootLayout.addView(drawerBackdrop, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        modalBackdrop = new FrameLayout(this);
        modalBackdrop.setBackgroundColor(0x99000000);
        modalBackdrop.setVisibility(View.GONE);
        modalBackdrop.setOnClickListener(v -> closeModal());
        rootLayout.addView(modalBackdrop, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildToastOverlay();
        rootLayout.addView(toastContainer, makeToastParams());

        switchPage(currentPage, false);
    }

    private FrameLayout.LayoutParams makeToastParams() {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
        );
        lp.leftMargin = dp(20);
        lp.rightMargin = dp(20);
        lp.bottomMargin = insetBottom + dp(24);
        return lp;
    }

    private void buildHeader() {
        headerLayout = new LinearLayout(this);
        headerLayout.setOrientation(LinearLayout.HORIZONTAL);
        headerLayout.setGravity(Gravity.CENTER_VERTICAL);
        headerLayout.setPadding(dp(10), dp(10), dp(14), dp(10));
        headerLayout.setMinimumHeight(dp(56));

        IconView burger = new IconView(this, IconView.TYPE_MENU, theme.text);
        burger.setPadding(dp(10), dp(10), dp(10), dp(10));
        burger.setOnClickListener(v -> openDrawer());
        addPressBounce(burger);
        menuBtn = burger;
        headerLayout.addView(burger, new LinearLayout.LayoutParams(dp(42), dp(42)));
        burger.setVisibility(isLargeScreen ? View.GONE : View.VISIBLE);

        pageTitleText = new TextView(this);
        pageTitleText.setTextColor(theme.text);
        pageTitleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        pageTitleText.setTypeface(null, Typeface.BOLD);
        pageTitleText.setSingleLine(true);
        pageTitleText.setEllipsize(TextUtils.TruncateAt.END);
        pageTitleText.setPadding(dp(6), 0, dp(6), 0);
        headerLayout.addView(pageTitleText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        searchInput = new EditText(this);
        searchInput.setHint("Buscar música, :artista, >3:00");
        searchInput.setHintTextColor(theme.textDim);
        searchInput.setTextColor(theme.text);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        searchInput.setSingleLine(true);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setBackground(roundBg(theme.surface, 18, theme.border, 1));
        searchInput.setPadding(dp(14), dp(6), dp(14), dp(6));
        searchInput.setVisibility(View.GONE);
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        searchLp.setMargins(dp(4), 0, dp(6), 0);
        headerLayout.addView(searchInput, searchLp);

        IconView clearIcon = new IconView(this, IconView.TYPE_CLOSE, theme.textDim);
        clearIcon.setPadding(dp(9), dp(9), dp(9), dp(9));
        clearIcon.setVisibility(View.GONE);
        clearIcon.setOnClickListener(v -> {
            if (searchInput.getText().length() > 0) {
                searchInput.setText("");
            } else {
                closeSearch();
            }
        });
        searchClearBtn = clearIcon;
        headerLayout.addView(clearIcon, new LinearLayout.LayoutParams(dp(34), dp(34)));

        headerSpacer = new View(this);
        headerLayout.addView(headerSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        headerStatsText = new TextView(this);
        headerStatsText.setTextColor(theme.textDim);
        headerStatsText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        headerStatsText.setSingleLine(true);
        headerStatsText.setPadding(dp(4), 0, dp(8), 0);
        headerStatsText.setText("0 músicas · 0:00");
        headerLayout.addView(headerStatsText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        IconView searchIcon = new IconView(this, IconView.TYPE_SEARCH, theme.text);
        searchIcon.setPadding(dp(10), dp(10), dp(10), dp(10));
        searchIcon.setOnClickListener(v -> toggleSearch());
        addPressBounce(searchIcon);
        searchIconBtn = searchIcon;
        headerLayout.addView(searchIcon, new LinearLayout.LayoutParams(dp(40), dp(40)));

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (isFormattingSearch) return;
                String raw = s.toString();
                applySearchHighlight(s, raw);
                currentSearchQuery = raw;
                applyFilter();
            }
        });
    }

    private void buildLibraryPane() {
        libraryPane = new FrameLayout(this);

        LinearLayout stack = new LinearLayout(this);
        stack.setOrientation(LinearLayout.VERTICAL);

        playlistActionScroll = new HorizontalScrollView(this);
        playlistActionScroll.setHorizontalScrollBarEnabled(false);
        playlistActionScroll.setVisibility(View.GONE);
        playlistActionBar = new LinearLayout(this);
        playlistActionBar.setOrientation(LinearLayout.HORIZONTAL);
        playlistActionBar.setGravity(Gravity.CENTER_VERTICAL);
        playlistActionBar.setPadding(dp(12), dp(8), dp(12), dp(8));

        playlistActionBar.addView(makePlaylistActionBtn("Adicionar", theme.accent, theme.accentText, 0, () -> {
            Playlist p = getActivePlaylist();
            if (p != null) showAddSongsToPlaylistModal(p);
        }));
        playlistActionBar.addView(makePlaylistActionBtn("Exportar .m3u", theme.surfaceAlt, theme.text, theme.border, () -> {
            Playlist p = getActivePlaylist();
            if (p != null) startExportM3uSaf(p);
        }));
        playlistActionBar.addView(makePlaylistActionBtn("Renomear", theme.surfaceAlt, theme.text, theme.border, () -> {
            Playlist p = getActivePlaylist();
            if (p != null) showRenamePlaylistModal(p);
        }));
        playlistActionBar.addView(makePlaylistActionBtn("Excluir", theme.surfaceAlt, theme.accentPink, theme.accentPink, () -> {
            Playlist p = getActivePlaylist();
            if (p != null) showDeletePlaylistModal(p);
        }));

        playlistActionScroll.addView(playlistActionBar);
        stack.addView(playlistActionScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        songListView = new ListView(this);
        songListView.setDivider(null);
        songListView.setDividerHeight(0);
        songListView.setClipToPadding(false);
        songListView.setPadding(0, dp(4), 0, dp(88));
        songAdapter = new SongAdapter();
        songListView.setAdapter(songAdapter);
        songListView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < displayedSongs.size()) {
                startQueueFrom(displayedSongs, position);
            }
        });
        songListView.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < displayedSongs.size()) {
                Song selected = displayedSongs.get(position);
                if (currentPage == PAGE_PLAYLIST) {
                    showPlaylistSongOptionsModal(selected);
                } else {
                    showAddToPlaylistModal(selected);
                }
                return true;
            }
            return false;
        });
        stack.addView(songListView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        libraryPane.addView(stack, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyListText = new TextView(this);
        emptyListText.setTextColor(theme.textDim);
        emptyListText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emptyListText.setGravity(Gravity.CENTER);
        emptyListText.setPadding(dp(28), dp(28), dp(28), dp(28));
        emptyListText.setVisibility(View.GONE);
        libraryPane.addView(emptyListText, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        shuffleBtn = new FrameLayout(this);
        shuffleBtn.setBackground(roundBg(theme.accent, 18, 0, 0));
        shuffleBtn.setElevation(dp(6));
        IconView shIcon = new IconView(this, IconView.TYPE_SHUFFLE, theme.accentText);
        shuffleBtn.addView(shIcon, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        shuffleBtn.setOnClickListener(v -> shuffleAndPlay());
        addPressBounce(shuffleBtn);
        FrameLayout.LayoutParams shLp = new FrameLayout.LayoutParams(dp(58), dp(58), Gravity.BOTTOM | Gravity.END);
        shLp.setMargins(0, 0, dp(18), dp(18));
        libraryPane.addView(shuffleBtn, shLp);
    }

    private View makePlaylistActionBtn(String label, int bgColor, int fgColor, int borderColor, Runnable onClick) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextColor(fgColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setBackground(roundBg(bgColor, 10, borderColor, borderColor == 0 ? 0 : 1));
        btn.setPadding(dp(12), dp(7), dp(12), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onClick.run());
        addPressBounce(btn);
        return btn;
    }

    private void buildAlbumsPane() {
        albumsPane = new FrameLayout(this);
        albumsPane.setVisibility(View.GONE);

        albumsGridView = new GridView(this);
        albumsGridView.setNumColumns(3);
        albumsGridView.setHorizontalSpacing(dp(10));
        albumsGridView.setVerticalSpacing(dp(14));
        albumsGridView.setPadding(dp(14), dp(14), dp(14), dp(88));
        albumsGridView.setClipToPadding(false);
        albumsGridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        albumsGridView.setVerticalScrollBarEnabled(false);
        albumAdapter = new AlbumAdapter();
        albumsGridView.setAdapter(albumAdapter);
        albumsGridView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < displayedAlbums.size()) {
                Album selected = displayedAlbums.get(position);
                activeAlbumKey = selected.key;
                switchPage(PAGE_ALBUM_DETAIL, true);
            }
        });
        albumsGridView.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < displayedAlbums.size()) {
                showAddAlbumToPlaylistModal(displayedAlbums.get(position));
                return true;
            }
            return false;
        });
        albumsPane.addView(albumsGridView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyAlbumsText = new TextView(this);
        emptyAlbumsText.setTextColor(theme.textDim);
        emptyAlbumsText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emptyAlbumsText.setGravity(Gravity.CENTER);
        emptyAlbumsText.setPadding(dp(28), dp(28), dp(28), dp(28));
        emptyAlbumsText.setVisibility(View.GONE);
        albumsPane.addView(emptyAlbumsText, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    private void buildAlbumDetailPane() {
        albumDetailPane = new FrameLayout(this);
        albumDetailPane.setVisibility(View.GONE);

        albumSongsListView = new ListView(this);
        albumSongsListView.setDivider(null);
        albumSongsListView.setDividerHeight(0);
        albumSongsListView.setClipToPadding(false);
        albumSongsListView.setPadding(0, 0, 0, dp(88));

        LinearLayout albumHeader = new LinearLayout(this);
        albumHeader.setOrientation(LinearLayout.VERTICAL);
        albumHeader.setGravity(Gravity.CENTER_HORIZONTAL);
        albumHeader.setPadding(dp(16), dp(12), dp(16), dp(8));

        LinearLayout backRow = new LinearLayout(this);
        backRow.setOrientation(LinearLayout.HORIZONTAL);
        backRow.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        LinearLayout backBtn = new LinearLayout(this);
        backBtn.setOrientation(LinearLayout.HORIZONTAL);
        backBtn.setGravity(Gravity.CENTER_VERTICAL);
        backBtn.setBackground(roundBg(theme.surface, 10, theme.border, 1));
        backBtn.setPadding(dp(10), dp(6), dp(12), dp(6));
        IconView backIcon = new IconView(this, IconView.TYPE_BACK, theme.text);
        backBtn.addView(backIcon, new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView backLabel = new TextView(this);
        backLabel.setText("Álbuns");
        backLabel.setTextColor(theme.text);
        backLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        backLabel.setTypeface(null, Typeface.BOLD);
        backLabel.setPadding(dp(6), 0, 0, 0);
        backBtn.addView(backLabel);
        backBtn.setOnClickListener(v -> switchPage(PAGE_ALBUMS, true));
        addPressBounce(backBtn);
        backRow.addView(backBtn);
        albumHeader.addView(backRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int detailArtSize = Math.min(Math.min(screenW - dp(96), Math.round(screenH * 0.30f)), dp(232));
        albumDetailArtFrame = new FrameLayout(this);
        albumDetailArtFrame.setBackground(roundBg(theme.surfaceAlt, 20, theme.border, 1));
        albumDetailArtFrame.setClipToOutline(true);
        albumDetailArtFrame.setElevation(dp(8));
        IconView placeholderIcon = new IconView(this, IconView.TYPE_ALBUM, theme.textDim);
        albumDetailArtFrame.addView(placeholderIcon, new FrameLayout.LayoutParams(
                dp(56), dp(56), Gravity.CENTER));
        albumDetailArt = new ImageView(this);
        albumDetailArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        albumDetailArtFrame.addView(albumDetailArt, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams dArtLp = new LinearLayout.LayoutParams(detailArtSize, detailArtSize);
        dArtLp.topMargin = dp(10);
        dArtLp.gravity = Gravity.CENTER_HORIZONTAL;
        albumHeader.addView(albumDetailArtFrame, dArtLp);

        albumDetailTitle = new TextView(this);
        albumDetailTitle.setTextColor(theme.text);
        albumDetailTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        albumDetailTitle.setTypeface(null, Typeface.BOLD);
        albumDetailTitle.setGravity(Gravity.CENTER);
        albumDetailTitle.setMaxLines(2);
        albumDetailTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dtLp.topMargin = dp(14);
        albumHeader.addView(albumDetailTitle, dtLp);

        albumDetailSubtitle = new TextView(this);
        albumDetailSubtitle.setTextColor(theme.textDim);
        albumDetailSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        albumDetailSubtitle.setGravity(Gravity.CENTER);
        albumDetailSubtitle.setSingleLine(true);
        albumDetailSubtitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams dsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dsLp.topMargin = dp(4);
        albumHeader.addView(albumDetailSubtitle, dsLp);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = dp(16);

        View playBtn = makeAlbumActionButton(
                "Reproduzir", IconView.TYPE_PLAY, theme.accent, theme.accentText, 0, () -> {
                    if (!displayedAlbumSongs.isEmpty()) {
                        startQueueFrom(displayedAlbumSongs, 0);
                    }
                });
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pbLp.rightMargin = dp(8);
        actionRow.addView(playBtn, pbLp);

        View shuffleAlbumBtn = makeAlbumActionButton(
                "Aleatório", IconView.TYPE_SHUFFLE, theme.surfaceAlt, theme.text, theme.border, () -> {
                    if (!displayedAlbumSongs.isEmpty()) {
                        shuffleAndPlaySongs(displayedAlbumSongs);
                    }
                });
        actionRow.addView(shuffleAlbumBtn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        albumHeader.addView(actionRow, arLp);

        View addPlaylistBtn = makeAlbumActionButton(
                "Adicionar à playlist", IconView.TYPE_PLAYLIST_ADD, theme.surface, theme.text, theme.border, () -> {
                    Album active = getActiveAlbum();
                    if (active != null) {
                        showAddAlbumToPlaylistModal(active);
                    }
                });
        LinearLayout.LayoutParams apLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        apLp.topMargin = dp(8);
        albumHeader.addView(addPlaylistBtn, apLp);

        View div = new View(this);
        div.setBackgroundColor(theme.border);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        divLp.topMargin = dp(16);
        albumHeader.addView(div, divLp);

        albumSongsListView.addHeaderView(albumHeader, null, false);
        albumSongAdapter = new AlbumSongAdapter();
        albumSongsListView.setAdapter(albumSongAdapter);
        albumSongsListView.setOnItemClickListener((parent, view, position, id) -> {
            int idx = position - albumSongsListView.getHeaderViewsCount();
            if (idx >= 0 && idx < displayedAlbumSongs.size()) {
                startQueueFrom(displayedAlbumSongs, idx);
            }
        });
        albumSongsListView.setOnItemLongClickListener((parent, view, position, id) -> {
            int idx = position - albumSongsListView.getHeaderViewsCount();
            if (idx >= 0 && idx < displayedAlbumSongs.size()) {
                showAddToPlaylistModal(displayedAlbumSongs.get(idx));
                return true;
            }
            return false;
        });

        albumDetailPane.addView(albumSongsListView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private View makeAlbumActionButton(String label, int iconType, int bgColor, int fgColor, int borderColor, Runnable onClick) {
        LinearLayout btn = new LinearLayout(this);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(roundBg(bgColor, 12, borderColor, borderColor == 0 ? 0 : 1));
        btn.setPadding(dp(12), dp(11), dp(12), dp(11));

        IconView icon = new IconView(this, iconType, fgColor);
        btn.addView(icon, new LinearLayout.LayoutParams(dp(17), dp(17)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(fgColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setPadding(dp(8), 0, 0, 0);
        btn.addView(tv);

        btn.setOnClickListener(v -> onClick.run());
        addPressBounce(btn);
        return btn;
    }

    private void buildQueuePagePane() {
        queuePagePane = new FrameLayout(this);
        queuePagePane.setVisibility(View.GONE);
        queuePageListView = new ListView(this);
        queuePageListView.setDivider(null);
        queuePageListView.setDividerHeight(0);
        queuePageListView.setClipToPadding(false);
        queuePageListView.setPadding(0, dp(4), 0, dp(24));
        queueAdapter = new QueueAdapter();
        queuePageListView.setAdapter(queueAdapter);
        queuePageListView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < queue.size()) {
                currentQueueIndex = position;
                playCurrentSong();
                queueAdapter.notifyDataSetChanged();
            }
        });
        queuePagePane.addView(queuePageListView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void buildChangelogPane() {
        changelogPane = new ScrollView(this);
        changelogPane.setVisibility(View.GONE);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(18), dp(20), dp(36));

        String raw = loadChangelogRaw();
        String[] lines = raw.split("\\r?\\n");
        for (String line : lines) {
            if (line.trim().isEmpty()) {
                View gap = new View(this);
                col.addView(gap, new LinearLayout.LayoutParams(1, dp(8)));
                continue;
            }
            if (line.startsWith("# ")) {
                TextView h1 = new TextView(this);
                h1.setText(line.substring(2).trim());
                h1.setTextColor(theme.text);
                h1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
                h1.setTypeface(null, Typeface.BOLD);
                col.addView(h1);
            } else if (line.startsWith("## ")) {
                TextView h2 = new TextView(this);
                h2.setText(line.substring(3).trim());
                h2.setTextColor(theme.accent);
                h2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                h2.setTypeface(null, Typeface.BOLD);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(12);
                lp.bottomMargin = dp(4);
                col.addView(h2, lp);
            } else {
                int leadingSpaces = 0;
                while (leadingSpaces < line.length() && line.charAt(leadingSpaces) == ' ') {
                    leadingSpaces++;
                }
                String trimmed = line.trim();
                boolean bullet = trimmed.startsWith("- ");
                TextView item = new TextView(this);
                item.setText(bullet ? "•  " + trimmed.substring(2) : trimmed);
                item.setTextColor(leadingSpaces >= 4 ? theme.textDim : theme.text);
                item.setTextSize(TypedValue.COMPLEX_UNIT_SP, leadingSpaces >= 4 ? 13 : 14);
                item.setLineSpacing(dp(2), 1.15f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.leftMargin = dp(Math.min(40, (leadingSpaces / 2) * 16));
                lp.topMargin = dp(3);
                col.addView(item, lp);
            }
        }
        changelogPane.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private String loadChangelogRaw() {
        try {
            int resId = getResources().getIdentifier("changelog", "raw", getPackageName());
            if (resId != 0) {
                try (InputStream is = getResources().openRawResource(resId)) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = is.read(buf)) >= 0) {
                        bos.write(buf, 0, n);
                    }
                    return bos.toString(StandardCharsets.UTF_8.name());
                }
            }
        } catch (Exception ignored) {
        }
        return "# Changelog\n\n## 4.4.0 - 2026-12-31 - 19:02: 4 mudanças (0 bugs corrigidos)\n- Nova página Álbuns abaixo de Todas as músicas com visualização em grade de 3 colunas\n- Agrupamento automático de músicas do mesmo álbum ordenado por faixa e título\n- Página de detalhes do álbum com capa ampliada animada no topo e botões Reproduzir, Aleatório e Adicionar à playlist\n- Lista completa das faixas do álbum e suporte a busca de álbuns\n";
    }

    private void buildSettingsPane() {
        settingsPane = new ScrollView(this);
        settingsPane.setVisibility(View.GONE);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(18), dp(18), dp(40));

        col.addView(sectionHeader("Aparência"));

        col.addView(settingDropdownRow(
                "Tema Monokai Pro",
                THEME_NAMES[themeMode],
                () -> showOptionPicker("Selecionar tema", THEME_NAMES, themeMode, idx -> {
                    themeMode = idx;
                    savePreferencesAndNotifyBackup();
                    resolveTheme();
                    rebuildUiPreservingState();
                    showToast("Tema atualizado");
                })
        ));

        TextView accentLabel = new TextView(this);
        accentLabel.setText("Cor de destaque");
        accentLabel.setTextColor(theme.text);
        accentLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        accentLabel.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams alLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alLp.topMargin = dp(14);
        alLp.bottomMargin = dp(8);
        col.addView(accentLabel, alLp);

        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < ACCENT_COLORS.length; i++) {
            final int idx = i;
            FrameLayout wrap = new FrameLayout(this);
            boolean selected = i == accentIndex;
            wrap.setBackground(roundBg(
                    ACCENT_COLORS[i],
                    12,
                    selected ? theme.text : Color.TRANSPARENT,
                    selected ? 2 : 0
            ));
            wrap.setContentDescription(ACCENT_NAMES[i]);
            wrap.setOnClickListener(v -> {
                accentIndex = idx;
                savePreferencesAndNotifyBackup();
                resolveTheme();
                rebuildUiPreservingState();
                showToast("Cor: " + ACCENT_NAMES[idx]);
            });
            addPressBounce(wrap);
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            swLp.rightMargin = i < ACCENT_COLORS.length - 1 ? dp(8) : 0;
            swatches.addView(wrap, swLp);
        }
        col.addView(swatches, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        col.addView(sectionDivider());
        col.addView(sectionHeader("Reprodução"));

        col.addView(settingDropdownRow(
                "Ordenação da biblioteca",
                SORT_NAMES[sortMode],
                () -> showOptionPicker("Ordenar por", SORT_NAMES, sortMode, idx -> {
                    sortMode = idx;
                    savePreferencesAndNotifyBackup();
                    applyFilter();
                    rebuildSettingsContent();
                    showToast("Ordenação atualizada");
                })
        ));

        col.addView(settingCheckboxRow(
                "Seek exato por quadro",
                "Descarta amostras anteriores ao ponto exato usando MediaCodec",
                preciseSeek,
                checked -> {
                    preciseSeek = checked;
                    if (audioEngine != null) {
                        audioEngine.setPreciseSeek(checked);
                    }
                    savePreferencesAndNotifyBackup();
                    showToast(checked ? "Seek exato ativado" : "Seek rápido ativado");
                }
        ));

        col.addView(settingCheckboxRow(
                "Mostrar informações do arquivo",
                "Exibe codec, contêiner, bitrate e tamanho da música no player",
                showFileInfo,
                checked -> {
                    showFileInfo = checked;
                    savePreferencesAndNotifyBackup();
                    applyFullPlayerFileInfoLayout();
                    if (checked && currentQueueIndex >= 0 && currentQueueIndex < queue.size()) {
                        updateFileInfoPills(queue.get(currentQueueIndex));
                    }
                    showToast(checked ? "Informações do arquivo ativadas" : "Informações do arquivo ocultadas");
                }
        ));

        col.addView(sectionDivider());
        col.addView(sectionHeader("Portabilidade JSON (v3)"));

        col.addView(settingActionButton("Exportar arquivo .json", true, this::startExportJsonSaf));
        col.addView(settingActionButton("Copiar JSON para área de transferência", false, this::copyJsonToClipboard));
        col.addView(settingActionButton("Importar arquivo .json", false, this::startImportJsonSaf));

        col.addView(sectionDivider());
        col.addView(sectionHeader("Backup na nuvem"));

        TextView backupHint = new TextView(this);
        backupHint.setText("O backup automático nativo do Android (BackupAgent + Auto Backup) é notificado a cada alteração.");
        backupHint.setTextColor(theme.textDim);
        backupHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        backupHint.setLineSpacing(dp(2), 1.15f);
        col.addView(backupHint);

        col.addView(settingActionButton("Solicitar sincronização agora", false, () -> {
            if (backupManager != null) {
                backupManager.dataChanged();
            }
            showToast("Backup notificado ao Android");
        }));

        col.addView(sectionDivider());
        col.addView(sectionHeader("Sobre"));

        TextView about = new TextView(this);
        about.setText("Músicas v" + APP_VERSION + " · Android Nativo (Java)\nTema Monokai Pro · Sem bibliotecas externas");
        about.setTextColor(theme.textDim);
        about.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        about.setLineSpacing(dp(3), 1.15f);
        col.addView(about);

        col.addView(settingActionButton("Abrir tela de boas-vindas", false, this::showWelcomeModal));
        col.addView(settingActionButton("Ver Changelog", false, () -> switchPage(PAGE_CHANGELOG, true)));

        settingsPane.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void rebuildSettingsContent() {
        if (contentHost == null) return;
        int idx = contentHost.indexOfChild(settingsPane);
        if (idx >= 0) {
            contentHost.removeViewAt(idx);
            buildSettingsPane();
            contentHost.addView(settingsPane, idx, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            settingsPane.setVisibility(currentPage == PAGE_SETTINGS ? View.VISIBLE : View.GONE);
        }
    }

    private TextView sectionHeader(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(theme.accent);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View sectionDivider() {
        View v = new View(this);
        v.setBackgroundColor(theme.border);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(18);
        lp.bottomMargin = dp(18);
        v.setLayoutParams(lp);
        return v;
    }

    private View settingDropdownRow(String title, String value, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundBg(theme.surface, 12, theme.border, 1));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        row.setLayoutParams(lp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(theme.text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setTypeface(null, Typeface.BOLD);
        textCol.addView(t);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(theme.textDim);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        textCol.addView(v);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(this);
        arrow.setText("▾");
        arrow.setTextColor(theme.textDim);
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        row.addView(arrow);

        row.setOnClickListener(view -> onClick.run());
        addPressBounce(row);
        return row;
    }

    private interface CheckedListener {
        void onChanged(boolean checked);
    }

    private View settingCheckboxRow(String title, String subtitle, boolean initial, CheckedListener listener) {
        final boolean[] state = {initial};
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundBg(theme.surface, 12, theme.border, 1));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        row.setLayoutParams(lp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setPadding(0, 0, dp(12), 0);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(theme.text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setTypeface(null, Typeface.BOLD);
        textCol.addView(t);

        TextView s = new TextView(this);
        s.setText(subtitle);
        s.setTextColor(theme.textDim);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        textCol.addView(s);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout box = new FrameLayout(this);
        TextView mark = new TextView(this);
        mark.setText("✓");
        mark.setTextColor(theme.accentText);
        mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mark.setTypeface(null, Typeface.BOLD);
        mark.setGravity(Gravity.CENTER);
        box.addView(mark, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        Runnable syncBox = () -> {
            box.setBackground(roundBg(
                    state[0] ? theme.accent : theme.surfaceAlt,
                    7,
                    state[0] ? theme.accent : theme.border,
                    1
            ));
            mark.setVisibility(state[0] ? View.VISIBLE : View.INVISIBLE);
        };
        syncBox.run();
        row.addView(box, new LinearLayout.LayoutParams(dp(26), dp(26)));

        row.setOnClickListener(view -> {
            state[0] = !state[0];
            syncBox.run();
            listener.onChanged(state[0]);
        });
        addPressBounce(row);
        return row;
    }

    private View settingActionButton(String label, boolean primary, Runnable action) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setGravity(Gravity.CENTER);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setTextColor(primary ? theme.accentText : theme.text);
        btn.setBackground(roundBg(
                primary ? theme.accent : theme.surface,
                12,
                primary ? theme.accent : theme.border,
                1
        ));
        btn.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> action.run());
        addPressBounce(btn);
        return btn;
    }

    private void buildDrawer() {
        drawerBackdrop = new FrameLayout(this);
        drawerBackdrop.setBackgroundColor(0x88000000);
        drawerBackdrop.setVisibility(View.GONE);
        drawerBackdrop.setOnClickListener(v -> closeDrawer());

        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setBackgroundColor(theme.surface);
        drawerPanel.setClickable(true);
        populateNavigationMenu(drawerPanel, true);

        drawerBackdrop.addView(drawerPanel, new FrameLayout.LayoutParams(
                dp(276), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START));
    }

    private void populateNavigationMenu(LinearLayout container, boolean inDrawer) {
        container.removeAllViews();

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.setPadding(dp(18), dp(18), dp(16), dp(14));

        FrameLayout logoBox = new FrameLayout(this);
        logoBox.setBackground(roundBg(0xFF19181A, 10, 0, 0));
        IconView noteIcon = new IconView(this, IconView.TYPE_NOTE, 0xFFFFD866);
        noteIcon.setPadding(dp(7), dp(7), dp(7), dp(7));
        logoBox.addView(noteIcon, new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER));
        brandRow.addView(logoBox, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        brandText.setPadding(dp(12), 0, 0, 0);
        TextView appTitle = new TextView(this);
        appTitle.setText("Músicas");
        appTitle.setTextColor(theme.text);
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        appTitle.setTypeface(null, Typeface.BOLD);
        brandText.addView(appTitle);
        TextView ver = new TextView(this);
        ver.setText("v" + APP_VERSION);
        ver.setTextColor(theme.textDim);
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        brandText.addView(ver);
        brandRow.addView(brandText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (inDrawer) {
            IconView close = new IconView(this, IconView.TYPE_CLOSE, theme.textDim);
            close.setPadding(dp(8), dp(8), dp(8), dp(8));
            close.setOnClickListener(v -> closeDrawer());
            brandRow.addView(close, new LinearLayout.LayoutParams(dp(34), dp(34)));
        }
        container.addView(brandRow);

        View topDiv = new View(this);
        topDiv.setBackgroundColor(theme.border);
        container.addView(topDiv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        ScrollView navScroll = new ScrollView(this);
        navScroll.setVerticalScrollBarEnabled(false);
        LinearLayout items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        items.setPadding(dp(10), dp(12), dp(10), dp(12));

        items.addView(navGroupLabel("Biblioteca"));
        items.addView(navItem("Todas as músicas", IconView.TYPE_NOTE, PAGE_LIBRARY, inDrawer));
        items.addView(navItem("Álbuns", IconView.TYPE_ALBUM, PAGE_ALBUMS, inDrawer));
        items.addView(navItem("Favoritas", IconView.TYPE_HEART, PAGE_FAVORITES, inDrawer));

        items.addView(navGroupLabel("Reprodução"));
        items.addView(navItem("Fila atual", IconView.TYPE_QUEUE, PAGE_QUEUE, inDrawer));
        for (Playlist p : playlists) {
            items.addView(navPlaylistItem(p, inDrawer));
        }
        items.addView(navActionItem("Nova playlist", IconView.TYPE_PLUS, inDrawer, this::showCreatePlaylistModal));
        items.addView(navActionItem("Importar .m3u", IconView.TYPE_IMPORT, inDrawer, this::startImportM3uSaf));

        items.addView(navGroupLabel("Sistema"));
        items.addView(navItem("Changelog", IconView.TYPE_DOC, PAGE_CHANGELOG, inDrawer));

        navScroll.addView(items, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        container.addView(navScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View botDiv = new View(this);
        botDiv.setBackgroundColor(theme.border);
        container.addView(botDiv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setPadding(dp(10), dp(10), dp(10), dp(12));
        footer.addView(navItem("Configurações", IconView.TYPE_SETTINGS, PAGE_SETTINGS, inDrawer));
        container.addView(footer);
    }

    private TextView navGroupLabel(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(theme.textDim);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(12), dp(12), dp(12), dp(4));
        return tv;
    }

    private View navItem(String label, int iconType, int targetPage, boolean closeOnTap) {
        boolean active = currentPage == targetPage
                || (targetPage == PAGE_ALBUMS && currentPage == PAGE_ALBUM_DETAIL);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(roundBg(active ? withAlpha(theme.accent, theme.dark ? 0x28 : 0x38) : Color.TRANSPARENT, 10, 0, 0));

        IconView icon = new IconView(this, iconType, active ? (theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f)) : theme.textDim);
        row.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(active ? theme.text : theme.textDim);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        tv.setPadding(dp(12), 0, 0, 0);
        row.addView(tv);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(2);
        row.setLayoutParams(lp);
        row.setOnClickListener(v -> {
            if (closeOnTap) {
                closeDrawer();
            }
            switchPage(targetPage, true);
        });
        addPressBounce(row);
        return row;
    }

    private View navPlaylistItem(Playlist playlist, boolean closeOnTap) {
        boolean active = currentPage == PAGE_PLAYLIST && playlist.id.equals(activePlaylistId);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(9), dp(12), dp(9));
        row.setBackground(roundBg(active ? withAlpha(theme.accent, theme.dark ? 0x28 : 0x38) : Color.TRANSPARENT, 10, 0, 0));

        IconView icon = new IconView(this, IconView.TYPE_PLAYLIST, active ? (theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f)) : theme.textDim);
        row.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));

        TextView tv = new TextView(this);
        tv.setText(playlist.name);
        tv.setTextColor(active ? theme.text : theme.textDim);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setPadding(dp(12), 0, dp(8), 0);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView count = new TextView(this);
        count.setText(String.valueOf(playlist.songIds.size()));
        count.setTextColor(theme.textDim);
        count.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        row.addView(count);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(2);
        row.setLayoutParams(lp);
        row.setOnClickListener(v -> {
            if (closeOnTap) {
                closeDrawer();
            }
            activePlaylistId = playlist.id;
            switchPage(PAGE_PLAYLIST, true);
        });
        addPressBounce(row);
        return row;
    }

    private View navActionItem(String label, int iconType, boolean closeOnTap, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(9), dp(12), dp(9));
        row.setBackground(roundBg(Color.TRANSPARENT, 10, 0, 0));

        IconView icon = new IconView(this, iconType, theme.accent);
        row.addView(icon, new LinearLayout.LayoutParams(dp(16), dp(16)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(theme.textDim);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setPadding(dp(12), 0, 0, 0);
        row.addView(tv);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(2);
        row.setLayoutParams(lp);
        row.setOnClickListener(v -> {
            if (closeOnTap) {
                closeDrawer();
            }
            onClick.run();
        });
        addPressBounce(row);
        return row;
    }

    private void openDrawer() {
        if (isLargeScreen || drawerBackdrop == null) return;
        isDrawerOpen = true;
        populateNavigationMenu(drawerPanel, true);
        drawerBackdrop.setVisibility(View.VISIBLE);
        drawerBackdrop.setAlpha(0f);
        drawerPanel.setTranslationX(-dp(280));
        drawerBackdrop.animate().alpha(1f).setDuration(180).start();
        drawerPanel.animate().translationX(0f).setDuration(210).start();
    }

    private void closeDrawer() {
        if (drawerBackdrop == null) return;
        isDrawerOpen = false;
        drawerBackdrop.animate().alpha(0f).setDuration(160).start();
        drawerPanel.animate().translationX(-dp(280)).setDuration(180).withEndAction(() -> {
            if (!isDrawerOpen) {
                drawerBackdrop.setVisibility(View.GONE);
            }
        }).start();
    }

    private void switchPage(int page, boolean animate) {
        if (page == PAGE_PLAYLIST && getActivePlaylist() == null) {
            page = PAGE_LIBRARY;
        }
        if (page == PAGE_ALBUM_DETAIL && getActiveAlbum() == null) {
            page = PAGE_ALBUMS;
        }
        currentPage = page;
        boolean songListPage = page == PAGE_LIBRARY || page == PAGE_FAVORITES || page == PAGE_PLAYLIST;
        boolean searchable = songListPage || page == PAGE_ALBUMS;
        if (!searchable && isSearchOpen) {
            closeSearch();
        }
        libraryPane.setVisibility(songListPage ? View.VISIBLE : View.GONE);
        if (playlistActionScroll != null) {
            playlistActionScroll.setVisibility(page == PAGE_PLAYLIST ? View.VISIBLE : View.GONE);
        }
        if (albumsPane != null) {
            albumsPane.setVisibility(page == PAGE_ALBUMS ? View.VISIBLE : View.GONE);
        }
        if (albumDetailPane != null) {
            albumDetailPane.setVisibility(page == PAGE_ALBUM_DETAIL ? View.VISIBLE : View.GONE);
        }
        queuePagePane.setVisibility(page == PAGE_QUEUE ? View.VISIBLE : View.GONE);
        changelogPane.setVisibility(page == PAGE_CHANGELOG ? View.VISIBLE : View.GONE);
        settingsPane.setVisibility(page == PAGE_SETTINGS ? View.VISIBLE : View.GONE);

        searchIconBtn.setVisibility(searchable && !isSearchOpen ? View.VISIBLE : View.GONE);
        headerStatsText.setVisibility((searchable || page == PAGE_ALBUM_DETAIL) && !isSearchOpen ? View.VISIBLE : View.GONE);

        switch (page) {
            case PAGE_LIBRARY:
                pageTitleText.setText("Músicas");
                applyFilter();
                break;
            case PAGE_ALBUMS:
                pageTitleText.setText("Álbuns");
                applyAlbumsFilter();
                break;
            case PAGE_ALBUM_DETAIL: {
                Album activeAlbum = getActiveAlbum();
                pageTitleText.setText(activeAlbum != null ? activeAlbum.name : "Álbum");
                bindAlbumDetail(activeAlbum, animate);
                break;
            }
            case PAGE_FAVORITES:
                pageTitleText.setText("Favoritas");
                applyFilter();
                break;
            case PAGE_PLAYLIST: {
                Playlist active = getActivePlaylist();
                pageTitleText.setText(active != null ? active.name : "Playlist");
                applyFilter();
                break;
            }
            case PAGE_QUEUE:
                pageTitleText.setText("Fila atual");
                if (queueAdapter != null) queueAdapter.notifyDataSetChanged();
                break;
            case PAGE_CHANGELOG:
                pageTitleText.setText("Changelog");
                break;
            case PAGE_SETTINGS:
                pageTitleText.setText("Configurações");
                break;
            default:
                break;
        }

        if (sidebarContainer != null) {
            populateNavigationMenu(sidebarContainer, false);
        }
        if (animate) {
            contentHost.setAlpha(0.6f);
            contentHost.setTranslationY(dp(8));
            contentHost.animate().alpha(1f).translationY(0f).setDuration(170).start();
        }
    }

    private void refreshNavMenus() {
        if (sidebarContainer != null) {
            populateNavigationMenu(sidebarContainer, false);
        }
        if (drawerPanel != null && isDrawerOpen) {
            populateNavigationMenu(drawerPanel, true);
        }
    }

    private void buildToastOverlay() {
        toastContainer = new FrameLayout(this);
        toastContainer.setBackground(roundBg(theme.surfaceAlt, 14, theme.border, 1));
        toastContainer.setElevation(dp(10));
        toastContainer.setVisibility(View.GONE);
        toastText = new TextView(this);
        toastText.setTextColor(theme.text);
        toastText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        toastText.setTypeface(null, Typeface.BOLD);
        toastText.setPadding(dp(18), dp(10), dp(18), dp(10));
        toastContainer.addView(toastText);
    }

    private void showToast(String message) {
        handler.post(() -> {
            if (isDestroyedState || toastContainer == null || toastText == null) return;
            handler.removeCallbacks(hideToastRunnable);
            toastText.setText(message);
            applyCurrentPadding();
            toastContainer.setVisibility(View.VISIBLE);
            toastContainer.setAlpha(0f);
            toastContainer.setTranslationY(dp(16));
            toastContainer.animate().alpha(1f).translationY(0f).setDuration(160).start();
            handler.postDelayed(hideToastRunnable, 2400);
        });
    }

    private interface OptionSelectedListener {
        void onSelected(int index);
    }

    private void showOptionPicker(String title, String[] options, int selectedIndex, OptionSelectedListener listener) {
        LinearLayout card = makeModalCard(title);
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            boolean active = i == selectedIndex;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundBg(
                    active ? withAlpha(theme.accent, theme.dark ? 0x26 : 0x35) : theme.surfaceAlt,
                    10,
                    active ? theme.accent : theme.border,
                    1
            ));
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            row.setLayoutParams(lp);

            TextView tv = new TextView(this);
            tv.setText(options[i]);
            tv.setTextColor(theme.text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            if (active) {
                TextView mark = new TextView(this);
                mark.setText("✓");
                mark.setTextColor(theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f));
                mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                mark.setTypeface(null, Typeface.BOLD);
                row.addView(mark);
            }
            row.setOnClickListener(v -> {
                closeModal();
                listener.onSelected(idx);
            });
            addPressBounce(row);
            card.addView(row);
        }
        presentModal(card);
    }

    private void showWelcomeModal() {
        LinearLayout card = makeModalCard("Bem-vindo ao Músicas");
        TextView desc = new TextView(this);
        desc.setText("Player nativo em tema Monokai Pro com foco em estabilidade e desempenho.");
        desc.setTextColor(theme.textDim);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        desc.setLineSpacing(dp(2), 1.15f);
        card.addView(desc);

        String[] items = {
                "Busca rápida: digite :artista, >3:00 ou <2:00",
                "Motor nativo MediaExtractor + MediaCodec + AudioTrack sem congelar no seek",
                "Álbuns em grade de 3 colunas com página dedicada e capa ampliada",
                "Playlists M3U: crie, importe, exporte e acesse na seção Reprodução",
                "AudioFocus: pausa automaticamente ao tocar áudio em outro app",
                "Menu lateral fixo em tablets/laptops e menu hambúrguer no celular",
                "Configurações: tema Auto/Claro/Escuro, cor de destaque e JSON v3"
        };
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lLp.topMargin = dp(12);
        lLp.bottomMargin = dp(14);
        for (String line : items) {
            TextView tv = new TextView(this);
            tv.setText("•  " + line);
            tv.setTextColor(theme.text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tv.setPadding(0, dp(4), 0, dp(4));
            list.addView(tv);
        }
        card.addView(list, lLp);

        TextView okBtn = new TextView(this);
        okBtn.setText("Começar");
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setTextColor(theme.accentText);
        okBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        okBtn.setTypeface(null, Typeface.BOLD);
        okBtn.setBackground(roundBg(theme.accent, 12, 0, 0));
        okBtn.setPadding(dp(18), dp(12), dp(18), dp(12));
        okBtn.setOnClickListener(v -> {
            welcomeSeen = true;
            savePreferencesAndNotifyBackup();
            closeModal();
        });
        addPressBounce(okBtn);
        card.addView(okBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        presentModal(card);
    }

    private void showImportModeModal(String jsonRaw) {
        LinearLayout card = makeModalCard("Importar dados JSON (v3)");
        TextView msg = new TextView(this);
        msg.setText("Escolha como deseja aplicar os favoritos, playlists e preferências importados:");
        msg.setTextColor(theme.textDim);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.bottomMargin = dp(14);
        card.addView(msg, mLp);

        TextView mergeBtn = new TextView(this);
        mergeBtn.setText("Mesclar com dados atuais");
        mergeBtn.setGravity(Gravity.CENTER);
        mergeBtn.setTextColor(theme.accentText);
        mergeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mergeBtn.setTypeface(null, Typeface.BOLD);
        mergeBtn.setBackground(roundBg(theme.accent, 12, 0, 0));
        mergeBtn.setPadding(dp(16), dp(12), dp(16), dp(12));
        mergeBtn.setOnClickListener(v -> {
            closeModal();
            applyImportedJson(jsonRaw, false);
        });
        addPressBounce(mergeBtn);
        card.addView(mergeBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView replaceBtn = new TextView(this);
        replaceBtn.setText("Substituir tudo");
        replaceBtn.setGravity(Gravity.CENTER);
        replaceBtn.setTextColor(theme.accentPink);
        replaceBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        replaceBtn.setTypeface(null, Typeface.BOLD);
        replaceBtn.setBackground(roundBg(theme.surfaceAlt, 12, theme.accentPink, 1));
        replaceBtn.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(8);
        replaceBtn.setOnClickListener(v -> {
            closeModal();
            applyImportedJson(jsonRaw, true);
        });
        addPressBounce(replaceBtn);
        card.addView(replaceBtn, rLp);

        presentModal(card);
    }

    private LinearLayout makeModalCard(String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBg(theme.surface, 18, theme.border, 1));
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        card.setClickable(true);
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(theme.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.addView(tv, lp);
        return card;
    }

    private void presentModal(View card) {
        modalBackdrop.removeAllViews();
        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels - dp(40), dp(420));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                maxW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        modalBackdrop.addView(card, lp);
        modalBackdrop.setVisibility(View.VISIBLE);
        modalBackdrop.setAlpha(0f);
        card.setScaleX(0.95f);
        card.setScaleY(0.95f);
        modalBackdrop.animate().alpha(1f).setDuration(160).start();
        card.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
    }

    private void closeModal() {
        if (modalBackdrop == null || modalBackdrop.getVisibility() != View.VISIBLE) return;
        modalBackdrop.animate().alpha(0f).setDuration(140).withEndAction(() -> {
            modalBackdrop.setVisibility(View.GONE);
            modalBackdrop.removeAllViews();
        }).start();
    }

    private String buildExportJsonString() {
        try {
            JSONObject root = new JSONObject();
            root.put("version", 3);
            root.put("app", "Músicas");
            root.put("exportedAt", System.currentTimeMillis());

            JSONObject settings = new JSONObject();
            settings.put("themeMode", themeMode);
            settings.put("accentIndex", accentIndex);
            settings.put("sortMode", sortMode);
            settings.put("preciseSeek", preciseSeek);
            settings.put("showFileInfo", showFileInfo);
            settings.put("repeatOne", isRepeatOne);
            root.put("settings", settings);

            JSONArray favs = new JSONArray();
            for (Long id : favoriteIds) {
                favs.put(id);
            }
            root.put("favorites", favs);

            JSONArray pls = new JSONArray();
            for (Playlist p : playlists) {
                JSONObject po = new JSONObject();
                po.put("id", p.id);
                po.put("name", p.name);
                JSONArray sids = new JSONArray();
                for (Long sid : p.songIds) {
                    sids.put(sid);
                }
                po.put("songIds", sids);
                JSONArray raws = new JSONArray();
                for (String r : p.rawEntries) {
                    raws.put(r);
                }
                po.put("rawEntries", raws);
                po.put("m3u", formatPlaylistAsM3u(p));
                pls.put(po);
            }
            root.put("playlists", pls);
            return root.toString(2);
        } catch (Exception e) {
            return "{}";
        }
    }

    private void showCreatePlaylistModal() {
        showCreatePlaylistModal((List<Song>) null);
    }

    private void showCreatePlaylistModal(Song initialSong) {
        showCreatePlaylistModal(initialSong != null ? Collections.singletonList(initialSong) : null);
    }

    private void showCreatePlaylistModal(List<Song> initialSongs) {
        LinearLayout card = makeModalCard("Nova playlist (M3U)");
        EditText input = new EditText(this);
        input.setHint("Nome da playlist");
        input.setHintTextColor(theme.textDim);
        input.setTextColor(theme.text);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        input.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iLp.bottomMargin = dp(14);
        card.addView(input, iLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancel = new TextView(this);
        cancel.setText("Cancelar");
        cancel.setGravity(Gravity.CENTER);
        cancel.setTextColor(theme.textDim);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cancel.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        cancel.setPadding(dp(14), dp(11), dp(14), dp(11));
        cancel.setOnClickListener(v -> closeModal());
        addPressBounce(cancel);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.rightMargin = dp(8);
        actions.addView(cancel, cLp);

        TextView create = new TextView(this);
        create.setText("Criar");
        create.setGravity(Gravity.CENTER);
        create.setTextColor(theme.accentText);
        create.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        create.setTypeface(null, Typeface.BOLD);
        create.setBackground(roundBg(theme.accent, 10, 0, 0));
        create.setPadding(dp(14), dp(11), dp(14), dp(11));
        create.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                showToast("Digite um nome para a playlist");
                return;
            }
            Playlist p = new Playlist(UUID.randomUUID().toString(), name);
            if (initialSongs != null) {
                for (Song s : initialSongs) {
                    if (s != null && !p.songIds.contains(s.id)) {
                        p.songIds.add(s.id);
                    }
                }
            }
            playlists.add(p);
            savePlaylistM3uFile(p);
            savePreferencesAndNotifyBackup();
            activePlaylistId = p.id;
            closeModal();
            refreshNavMenus();
            if (initialSongs == null || initialSongs.isEmpty()) {
                switchPage(PAGE_PLAYLIST, true);
                showToast("Playlist \"" + p.name + "\" criada");
            } else if (initialSongs.size() == 1) {
                showToast("Adicionada a \"" + p.name + "\"");
            } else {
                showToast(p.songIds.size() + " músicas adicionadas a \"" + p.name + "\"");
            }
        });
        addPressBounce(create);
        actions.addView(create, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actions);
        presentModal(card);
        handler.postDelayed(() -> {
            input.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        }, 120);
    }

    private void showAddAlbumToPlaylistModal(Album album) {
        if (album == null || album.songs.isEmpty()) return;
        LinearLayout card = makeModalCard("Adicionar álbum à playlist");
        TextView sub = new TextView(this);
        sub.setText(album.name + " · " + album.songs.size() + (album.songs.size() == 1 ? " música" : " músicas"));
        sub.setTextColor(theme.textDim);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.bottomMargin = dp(10);
        card.addView(sub, sLp);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (Playlist p : playlists) {
            int alreadyCount = 0;
            for (Song s : album.songs) {
                if (p.songIds.contains(s.id)) {
                    alreadyCount++;
                }
            }
            boolean allIn = alreadyCount == album.songs.size();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundBg(allIn ? withAlpha(theme.accent, theme.dark ? 0x26 : 0x35) : theme.surfaceAlt,
                    10, allIn ? theme.accent : theme.border, 1));
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(8);
            row.setLayoutParams(rLp);

            IconView icon = new IconView(this, IconView.TYPE_PLAYLIST, allIn ? theme.accent : theme.textDim);
            row.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));

            TextView tv = new TextView(this);
            tv.setText(p.name);
            tv.setTextColor(theme.text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setPadding(dp(10), 0, dp(8), 0);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView badge = new TextView(this);
            badge.setText(allIn ? "Na lista" : String.valueOf(p.songIds.size()));
            badge.setTextColor(allIn ? (theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f)) : theme.textDim);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            row.addView(badge);

            row.setOnClickListener(v -> {
                int added = 0;
                for (Song s : album.songs) {
                    if (!p.songIds.contains(s.id)) {
                        p.songIds.add(s.id);
                        added++;
                    }
                }
                if (added > 0) {
                    savePlaylistM3uFile(p);
                    savePreferencesAndNotifyBackup();
                    refreshNavMenus();
                    showToast(added == 1
                            ? "1 música adicionada a \"" + p.name + "\""
                            : added + " músicas adicionadas a \"" + p.name + "\"");
                } else {
                    showToast("Álbum já está em \"" + p.name + "\"");
                }
                closeModal();
            });
            addPressBounce(row);
            list.addView(row);
        }

        scroll.addView(list);
        int maxListH = Math.min(dp(260), getResources().getDisplayMetrics().heightPixels / 3);
        card.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, playlists.isEmpty() ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT));
        if (!playlists.isEmpty() && playlists.size() > 5) {
            scroll.getLayoutParams().height = maxListH;
        }

        TextView newBtn = new TextView(this);
        newBtn.setText("+ Nova playlist com este álbum");
        newBtn.setGravity(Gravity.CENTER);
        newBtn.setTextColor(theme.accentText);
        newBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        newBtn.setTypeface(null, Typeface.BOLD);
        newBtn.setBackground(roundBg(theme.accent, 10, 0, 0));
        newBtn.setPadding(dp(14), dp(11), dp(14), dp(11));
        newBtn.setOnClickListener(v -> {
            closeModal();
            showCreatePlaylistModal(album.songs);
        });
        addPressBounce(newBtn);
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nLp.topMargin = dp(4);
        card.addView(newBtn, nLp);

        presentModal(card);
    }

    private void showRenamePlaylistModal(Playlist playlist) {
        LinearLayout card = makeModalCard("Renomear playlist");
        EditText input = new EditText(this);
        input.setText(playlist.name);
        input.setSelection(playlist.name.length());
        input.setTextColor(theme.text);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        input.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iLp.bottomMargin = dp(14);
        card.addView(input, iLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancel = new TextView(this);
        cancel.setText("Cancelar");
        cancel.setGravity(Gravity.CENTER);
        cancel.setTextColor(theme.textDim);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cancel.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        cancel.setPadding(dp(14), dp(11), dp(14), dp(11));
        cancel.setOnClickListener(v -> closeModal());
        addPressBounce(cancel);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.rightMargin = dp(8);
        actions.addView(cancel, cLp);

        TextView save = new TextView(this);
        save.setText("Salvar");
        save.setGravity(Gravity.CENTER);
        save.setTextColor(theme.accentText);
        save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        save.setTypeface(null, Typeface.BOLD);
        save.setBackground(roundBg(theme.accent, 10, 0, 0));
        save.setPadding(dp(14), dp(11), dp(14), dp(11));
        save.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                showToast("Digite um nome válido");
                return;
            }
            playlist.name = name;
            savePlaylistM3uFile(playlist);
            savePreferencesAndNotifyBackup();
            closeModal();
            if (currentPage == PAGE_PLAYLIST && playlist.id.equals(activePlaylistId)) {
                pageTitleText.setText(playlist.name);
            }
            refreshNavMenus();
            showToast("Playlist renomeada");
        });
        addPressBounce(save);
        actions.addView(save, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actions);
        presentModal(card);
    }

    private void showDeletePlaylistModal(Playlist playlist) {
        LinearLayout card = makeModalCard("Excluir playlist?");
        TextView msg = new TextView(this);
        msg.setText("Remover \"" + playlist.name + "\" e seu arquivo .m3u local? As músicas não serão apagadas do aparelho.");
        msg.setTextColor(theme.textDim);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        msg.setLineSpacing(dp(2), 1.15f);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.bottomMargin = dp(14);
        card.addView(msg, mLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancel = new TextView(this);
        cancel.setText("Cancelar");
        cancel.setGravity(Gravity.CENTER);
        cancel.setTextColor(theme.textDim);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cancel.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        cancel.setPadding(dp(14), dp(11), dp(14), dp(11));
        cancel.setOnClickListener(v -> closeModal());
        addPressBounce(cancel);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.rightMargin = dp(8);
        actions.addView(cancel, cLp);

        TextView del = new TextView(this);
        del.setText("Excluir");
        del.setGravity(Gravity.CENTER);
        del.setTextColor(theme.accentPink);
        del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        del.setTypeface(null, Typeface.BOLD);
        del.setBackground(roundBg(theme.surfaceAlt, 10, theme.accentPink, 1));
        del.setPadding(dp(14), dp(11), dp(14), dp(11));
        del.setOnClickListener(v -> {
            playlists.remove(playlist);
            deletePlaylistM3uFile(playlist.id);
            savePreferencesAndNotifyBackup();
            if (playlist.id.equals(activePlaylistId)) {
                activePlaylistId = null;
                switchPage(PAGE_LIBRARY, true);
            } else {
                refreshNavMenus();
            }
            closeModal();
            showToast("Playlist excluída");
        });
        addPressBounce(del);
        actions.addView(del, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actions);
        presentModal(card);
    }

    private void showAddToPlaylistModal(Song song) {
        if (song == null) return;
        LinearLayout card = makeModalCard("Adicionar à playlist");
        TextView sub = new TextView(this);
        sub.setText(song.title + " — " + song.artist);
        sub.setTextColor(theme.textDim);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.bottomMargin = dp(10);
        card.addView(sub, sLp);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (Playlist p : playlists) {
            boolean already = p.songIds.contains(song.id);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundBg(already ? withAlpha(theme.accent, theme.dark ? 0x26 : 0x35) : theme.surfaceAlt,
                    10, already ? theme.accent : theme.border, 1));
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(8);
            row.setLayoutParams(rLp);

            IconView icon = new IconView(this, IconView.TYPE_PLAYLIST, already ? theme.accent : theme.textDim);
            row.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));

            TextView tv = new TextView(this);
            tv.setText(p.name);
            tv.setTextColor(theme.text);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setPadding(dp(10), 0, dp(8), 0);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView badge = new TextView(this);
            badge.setText(already ? "Na lista" : String.valueOf(p.songIds.size()));
            badge.setTextColor(already ? (theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f)) : theme.textDim);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            row.addView(badge);

            row.setOnClickListener(v -> {
                if (already) {
                    p.songIds.remove(Long.valueOf(song.id));
                    showToast("Removida de \"" + p.name + "\"");
                } else {
                    p.songIds.add(song.id);
                    showToast("Adicionada a \"" + p.name + "\"");
                }
                savePlaylistM3uFile(p);
                savePreferencesAndNotifyBackup();
                refreshNavMenus();
                if (currentPage == PAGE_PLAYLIST && p.id.equals(activePlaylistId)) {
                    applyFilter();
                }
                closeModal();
            });
            addPressBounce(row);
            list.addView(row);
        }

        scroll.addView(list);
        int maxListH = Math.min(dp(260), getResources().getDisplayMetrics().heightPixels / 3);
        card.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, playlists.isEmpty() ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT));
        if (!playlists.isEmpty() && playlists.size() > 5) {
            scroll.getLayoutParams().height = maxListH;
        }

        TextView newBtn = new TextView(this);
        newBtn.setText("+ Nova playlist com esta música");
        newBtn.setGravity(Gravity.CENTER);
        newBtn.setTextColor(theme.accentText);
        newBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        newBtn.setTypeface(null, Typeface.BOLD);
        newBtn.setBackground(roundBg(theme.accent, 10, 0, 0));
        newBtn.setPadding(dp(14), dp(11), dp(14), dp(11));
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nLp.topMargin = dp(6);
        newBtn.setOnClickListener(v -> {
            closeModal();
            showCreatePlaylistModal(song);
        });
        addPressBounce(newBtn);
        card.addView(newBtn, nLp);

        presentModal(card);
    }

    private void showPlaylistSongOptionsModal(Song song) {
        Playlist active = getActivePlaylist();
        if (active == null || song == null) return;
        LinearLayout card = makeModalCard(song.title);
        TextView sub = new TextView(this);
        sub.setText(song.artist);
        sub.setTextColor(theme.textDim);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.bottomMargin = dp(12);
        card.addView(sub, sLp);

        TextView addOther = new TextView(this);
        addOther.setText("Adicionar a outra playlist");
        addOther.setGravity(Gravity.CENTER);
        addOther.setTextColor(theme.text);
        addOther.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        addOther.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        addOther.setPadding(dp(14), dp(11), dp(14), dp(11));
        addOther.setOnClickListener(v -> {
            closeModal();
            showAddToPlaylistModal(song);
        });
        addPressBounce(addOther);
        card.addView(addOther, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView removeBtn = new TextView(this);
        removeBtn.setText("Remover de \"" + active.name + "\"");
        removeBtn.setGravity(Gravity.CENTER);
        removeBtn.setTextColor(theme.accentPink);
        removeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        removeBtn.setTypeface(null, Typeface.BOLD);
        removeBtn.setBackground(roundBg(theme.surfaceAlt, 10, theme.accentPink, 1));
        removeBtn.setPadding(dp(14), dp(11), dp(14), dp(11));
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(8);
        removeBtn.setOnClickListener(v -> {
            active.songIds.remove(Long.valueOf(song.id));
            savePlaylistM3uFile(active);
            savePreferencesAndNotifyBackup();
            refreshNavMenus();
            applyFilter();
            closeModal();
            showToast("Removida da playlist");
        });
        addPressBounce(removeBtn);
        card.addView(removeBtn, rLp);

        presentModal(card);
    }

    private void showAddSongsToPlaylistModal(Playlist playlist) {
        if (allSongs.isEmpty()) {
            showToast("Nenhuma música disponível na biblioteca");
            return;
        }
        LinearLayout card = makeModalCard("Músicas em \"" + playlist.name + "\"");
        final Set<Long> selected = new LinkedHashSet<>(playlist.songIds);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (Song s : allSongs) {
            boolean checked = selected.contains(s.id);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(8), dp(10), dp(8));
            row.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(6);
            row.setLayoutParams(rLp);

            TextView box = new TextView(this);
            box.setGravity(Gravity.CENTER);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            box.setTypeface(null, Typeface.BOLD);
            box.setText(checked ? "✓" : "");
            box.setTextColor(theme.accentText);
            box.setBackground(roundBg(checked ? theme.accent : theme.surface, 6, checked ? theme.accent : theme.border, 1));
            row.addView(box, new LinearLayout.LayoutParams(dp(22), dp(22)));

            LinearLayout meta = new LinearLayout(this);
            meta.setOrientation(LinearLayout.VERTICAL);
            meta.setPadding(dp(10), 0, 0, 0);
            TextView t = new TextView(this);
            t.setText(s.title);
            t.setTextColor(theme.text);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            meta.addView(t);
            TextView a = new TextView(this);
            a.setText(s.artist + " · " + formatDuration(s.durationMs));
            a.setTextColor(theme.textDim);
            a.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            a.setSingleLine(true);
            a.setEllipsize(TextUtils.TruncateAt.END);
            meta.addView(a);
            row.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.setOnClickListener(v -> {
                if (selected.contains(s.id)) {
                    selected.remove(s.id);
                    box.setText("");
                    box.setBackground(roundBg(theme.surface, 6, theme.border, 1));
                } else {
                    selected.add(s.id);
                    box.setText("✓");
                    box.setBackground(roundBg(theme.accent, 6, theme.accent, 1));
                }
            });
            list.addView(row);
        }

        scroll.addView(list);
        int maxH = Math.min(dp(340), (int) (getResources().getDisplayMetrics().heightPixels * 0.45f));
        card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxH));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.topMargin = dp(12);

        TextView cancel = new TextView(this);
        cancel.setText("Cancelar");
        cancel.setGravity(Gravity.CENTER);
        cancel.setTextColor(theme.textDim);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cancel.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
        cancel.setPadding(dp(14), dp(11), dp(14), dp(11));
        cancel.setOnClickListener(v -> closeModal());
        addPressBounce(cancel);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.rightMargin = dp(8);
        actions.addView(cancel, cLp);

        TextView save = new TextView(this);
        save.setText("Salvar");
        save.setGravity(Gravity.CENTER);
        save.setTextColor(theme.accentText);
        save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        save.setTypeface(null, Typeface.BOLD);
        save.setBackground(roundBg(theme.accent, 10, 0, 0));
        save.setPadding(dp(14), dp(11), dp(14), dp(11));
        save.setOnClickListener(v -> {
            playlist.songIds.clear();
            playlist.songIds.addAll(selected);
            savePlaylistM3uFile(playlist);
            savePreferencesAndNotifyBackup();
            refreshNavMenus();
            applyFilter();
            closeModal();
            showToast("Playlist atualizada (" + playlist.songIds.size() + " músicas)");
        });
        addPressBounce(save);
        actions.addView(save, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(actions, aLp);

        presentModal(card);
    }

    private void startExportM3uSaf(Playlist playlist) {
        if (playlist == null) return;
        pendingExportPlaylistId = playlist.id;
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("audio/x-mpegurl");
            intent.putExtra(Intent.EXTRA_TITLE, sanitizeFileName(playlist.name) + ".m3u");
            startActivityForResult(intent, REQ_EXPORT_M3U);
        } catch (Exception e) {
            pendingExportPlaylistId = null;
            showToast("Não foi possível abrir o seletor de arquivos");
        }
    }

    private void startImportM3uSaf() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                    "audio/x-mpegurl",
                    "audio/mpegurl",
                    "application/x-mpegurl",
                    "text/plain",
                    "application/octet-stream"
            });
            startActivityForResult(intent, REQ_IMPORT_M3U);
        } catch (Exception e) {
            showToast("Não foi possível abrir o seletor de arquivos");
        }
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{"_display_name"}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.trim().isEmpty()) {
                    return n.trim();
                }
            }
        } catch (Exception ignored) {
        }
        return "Playlist importada";
    }

    private void startExportJsonSaf() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "musicas-backup-v3.json");
            startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (Exception e) {
            showToast("Não foi possível abrir o seletor de arquivos");
        }
    }

    private void startImportJsonSaf() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            startActivityForResult(intent, REQ_IMPORT_JSON);
        } catch (Exception e) {
            showToast("Não foi possível abrir o seletor de arquivos");
        }
    }

    private void copyJsonToClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Músicas JSON", buildExportJsonString()));
            showToast("JSON copiado para a área de transferência");
        }
    }

    private void applyImportedJson(String raw, boolean replace) {
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has("settings")) {
                JSONObject s = obj.getJSONObject("settings");
                if (s.has("themeMode")) {
                    int tm = s.getInt("themeMode");
                    if (tm >= THEME_AUTO && tm <= THEME_DARK) themeMode = tm;
                }
                if (s.has("accentIndex")) {
                    int ai = s.getInt("accentIndex");
                    if (ai >= 0 && ai < ACCENT_COLORS.length) accentIndex = ai;
                }
                if (s.has("sortMode")) {
                    int sm = s.getInt("sortMode");
                    if (sm >= SORT_TITLE && sm <= SORT_DURATION_ASC) sortMode = sm;
                }
                if (s.has("preciseSeek")) preciseSeek = s.getBoolean("preciseSeek");
                if (s.has("showFileInfo")) {
                    showFileInfo = s.getBoolean("showFileInfo");
                    applyFullPlayerFileInfoLayout();
                }
                if (s.has("repeatOne")) isRepeatOne = s.getBoolean("repeatOne");
            }
            if (replace) {
                favoriteIds.clear();
                for (Playlist old : playlists) {
                    deletePlaylistM3uFile(old.id);
                }
                playlists.clear();
                activePlaylistId = null;
            }
            if (obj.has("favorites")) {
                JSONArray favs = obj.getJSONArray("favorites");
                for (int i = 0; i < favs.length(); i++) {
                    favoriteIds.add(favs.getLong(i));
                }
            }
            if (obj.has("playlists")) {
                JSONArray pls = obj.getJSONArray("playlists");
                for (int i = 0; i < pls.length(); i++) {
                    JSONObject po = pls.getJSONObject(i);
                    String id = po.optString("id", UUID.randomUUID().toString());
                    String name = po.optString("name", "Playlist");
                    Playlist target = replace ? null : findPlaylistById(id);
                    if (target == null) {
                        target = new Playlist(id, name);
                        playlists.add(target);
                    } else {
                        target.name = name;
                    }
                    if (po.has("songIds")) {
                        JSONArray sids = po.getJSONArray("songIds");
                        for (int j = 0; j < sids.length(); j++) {
                            long sid = sids.getLong(j);
                            if (!target.songIds.contains(sid)) {
                                target.songIds.add(sid);
                            }
                        }
                    }
                    if (po.has("rawEntries")) {
                        JSONArray raws = po.getJSONArray("rawEntries");
                        for (int j = 0; j < raws.length(); j++) {
                            String re = raws.optString(j, "").trim();
                            if (!re.isEmpty() && !target.rawEntries.contains(re)) {
                                target.rawEntries.add(re);
                            }
                        }
                    } else if (po.has("m3u") && target.songIds.isEmpty()) {
                        Playlist parsed = parseM3uToPlaylist(target.id, po.optString("m3u", ""), target.name);
                        target.songIds.addAll(parsed.songIds);
                        target.rawEntries.addAll(parsed.rawEntries);
                    }
                    savePlaylistM3uFile(target);
                }
            }
            savePreferencesAndNotifyBackup();
            resolveTheme();
            rebuildUiPreservingState();
            showToast(replace ? "Backup substituído com sucesso" : "Backup mesclado com sucesso");
        } catch (Exception e) {
            showToast("Arquivo JSON inválido");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (requestCode == REQ_EXPORT_M3U) {
                pendingExportPlaylistId = null;
            }
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_JSON) {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    os.write(buildExportJsonString().getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    showToast("Backup JSON exportado");
                }
            } catch (Exception e) {
                showToast("Falha ao exportar arquivo JSON");
            }
        } else if (requestCode == REQ_IMPORT_JSON) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = is.read(buf)) >= 0) {
                        bos.write(buf, 0, n);
                    }
                    String raw = bos.toString(StandardCharsets.UTF_8.name());
                    showImportModeModal(raw);
                }
            } catch (Exception e) {
                showToast("Falha ao ler arquivo JSON");
            }
        } else if (requestCode == REQ_EXPORT_M3U) {
            Playlist p = findPlaylistById(pendingExportPlaylistId);
            pendingExportPlaylistId = null;
            if (p == null) {
                showToast("Playlist não encontrada");
                return;
            }
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    os.write(formatPlaylistAsM3u(p).getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    showToast("Playlist .m3u exportada");
                }
            } catch (Exception e) {
                showToast("Falha ao exportar playlist .m3u");
            }
        } else if (requestCode == REQ_IMPORT_M3U) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[2048];
                    int n;
                    while ((n = is.read(buf)) >= 0) {
                        bos.write(buf, 0, n);
                    }
                    String raw = bos.toString(StandardCharsets.UTF_8.name());
                    String fallback = queryDisplayName(uri);
                    if (fallback.toLowerCase(Locale.ROOT).endsWith(".m3u8")) {
                        fallback = fallback.substring(0, fallback.length() - 5);
                    } else if (fallback.toLowerCase(Locale.ROOT).endsWith(".m3u")) {
                        fallback = fallback.substring(0, fallback.length() - 4);
                    }
                    Playlist imported = parseM3uToPlaylist(UUID.randomUUID().toString(), raw, fallback);
                    playlists.add(imported);
                    savePlaylistM3uFile(imported);
                    savePreferencesAndNotifyBackup();
                    activePlaylistId = imported.id;
                    refreshNavMenus();
                    switchPage(PAGE_PLAYLIST, true);
                    showToast("Playlist \"" + imported.name + "\" (" + imported.songIds.size() + " músicas)");
                }
            } catch (Exception e) {
                showToast("Falha ao importar arquivo .m3u");
            }
        }
    }

    private void toggleSearch() {
        if (isSearchOpen) {
            closeSearch();
        } else {
            isSearchOpen = true;
            pageTitleText.setVisibility(View.GONE);
            searchIconBtn.setVisibility(View.GONE);
            searchInput.setVisibility(View.VISIBLE);
            searchClearBtn.setVisibility(View.VISIBLE);
            headerSpacer.setVisibility(View.GONE);
            headerStatsText.setVisibility(View.GONE);
            searchInput.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    private void closeSearch() {
        isSearchOpen = false;
        isFormattingSearch = true;
        searchInput.setText("");
        isFormattingSearch = false;
        searchInput.setVisibility(View.GONE);
        searchClearBtn.setVisibility(View.GONE);
        pageTitleText.setVisibility(View.VISIBLE);
        boolean searchable = currentPage == PAGE_LIBRARY || currentPage == PAGE_FAVORITES
                || currentPage == PAGE_PLAYLIST || currentPage == PAGE_ALBUMS;
        searchIconBtn.setVisibility(searchable ? View.VISIBLE : View.GONE);
        headerSpacer.setVisibility(View.VISIBLE);
        headerStatsText.setVisibility(searchable || currentPage == PAGE_ALBUM_DETAIL ? View.VISIBLE : View.GONE);
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
        currentSearchQuery = "";
        if (currentPage == PAGE_ALBUMS) {
            applyAlbumsFilter();
        } else {
            applyFilter();
        }
    }

    private static class PillHighlightSpan extends ReplacementSpan {
        private final int bgColor;
        private final int textColor;
        private final float padH;
        private final float padV;
        private final float radius;

        PillHighlightSpan(int bgColor, int textColor, float padH, float padV, float radius) {
            this.bgColor = bgColor;
            this.textColor = textColor;
            this.padH = padH;
            this.padV = padV;
            this.radius = radius;
        }

        @Override
        public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
            return Math.round(paint.measureText(text, start, end) + padH * 2f);
        }

        @Override
        public void draw(Canvas canvas, CharSequence text, int start, int end,
                         float x, int top, int y, int bottom, Paint paint) {
            float textWidth = paint.measureText(text, start, end);
            Paint.FontMetrics fm = paint.getFontMetrics();
            float rectTop = y + fm.ascent - padV;
            float rectBottom = y + fm.descent + padV;
            RectF rect = new RectF(x, rectTop, x + textWidth + padH * 2f, rectBottom);
            int prevColor = paint.getColor();
            paint.setColor(bgColor);
            canvas.drawRoundRect(rect, radius, radius, paint);
            paint.setColor(textColor);
            canvas.drawText(text, start, end, x + padH, y, paint);
            paint.setColor(prevColor);
        }
    }

    private void applySearchHighlight(Editable s, String raw) {
        if (s == null) return;
        isFormattingSearch = true;
        try {
            ForegroundColorSpan[] oldFg = s.getSpans(0, s.length(), ForegroundColorSpan.class);
            for (ForegroundColorSpan sp : oldFg) s.removeSpan(sp);
            BackgroundColorSpan[] oldBg = s.getSpans(0, s.length(), BackgroundColorSpan.class);
            for (BackgroundColorSpan sp : oldBg) s.removeSpan(sp);
            PillHighlightSpan[] oldPills = s.getSpans(0, s.length(), PillHighlightSpan.class);
            for (PillHighlightSpan sp : oldPills) s.removeSpan(sp);

            if (!raw.isEmpty()) {
                char first = raw.charAt(0);
                int baseColor = 0;
                if (first == ':') {
                    baseColor = theme.accentPurple;
                } else if (first == '>') {
                    baseColor = theme.accentGreen;
                } else if (first == '<') {
                    baseColor = theme.accentPink;
                }
                if (baseColor != 0) {
                    int bgColor = withAlpha(baseColor, theme.dark ? 0x38 : 0x30);
                    int fgColor = theme.dark ? baseColor : darkenColor(baseColor, 0.58f);
                    s.setSpan(new PillHighlightSpan(bgColor, fgColor, dp(6), dp(1), dp(10)),
                            0, raw.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        } finally {
            isFormattingSearch = false;
        }
    }

    private void applyFilter() {
        if (currentPage == PAGE_ALBUMS) {
            applyAlbumsFilter();
            return;
        }
        if (currentPage == PAGE_ALBUM_DETAIL) {
            bindAlbumDetail(getActiveAlbum(), false);
            return;
        }
        displayedSongs.clear();
        List<Song> source = new ArrayList<>();
        boolean preservePlaylistOrder = false;
        if (currentPage == PAGE_FAVORITES) {
            for (Song song : allSongs) {
                if (favoriteIds.contains(song.id)) {
                    source.add(song);
                }
            }
        } else if (currentPage == PAGE_PLAYLIST) {
            Playlist active = getActivePlaylist();
            if (active != null) {
                preservePlaylistOrder = true;
                for (Long sid : active.songIds) {
                    Song found = findSongById(sid);
                    if (found != null) {
                        source.add(found);
                    }
                }
            }
        } else {
            source.addAll(allSongs);
        }

        String q = currentSearchQuery.trim();
        if (q.isEmpty()) {
            displayedSongs.addAll(source);
        } else if (q.startsWith(":")) {
            String term = q.substring(1).trim().toLowerCase(Locale.ROOT);
            for (Song song : source) {
                if (term.isEmpty() || song.artist.toLowerCase(Locale.ROOT).contains(term)) {
                    displayedSongs.add(song);
                }
            }
        } else if (q.startsWith(">") || q.startsWith("<")) {
            boolean greater = q.startsWith(">");
            long targetMs = parseDurationMs(q.substring(1).trim());
            if (targetMs < 0) {
                displayedSongs.addAll(source);
            } else {
                for (Song song : source) {
                    if (greater ? song.durationMs > targetMs : song.durationMs < targetMs) {
                        displayedSongs.add(song);
                    }
                }
            }
        } else {
            String term = q.toLowerCase(Locale.ROOT);
            for (Song song : source) {
                if (song.title.toLowerCase(Locale.ROOT).contains(term)
                        || song.artist.toLowerCase(Locale.ROOT).contains(term)
                        || song.album.toLowerCase(Locale.ROOT).contains(term)) {
                    displayedSongs.add(song);
                }
            }
        }

        if (!preservePlaylistOrder || !q.isEmpty()) {
            Comparator<Song> cmp;
            switch (sortMode) {
                case SORT_ARTIST:
                    cmp = (a, b) -> {
                        int r = a.artist.compareToIgnoreCase(b.artist);
                        return r != 0 ? r : a.title.compareToIgnoreCase(b.title);
                    };
                    break;
                case SORT_DURATION_DESC:
                    cmp = (a, b) -> Long.compare(b.durationMs, a.durationMs);
                    break;
                case SORT_DURATION_ASC:
                    cmp = (a, b) -> Long.compare(a.durationMs, b.durationMs);
                    break;
                default:
                    cmp = (a, b) -> a.title.compareToIgnoreCase(b.title);
                    break;
            }
            Collections.sort(displayedSongs, cmp);
        }

        updateHeaderStats();
        if (emptyListText != null) {
            if (displayedSongs.isEmpty()) {
                emptyListText.setVisibility(View.VISIBLE);
                if (currentPage == PAGE_FAVORITES) {
                    emptyListText.setText("Nenhuma música favorita ainda.\nToque no coração no player para salvar.");
                } else if (currentPage == PAGE_PLAYLIST) {
                    emptyListText.setText(!q.isEmpty()
                            ? "Nenhuma música encontrada para \"" + q + "\"."
                            : "Playlist vazia.\nToque em \"Adicionar\" ou segure uma música.");
                } else if (!q.isEmpty()) {
                    emptyListText.setText("Nenhuma música encontrada para \"" + q + "\".");
                } else {
                    emptyListText.setText("Nenhuma música encontrada no dispositivo.");
                }
            } else {
                emptyListText.setVisibility(View.GONE);
            }
        }
        if (songAdapter != null) {
            songAdapter.notifyDataSetChanged();
        }
    }

    private void rebuildAlbums() {
        allAlbums.clear();
        Map<String, Album> byKey = new LinkedHashMap<>();
        Map<String, Set<String>> albumArtists = new LinkedHashMap<>();

        for (Song song : allSongs) {
            String raw = song.album != null ? song.album.trim() : "";
            boolean isUnknown = raw.isEmpty()
                    || raw.equalsIgnoreCase("<unknown>")
                    || raw.equalsIgnoreCase("unknown");
            String displayName = isUnknown ? "Álbum desconhecido" : raw;
            String key = isUnknown ? "__unknown__" : displayName.toLowerCase(Locale.ROOT);

            Album album = byKey.get(key);
            if (album == null) {
                album = new Album(key, displayName, song.artist, song.albumId);
                byKey.put(key, album);
                albumArtists.put(key, new LinkedHashSet<>());
            }
            album.songs.add(song);
            album.totalDurationMs += song.durationMs;
            if (song.artist != null && !song.artist.isEmpty() && !song.artist.equals("Desconhecido")) {
                albumArtists.get(key).add(song.artist);
            }
        }

        for (Album album : byKey.values()) {
            Set<String> artists = albumArtists.get(album.key);
            if (artists != null && artists.size() > 1) {
                album.artist = "Vários artistas";
            } else if (artists != null && artists.size() == 1) {
                album.artist = artists.iterator().next();
            }
            Collections.sort(album.songs, (a, b) -> {
                if (a.trackNumber != b.trackNumber) {
                    if (a.trackNumber == 0) return 1;
                    if (b.trackNumber == 0) return -1;
                    return Integer.compare(a.trackNumber, b.trackNumber);
                }
                return a.title.compareToIgnoreCase(b.title);
            });
            allAlbums.add(album);
        }

        Collections.sort(allAlbums, (a, b) -> {
            if ("__unknown__".equals(a.key) && !"__unknown__".equals(b.key)) return 1;
            if (!"__unknown__".equals(a.key) && "__unknown__".equals(b.key)) return -1;
            return a.name.compareToIgnoreCase(b.name);
        });
    }

    private Album getActiveAlbum() {
        if (activeAlbumKey == null) return null;
        for (Album a : allAlbums) {
            if (activeAlbumKey.equals(a.key)) {
                return a;
            }
        }
        return null;
    }

    private void applyAlbumsFilter() {
        displayedAlbums.clear();
        String q = currentSearchQuery.trim();
        if (q.isEmpty()) {
            displayedAlbums.addAll(allAlbums);
        } else if (q.startsWith(":")) {
            String term = q.substring(1).trim().toLowerCase(Locale.ROOT);
            for (Album a : allAlbums) {
                if (term.isEmpty() || a.artist.toLowerCase(Locale.ROOT).contains(term)) {
                    displayedAlbums.add(a);
                }
            }
        } else {
            String term = q.toLowerCase(Locale.ROOT);
            for (Album a : allAlbums) {
                if (a.name.toLowerCase(Locale.ROOT).contains(term)
                        || a.artist.toLowerCase(Locale.ROOT).contains(term)) {
                    displayedAlbums.add(a);
                }
            }
        }

        if (headerStatsText != null && currentPage == PAGE_ALBUMS) {
            int totalTracks = 0;
            for (Album a : displayedAlbums) {
                totalTracks += a.songs.size();
            }
            String aLabel = displayedAlbums.size() == 1 ? "1 álbum" : displayedAlbums.size() + " álbuns";
            String sLabel = totalTracks == 1 ? "1 música" : totalTracks + " músicas";
            headerStatsText.setText(aLabel + " · " + sLabel);
        }

        if (emptyAlbumsText != null) {
            if (displayedAlbums.isEmpty()) {
                emptyAlbumsText.setVisibility(View.VISIBLE);
                emptyAlbumsText.setText(!q.isEmpty()
                        ? "Nenhum álbum encontrado para \"" + q + "\"."
                        : "Nenhum álbum encontrado no dispositivo.");
            } else {
                emptyAlbumsText.setVisibility(View.GONE);
            }
        }
        if (albumAdapter != null) {
            albumAdapter.notifyDataSetChanged();
        }
    }

    private void bindAlbumDetail(Album album, boolean animateCover) {
        if (album == null) {
            displayedAlbumSongs.clear();
            if (albumSongAdapter != null) albumSongAdapter.notifyDataSetChanged();
            return;
        }
        displayedAlbumSongs.clear();
        displayedAlbumSongs.addAll(album.songs);
        if (albumDetailTitle != null) {
            albumDetailTitle.setText(album.name);
        }
        if (albumDetailSubtitle != null) {
            String countLabel = album.songs.size() == 1 ? "1 música" : album.songs.size() + " músicas";
            albumDetailSubtitle.setText(album.artist + " · " + countLabel + " · " + formatDuration(album.totalDurationMs));
        }
        if (headerStatsText != null && currentPage == PAGE_ALBUM_DETAIL) {
            String label = album.songs.size() == 1 ? "1 música" : album.songs.size() + " músicas";
            headerStatsText.setText(label + " · " + formatDuration(album.totalDurationMs));
        }
        if (albumDetailArt != null) {
            loadAlbumArtInto(album, albumDetailArt);
        }
        if (albumDetailArtFrame != null && animateCover) {
            albumDetailArtFrame.animate().cancel();
            albumDetailArtFrame.setScaleX(0.62f);
            albumDetailArtFrame.setScaleY(0.62f);
            albumDetailArtFrame.setAlpha(0.35f);
            albumDetailArtFrame.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(260)
                    .start();
        }
        if (albumSongsListView != null) {
            albumSongsListView.setSelection(0);
        }
        if (albumSongAdapter != null) {
            albumSongAdapter.notifyDataSetChanged();
        }
    }

    private long parseDurationMs(String s) {
        if (s.isEmpty()) return -1;
        try {
            if (s.contains(":")) {
                String[] parts = s.split(":");
                if (parts.length == 2) {
                    long m = Long.parseLong(parts[0].trim());
                    long sec = Long.parseLong(parts[1].trim());
                    if (m < 0 || sec < 0 || sec >= 60) return -1;
                    return (m * 60 + sec) * 1000L;
                } else if (parts.length == 3) {
                    long h = Long.parseLong(parts[0].trim());
                    long m = Long.parseLong(parts[1].trim());
                    long sec = Long.parseLong(parts[2].trim());
                    if (h < 0 || m < 0 || m >= 60 || sec < 0 || sec >= 60) return -1;
                    return (h * 3600 + m * 60 + sec) * 1000L;
                }
            } else {
                long sec = Long.parseLong(s);
                if (sec < 0) return -1;
                return sec * 1000L;
            }
        } catch (NumberFormatException ignored) {
            return -1;
        }
        return -1;
    }

    private void updateHeaderStats() {
        if (headerStatsText == null) return;
        long totalMs = 0;
        for (Song s : displayedSongs) {
            totalMs += s.durationMs;
        }
        String label = displayedSongs.size() == 1 ? "1 música" : displayedSongs.size() + " músicas";
        headerStatsText.setText(label + " · " + formatDuration(totalMs));
    }

    private void buildMiniPlayer() {
        miniPlayer = new LinearLayout(this);
        miniPlayer.setOrientation(LinearLayout.VERTICAL);
        miniPlayer.setBackground(roundBgCorners(theme.surface, 20, 20, 0, 0, theme.border, 1));
        miniPlayer.setElevation(dp(8));
        miniPlayer.setVisibility(View.GONE);

        View miniHandle = new View(this);
        miniHandle.setBackground(roundBg(theme.border, 4, 0, 0));
        LinearLayout.LayoutParams mhLp = new LinearLayout.LayoutParams(dp(36), dp(4));
        mhLp.gravity = Gravity.CENTER_HORIZONTAL;
        mhLp.topMargin = dp(7);
        miniPlayer.addView(miniHandle, mhLp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(6), dp(10), dp(10));

        miniArt = new ImageView(this);
        miniArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        miniArt.setBackground(roundBg(theme.surfaceAlt, 10, 0, 0));
        miniArt.setClipToOutline(true);
        row.addView(miniArt, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.VERTICAL);
        meta.setPadding(dp(12), 0, dp(8), 0);

        miniTitle = new TextView(this);
        miniTitle.setTextColor(theme.text);
        miniTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        miniTitle.setTypeface(null, Typeface.BOLD);
        miniTitle.setSingleLine(true);
        miniTitle.setEllipsize(TextUtils.TruncateAt.END);
        meta.addView(miniTitle);

        miniArtist = new TextView(this);
        miniArtist.setTextColor(theme.textDim);
        miniArtist.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        miniArtist.setSingleLine(true);
        miniArtist.setEllipsize(TextUtils.TruncateAt.END);
        meta.addView(miniArtist);

        row.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IconView prev = new IconView(this, IconView.TYPE_PREV, theme.text);
        prev.setPadding(dp(9), dp(9), dp(9), dp(9));
        prev.setOnClickListener(v -> playPrevious());
        row.addView(prev, new LinearLayout.LayoutParams(dp(38), dp(38)));

        miniPlayBtn = new IconView(this, IconView.TYPE_PLAY, theme.accentText);
        miniPlayBtn.setBackground(roundBg(theme.accent, 14, 0, 0));
        miniPlayBtn.setPadding(dp(10), dp(10), dp(10), dp(10));
        miniPlayBtn.setOnClickListener(v -> togglePlayPause());
        addPressBounce(miniPlayBtn);
        row.addView(miniPlayBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));

        IconView next = new IconView(this, IconView.TYPE_NEXT, theme.text);
        next.setPadding(dp(9), dp(9), dp(9), dp(9));
        next.setOnClickListener(v -> playNext());
        row.addView(next, new LinearLayout.LayoutParams(dp(38), dp(38)));

        miniPlayer.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout barWrap = new FrameLayout(this);
        barWrap.setBackgroundColor(theme.surfaceAlt);
        miniProgressTrack = barWrap;
        miniProgressFill = new View(this);
        miniProgressFill.setBackgroundColor(theme.accent);
        barWrap.addView(miniProgressFill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        miniPlayer.addView(barWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        miniPlayer.setOnTouchListener((v, event) -> {
            int h = Math.max(1, rootLayout.getHeight());
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    miniTouchStartY = event.getRawY();
                    miniDragging = false;
                    fullPlayerOverlay.animate().cancel();
                    fullPlayerCard.animate().cancel();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dy = miniTouchStartY - event.getRawY();
                    if (dy > touchSlop) {
                        miniDragging = true;
                        if (fullPlayerOverlay.getVisibility() != View.VISIBLE) {
                            fullPlayerOverlay.setVisibility(View.VISIBLE);
                        }
                        float ty = Math.max(0f, h - dy);
                        fullPlayerCard.setTranslationY(ty);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    float dy = miniTouchStartY - event.getRawY();
                    if (!miniDragging || Math.abs(dy) < touchSlop) {
                        fullPlayerCard.setTranslationY(0f);
                        openFullPlayer();
                    } else if (dy > dp(90)) {
                        isPlayerOpen = true;
                        fullPlayerOverlay.setVisibility(View.VISIBLE);
                        fullPlayerCard.animate().translationY(0f).setDuration(200).start();
                    } else if (fullPlayerOverlay.getVisibility() == View.VISIBLE) {
                        fullPlayerCard.animate().translationY(h).setDuration(180).withEndAction(() -> {
                            if (!isPlayerOpen) {
                                fullPlayerOverlay.setVisibility(View.GONE);
                                fullPlayerCard.setTranslationY(0f);
                            }
                        }).start();
                    }
                    miniDragging = false;
                    return true;
                }
                default:
                    return false;
            }
        });
    }

    private void buildFullPlayer() {
        fullPlayerOverlay = new FrameLayout(this);
        fullPlayerOverlay.setBackgroundColor(theme.bg);
        fullPlayerOverlay.setVisibility(View.GONE);

        fullPlayerCard = new LinearLayout(this);
        fullPlayerCard.setOrientation(LinearLayout.VERTICAL);
        fullPlayerCard.setGravity(Gravity.CENTER_HORIZONTAL);
        fullPlayerOverlay.addView(fullPlayerCard, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        IconView closeBtn = new IconView(this, IconView.TYPE_CLOSE, theme.text);
        closeBtn.setBackground(roundBg(theme.surface, 22, theme.border, 1));
        closeBtn.setPadding(dp(11), dp(11), dp(11), dp(11));
        closeBtn.setOnClickListener(v -> closeFullPlayer());
        addPressBounce(closeBtn);
        topBar.addView(closeBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        IconView addToPlBtn = new IconView(this, IconView.TYPE_PLAYLIST_ADD, theme.textDim);
        addToPlBtn.setBackground(roundBg(theme.surface, 22, theme.border, 1));
        addToPlBtn.setPadding(dp(11), dp(11), dp(11), dp(11));
        addToPlBtn.setOnClickListener(v -> {
            if (currentQueueIndex >= 0 && currentQueueIndex < queue.size()) {
                showAddToPlaylistModal(queue.get(currentQueueIndex));
            }
        });
        addPressBounce(addToPlBtn);
        LinearLayout.LayoutParams plBtnLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        plBtnLp.rightMargin = dp(8);
        topBar.addView(addToPlBtn, plBtnLp);

        fullFavBtn = new IconView(this, IconView.TYPE_HEART, theme.textDim);
        fullFavBtn.setBackground(roundBg(theme.surface, 22, theme.border, 1));
        fullFavBtn.setPadding(dp(11), dp(11), dp(11), dp(11));
        fullFavBtn.setOnClickListener(v -> toggleCurrentFavorite());
        addPressBounce(fullFavBtn);
        topBar.addView(fullFavBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));

        fullPlayerCard.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        fullPlayerTopSpacer = new View(this);
        fullPlayerCard.addView(fullPlayerTopSpacer, new LinearLayout.LayoutParams(1, 0, 0.55f));

        fullArt = new ImageView(this);
        fullArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        fullArt.setBackground(roundBg(theme.surfaceAlt, 24, theme.border, 1));
        fullArt.setClipToOutline(true);
        fullPlayerCard.addView(fullArt, new LinearLayout.LayoutParams(dp(260), dp(260)));

        fullTitle = new TextView(this);
        fullTitle.setTextColor(theme.text);
        fullTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        fullTitle.setTypeface(null, Typeface.BOLD);
        fullTitle.setGravity(Gravity.CENTER);
        fullTitle.setSingleLine(true);
        fullTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = dp(24);
        fullPlayerCard.addView(fullTitle, tLp);

        fullArtist = new TextView(this);
        fullArtist.setTextColor(theme.textDim);
        fullArtist.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        fullArtist.setGravity(Gravity.CENTER);
        fullArtist.setSingleLine(true);
        fullArtist.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.topMargin = dp(6);
        fullPlayerCard.addView(fullArtist, aLp);

        fullSeekBar = new SeekBar(this);
        fullSeekBar.setPadding(dp(10), dp(12), dp(10), dp(12));
        fullSeekBar.setThumb(null);
        fullSeekBar.setSplitTrack(false);
        fullSeekBar.setMax(1);
        fullSeekBar.setProgressDrawable(new ThickProgressDrawable(theme.surfaceAlt, theme.accent));
        LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        skLp.topMargin = dp(22);
        fullSeekBar.setOnTouchListener((v, ev) -> {
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN
                    || ev.getActionMasked() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (ev.getActionMasked() == MotionEvent.ACTION_UP
                    || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
        fullPlayerCard.addView(fullSeekBar, skLp);
        fullSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    fullElapsed.setText(formatDuration(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                isSeeking = true;
                seekBar.getParent().requestDisallowInterceptTouchEvent(true);
                if (seekBar.getProgressDrawable() instanceof ThickProgressDrawable) {
                    ((ThickProgressDrawable) seekBar.getProgressDrawable()).animateExpanded(true);
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                isSeeking = false;
                seekBar.getParent().requestDisallowInterceptTouchEvent(false);
                if (seekBar.getProgressDrawable() instanceof ThickProgressDrawable) {
                    ((ThickProgressDrawable) seekBar.getProgressDrawable()).animateExpanded(false);
                }
                requestSeek(seekBar.getProgress());
            }
        });

        LinearLayout timesRow = new LinearLayout(this);
        timesRow.setOrientation(LinearLayout.HORIZONTAL);
        fullElapsed = new TextView(this);
        fullElapsed.setTextColor(theme.textDim);
        fullElapsed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        fullElapsed.setText("0:00");
        timesRow.addView(fullElapsed, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fullTotal = new TextView(this);
        fullTotal.setTextColor(theme.textDim);
        fullTotal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        fullTotal.setGravity(Gravity.END);
        fullTotal.setText("0:00");
        timesRow.addView(fullTotal, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fullPlayerCard.addView(timesRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        fullControlsRow = new LinearLayout(this);
        fullControlsRow.setOrientation(LinearLayout.HORIZONTAL);
        fullControlsRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.topMargin = dp(22);

        IconView prev = new IconView(this, IconView.TYPE_PREV, theme.text);
        prev.setBackground(roundBg(theme.surfaceAlt, 20, theme.border, 1));
        prev.setPadding(dp(16), dp(16), dp(16), dp(16));
        prev.setOnClickListener(v -> playPrevious());
        addPressBounce(prev);
        fullControlsRow.addView(prev, new LinearLayout.LayoutParams(dp(60), dp(60)));

        FrameLayout playWrap = new FrameLayout(this);
        playWrap.setBackground(roundBg(theme.accent, 26, 0, 0));
        playWrap.setElevation(dp(6));
        fullPlayBtn = new IconView(this, IconView.TYPE_PLAY, theme.accentText);
        playWrap.addView(fullPlayBtn, new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER));
        playWrap.setOnClickListener(v -> togglePlayPause());
        addPressBounce(playWrap);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(84), dp(72));
        pLp.setMargins(dp(20), 0, dp(20), 0);
        fullControlsRow.addView(playWrap, pLp);

        IconView next = new IconView(this, IconView.TYPE_NEXT, theme.text);
        next.setBackground(roundBg(theme.surfaceAlt, 20, theme.border, 1));
        next.setPadding(dp(16), dp(16), dp(16), dp(16));
        next.setOnClickListener(v -> playNext());
        addPressBounce(next);
        fullControlsRow.addView(next, new LinearLayout.LayoutParams(dp(60), dp(60)));

        fullPlayerCard.addView(fullControlsRow, cLp);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(16);

        fullRepeatBtn = new IconView(this, IconView.TYPE_REPEAT, theme.textDim);
        fullRepeatBtn.setPadding(dp(14), dp(14), dp(14), dp(14));
        fullRepeatBtn.setOnClickListener(v -> toggleRepeatOne());
        addPressBounce(fullRepeatBtn);
        LinearLayout.LayoutParams repLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        repLp.setMargins(dp(10), 0, dp(10), 0);
        modeRow.addView(fullRepeatBtn, repLp);

        fullShuffleQueueBtn = new IconView(this, IconView.TYPE_SHUFFLE, theme.textDim);
        fullShuffleQueueBtn.setPadding(dp(14), dp(14), dp(14), dp(14));
        fullShuffleQueueBtn.setOnClickListener(v -> toggleShuffleQueue());
        addPressBounce(fullShuffleQueueBtn);
        LinearLayout.LayoutParams shqLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        shqLp.setMargins(dp(10), 0, dp(10), 0);
        modeRow.addView(fullShuffleQueueBtn, shqLp);

        fullPlayerCard.addView(modeRow, mLp);
        updateRepeatButtonUi();
        updateShuffleButtonUi();

        fullPlayerMidSpacer = new View(this);
        fullPlayerCard.addView(fullPlayerMidSpacer, new LinearLayout.LayoutParams(1, 0, 0.30f));

        fullQueueBtn = new LinearLayout(this);
        fullQueueBtn.setOrientation(LinearLayout.HORIZONTAL);
        fullQueueBtn.setGravity(Gravity.CENTER);
        fullQueueBtn.setBackground(roundBg(theme.surface, 20, theme.border, 1));
        fullQueueBtn.setPadding(dp(20), dp(10), dp(20), dp(10));
        IconView qIcon = new IconView(this, IconView.TYPE_QUEUE, theme.text);
        fullQueueBtn.addView(qIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView qText = new TextView(this);
        qText.setText("Fila");
        qText.setTextColor(theme.text);
        qText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        qText.setTypeface(null, Typeface.BOLD);
        qText.setPadding(dp(8), 0, 0, 0);
        fullQueueBtn.addView(qText);
        fullQueueBtn.setOnClickListener(v -> openQueue());
        addPressBounce(fullQueueBtn);
        LinearLayout.LayoutParams qbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qbLp.bottomMargin = dp(6);
        fullPlayerCard.addView(fullQueueBtn, qbLp);

        fullPlayerBottomSpacer = new View(this);
        fullPlayerCard.addView(fullPlayerBottomSpacer, new LinearLayout.LayoutParams(1, 0, 0.2f));

        fileInfoContainer = new LinearLayout(this);
        fileInfoContainer.setOrientation(LinearLayout.HORIZONTAL);
        fileInfoContainer.setGravity(Gravity.CENTER);
        fileInfoContainer.setVisibility(showFileInfo ? View.VISIBLE : View.GONE);
        pillCodec = createInfoLabel(theme.accentBlue);
        pillContainer = createInfoLabel(theme.accentPurple);
        pillBitrate = createInfoLabel(theme.accentGreen);
        pillSize = createInfoLabel(theme.accentOrange);

        fileInfoContainer.addView(pillCodec, infoLabelParams());
        fileInfoContainer.addView(pillContainer, infoLabelParams());
        fileInfoContainer.addView(pillBitrate, infoLabelParams());
        fileInfoContainer.addView(pillSize, infoLabelParams());

        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        infoLp.gravity = Gravity.CENTER_HORIZONTAL;
        infoLp.bottomMargin = dp(8);
        fullPlayerCard.addView(fileInfoContainer, infoLp);

        applyFullPlayerFileInfoLayout();

        fullPlayerOverlay.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    playerTouchStartY = event.getRawY();
                    playerDragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dy = event.getRawY() - playerTouchStartY;
                    if (dy > touchSlop) {
                        playerDragging = true;
                        fullPlayerCard.setTranslationY(dy);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    float finalDy = event.getRawY() - playerTouchStartY;
                    if (playerDragging && finalDy > dp(120)) {
                        closeFullPlayer();
                    } else {
                        fullPlayerCard.animate().translationY(0f).setDuration(180).start();
                    }
                    playerDragging = false;
                    return true;
                }
                default:
                    return false;
            }
        });
    }

    private void applyFullPlayerFileInfoLayout() {
        if (fullPlayerCard == null) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int artSize;
        if (showFileInfo) {
            int maxSafe = Math.max(dp(120), screenH - dp(505));
            artSize = Math.min(Math.min(Math.min(screenW - dp(56), screenH / 3), dp(340)), maxSafe);
        } else {
            int maxSafe = Math.max(dp(136), screenH - dp(470));
            artSize = Math.min(Math.min(Math.min(screenW - dp(44), Math.round(screenH * 0.37f)), dp(376)), maxSafe);
        }
        if (fullArt != null && fullArt.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams artLp = (LinearLayout.LayoutParams) fullArt.getLayoutParams();
            artLp.width = artSize;
            artLp.height = artSize;
            fullArt.setLayoutParams(artLp);
        }
        if (fullPlayerTopSpacer != null && fullPlayerTopSpacer.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fullPlayerTopSpacer.getLayoutParams();
            lp.weight = showFileInfo ? 0.4f : 0.55f;
            fullPlayerTopSpacer.setLayoutParams(lp);
        }
        if (fullTitle != null && fullTitle.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fullTitle.getLayoutParams();
            lp.topMargin = showFileInfo ? dp(22) : dp(24);
            fullTitle.setLayoutParams(lp);
        }
        if (fullSeekBar != null && fullSeekBar.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fullSeekBar.getLayoutParams();
            lp.topMargin = showFileInfo ? dp(18) : dp(22);
            fullSeekBar.setLayoutParams(lp);
        }
        if (fullControlsRow != null && fullControlsRow.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fullControlsRow.getLayoutParams();
            lp.topMargin = showFileInfo ? dp(20) : dp(22);
            fullControlsRow.setLayoutParams(lp);
        }
        if (fullPlayerMidSpacer != null && fullPlayerMidSpacer.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fullPlayerMidSpacer.getLayoutParams();
            lp.weight = showFileInfo ? 0.35f : 0.30f;
            fullPlayerMidSpacer.setLayoutParams(lp);
        }
        if (fullQueueBtn != null && fullQueueBtn.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) fullQueueBtn.getLayoutParams();
            lp.bottomMargin = showFileInfo ? dp(12) : dp(6);
            fullQueueBtn.setLayoutParams(lp);
        }
        if (fullPlayerBottomSpacer != null) {
            fullPlayerBottomSpacer.setVisibility(showFileInfo ? View.VISIBLE : View.GONE);
        }
        if (fileInfoContainer != null) {
            fileInfoContainer.setVisibility(showFileInfo ? View.VISIBLE : View.GONE);
        }
    }

    private LinearLayout.LayoutParams infoLabelParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), 0, dp(4), 0);
        return lp;
    }

    private TextView createInfoLabel(int accentColor) {
        TextView tv = new TextView(this);
        tv.setTextColor(theme.accentText);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(10), dp(4), dp(10), dp(4));
        tv.setBackground(roundBg(accentColor, 10, 0, 0));
        tv.setText("-");
        return tv;
    }

    private void buildQueueOverlay() {
        queueOverlay = new FrameLayout(this);
        queueOverlay.setBackgroundColor(theme.bg);
        queueOverlay.setVisibility(View.GONE);

        LinearLayout qCol = new LinearLayout(this);
        qCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout qHeader = new LinearLayout(this);
        qHeader.setOrientation(LinearLayout.HORIZONTAL);
        qHeader.setGravity(Gravity.CENTER_VERTICAL);
        qHeader.setPadding(dp(12), dp(10), dp(16), dp(10));

        IconView qClose = new IconView(this, IconView.TYPE_CLOSE, theme.text);
        qClose.setPadding(dp(10), dp(10), dp(10), dp(10));
        qClose.setOnClickListener(v -> closeQueue());
        qHeader.addView(qClose, new LinearLayout.LayoutParams(dp(40), dp(40)));

        TextView qTitle = new TextView(this);
        qTitle.setText("Fila de reprodução");
        qTitle.setTextColor(theme.text);
        qTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        qTitle.setTypeface(null, Typeface.BOLD);
        qTitle.setPadding(dp(8), 0, 0, 0);
        qHeader.addView(qTitle);

        qCol.addView(qHeader);

        queueListView = new ListView(this);
        queueListView.setDivider(null);
        queueListView.setDividerHeight(0);
        queueListView.setAdapter(queueAdapter);
        queueListView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < queue.size()) {
                currentQueueIndex = position;
                playCurrentSong();
                queueAdapter.notifyDataSetChanged();
            }
        });
        qCol.addView(queueListView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        queueOverlay.addView(qCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void openFullPlayer() {
        isPlayerOpen = true;
        int h = Math.max(1, rootLayout.getHeight());
        fullPlayerOverlay.setVisibility(View.VISIBLE);
        fullPlayerOverlay.setAlpha(0f);
        fullPlayerCard.setTranslationY(h * 0.25f);
        fullPlayerOverlay.animate().alpha(1f).setDuration(200).start();
        fullPlayerCard.animate().translationY(0f).setDuration(240).start();
    }

    private void closeFullPlayer() {
        isPlayerOpen = false;
        int h = Math.max(1, rootLayout.getHeight());
        fullPlayerOverlay.animate().alpha(0f).setDuration(170).start();
        fullPlayerCard.animate().translationY(h * 0.3f).setDuration(190).withEndAction(() -> {
            if (!isPlayerOpen) {
                fullPlayerOverlay.setVisibility(View.GONE);
                fullPlayerOverlay.setAlpha(1f);
                fullPlayerCard.setTranslationY(0f);
            }
        }).start();
    }

    private void openQueue() {
        isQueueOpen = true;
        if (queueAdapter != null) {
            queueAdapter.notifyDataSetChanged();
        }
        queueOverlay.setVisibility(View.VISIBLE);
        queueOverlay.setAlpha(0f);
        queueOverlay.setTranslationY(dp(36));
        queueOverlay.animate().alpha(1f).translationY(0f).setDuration(200).start();
    }

    private void closeQueue() {
        isQueueOpen = false;
        queueOverlay.animate().alpha(0f).translationY(dp(36)).setDuration(170).withEndAction(() -> {
            if (!isQueueOpen) {
                queueOverlay.setVisibility(View.GONE);
                queueOverlay.setAlpha(1f);
                queueOverlay.setTranslationY(0f);
            }
        }).start();
    }

    private void checkPermissionsAndLoad() {
        List<String> needed = new ArrayList<>();
        String audioPerm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(audioPerm) != PackageManager.PERMISSION_GRANTED) {
            needed.add(audioPerm);
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (needed.isEmpty()) {
            loadSongs();
        } else {
            if (checkSelfPermission(audioPerm) == PackageManager.PERMISSION_GRANTED) {
                loadSongs();
            }
            requestPermissions(needed.toArray(new String[0]), REQ_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_PERMISSION) {
            String audioPerm = Build.VERSION.SDK_INT >= 33
                    ? Manifest.permission.READ_MEDIA_AUDIO
                    : Manifest.permission.READ_EXTERNAL_STORAGE;
            if (checkSelfPermission(audioPerm) == PackageManager.PERMISSION_GRANTED) {
                loadSongs();
            } else {
                showToast("Permissão de áudio necessária para listar músicas");
            }
        }
    }

    private void loadSongs() {
        executor.execute(() -> {
            List<Song> loaded = new ArrayList<>();
            ContentResolver cr = getContentResolver();
            Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            String[] proj = {
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.ALBUM_ID,
                    MediaStore.Audio.Media.TRACK,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.MIME_TYPE,
                    MediaStore.Audio.Media.DATA
            };
            String sel = MediaStore.Audio.Media.IS_MUSIC + "!=0";
            try (Cursor c = cr.query(uri, proj, sel, null, MediaStore.Audio.Media.TITLE + " ASC")) {
                if (c != null) {
                    int idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                    int tCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                    int aCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                    int alCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM);
                    int aidCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);
                    int trCol = c.getColumnIndex(MediaStore.Audio.Media.TRACK);
                    int dCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                    int sCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE);
                    int mCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE);
                    int pCol = c.getColumnIndex(MediaStore.Audio.Media.DATA);
                    while (c.moveToNext()) {
                        long id = c.getLong(idCol);
                        Uri songUri = ContentUris.withAppendedId(uri, id);
                        String path = pCol >= 0 ? c.getString(pCol) : "";
                        int trackNum = trCol >= 0 ? c.getInt(trCol) : 0;
                        loaded.add(new Song(
                                id,
                                c.getString(tCol),
                                c.getString(aCol),
                                c.getString(alCol),
                                c.getLong(aidCol),
                                trackNum,
                                c.getLong(dCol),
                                c.getLong(sCol),
                                c.getString(mCol),
                                songUri,
                                path
                        ));
                    }
                }
            } catch (Exception ignored) {
            }

            handler.post(() -> {
                if (isDestroyedState) return;
                allSongs.clear();
                allSongs.addAll(loaded);
                rebuildAlbums();
                resolveAllPlaylistRawEntries();
                refreshNavMenus();
                applyFilter();
                if (currentPage == PAGE_ALBUMS) {
                    applyAlbumsFilter();
                } else if (currentPage == PAGE_ALBUM_DETAIL) {
                    Album active = getActiveAlbum();
                    if (active != null) {
                        bindAlbumDetail(active, false);
                    } else {
                        switchPage(PAGE_ALBUMS, false);
                    }
                }
            });
        });
    }

    private boolean requestAudioFocus() {
        PlaybackService.appCtx = getApplicationContext();
        PlaybackService.sharedAudioManager = audioManager;
        boolean granted = PlaybackService.bgRequestFocus();
        audioFocusRequest = PlaybackService.sharedFocusRequest;
        hasAudioFocus = granted;
        return granted;
    }

    private void abandonAudioFocus() {
        PlaybackService.bgAbandonFocus();
        hasAudioFocus = false;
    }

    private interface EngineListener {
        void onPrepared(int generation, int durationMs);
        void onSeekComplete(int generation, int positionMs);
        void onCompleted(int generation);
        void onError(int generation, String message);
    }

    private static class NativeAudioEngine {
        private final Context appContext;
        private final Uri uri;
        private final long fallbackDurationMs;
        private final int generation;
        private final Handler mainHandler;
        private final EngineListener listener;

        private final AtomicBoolean released = new AtomicBoolean(false);
        private final AtomicBoolean paused = new AtomicBoolean(true);
        private final AtomicBoolean prepared = new AtomicBoolean(false);
        private final AtomicLong pendingSeekUs = new AtomicLong(-1L);
        private final AtomicLong positionUs = new AtomicLong(0L);
        private final AtomicLong durationUs = new AtomicLong(0L);
        private volatile float volume = 1.0f;
        private volatile boolean preciseSeekMode;

        private final Object stateLock = new Object();
        private final Object trackLock = new Object();
        private AudioTrack audioTrack;
        private PowerManager.WakeLock wakeLock;
        private Thread workerThread;

        private volatile int outChannels = 2;
        private volatile int outSampleRate = 44100;

        NativeAudioEngine(Context context, Uri uri, long fallbackDurationMs, int generation,
                          boolean preciseSeekMode, Handler mainHandler, EngineListener listener) {
            this.appContext = context.getApplicationContext();
            this.uri = uri;
            this.fallbackDurationMs = Math.max(0L, fallbackDurationMs);
            this.generation = generation;
            this.preciseSeekMode = preciseSeekMode;
            this.mainHandler = mainHandler;
            this.listener = listener;
            this.durationUs.set(this.fallbackDurationMs * 1000L);
        }

        void start() {
            workerThread = new Thread(this::runLoop, "NativeAudioEngine-" + generation);
            workerThread.setPriority(Thread.MAX_PRIORITY - 1);
            workerThread.start();
        }

        boolean isPrepared() {
            return prepared.get() && !released.get();
        }

        boolean isPlaying() {
            return prepared.get() && !paused.get() && !released.get();
        }

        int getDurationMs() {
            return (int) Math.max(0L, durationUs.get() / 1000L);
        }

        int getCurrentPositionMs() {
            long pending = pendingSeekUs.get();
            if (pending >= 0L) {
                return (int) (pending / 1000L);
            }
            return (int) Math.max(0L, positionUs.get() / 1000L);
        }

        void setPreciseSeek(boolean enabled) {
            this.preciseSeekMode = enabled;
        }

        void setVolume(float vol) {
            float clamped = Math.max(0f, Math.min(1f, vol));
            this.volume = clamped;
            synchronized (trackLock) {
                if (audioTrack != null) {
                    try {
                        audioTrack.setVolume(clamped);
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        void play() {
            if (released.get()) return;
            paused.set(false);
            synchronized (trackLock) {
                if (audioTrack != null) {
                    try {
                        audioTrack.setVolume(volume);
                        if (audioTrack.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                            audioTrack.play();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            wakeWorker();
        }

        void pause() {
            paused.set(true);
            synchronized (trackLock) {
                if (audioTrack != null) {
                    try {
                        if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                            audioTrack.pause();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            wakeWorker();
        }

        void seekTo(int targetMs) {
            if (released.get()) return;
            long dur = Math.max(0L, durationUs.get());
            long targetUs = Math.max(0L, targetMs * 1000L);
            if (dur > 250_000L && targetUs > dur - 250_000L) {
                targetUs = dur - 250_000L;
            }
            pendingSeekUs.set(targetUs);
            positionUs.set(targetUs);
            synchronized (trackLock) {
                if (audioTrack != null) {
                    try {
                        audioTrack.pause();
                        audioTrack.flush();
                    } catch (Exception ignored) {
                    }
                }
            }
            wakeWorker();
        }

        void release() {
            if (!released.compareAndSet(false, true)) return;
            paused.set(true);
            prepared.set(false);
            wakeWorker();
            if (workerThread != null) {
                workerThread.interrupt();
            }
        }

        private void wakeWorker() {
            synchronized (stateLock) {
                stateLock.notifyAll();
            }
        }

        private void acquireWakeLock() {
            try {
                if (wakeLock == null) {
                    PowerManager pm = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
                    if (pm != null) {
                        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Músicas:AudioEngine");
                        wakeLock.setReferenceCounted(false);
                    }
                }
                if (wakeLock != null && !wakeLock.isHeld()) {
                    wakeLock.acquire(60 * 60 * 1000L);
                }
            } catch (Exception ignored) {
            }
        }

        private void releaseWakeLock() {
            try {
                if (wakeLock != null && wakeLock.isHeld()) {
                    wakeLock.release();
                }
            } catch (Exception ignored) {
            }
        }

        private AudioTrack createTrack(int sampleRate, int channels) {
            int safeRate = Math.max(8000, Math.min(192000, sampleRate));
            int outCh = channels <= 1 ? 1 : 2;
            int mask = outCh == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO;
            int minBuf = AudioTrack.getMinBufferSize(safeRate, mask, AudioFormat.ENCODING_PCM_16BIT);
            if (minBuf <= 0) {
                minBuf = safeRate * outCh * 2 / 5;
            }
            int bufSize = Math.max(minBuf * 2, safeRate * outCh * 2 / 6);
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(safeRate)
                            .setChannelMask(mask)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build())
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            track.setVolume(volume);
            this.outChannels = outCh;
            this.outSampleRate = safeRate;
            return track;
        }

        private void swapTrack(int sampleRate, int channels) {
            synchronized (trackLock) {
                if (audioTrack != null) {
                    try {
                        audioTrack.pause();
                        audioTrack.flush();
                        audioTrack.release();
                    } catch (Exception ignored) {
                    }
                    audioTrack = null;
                }
                audioTrack = createTrack(sampleRate, channels);
                if (!paused.get() && !released.get()) {
                    try {
                        audioTrack.play();
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        private void pauseTrackSafe() {
            synchronized (trackLock) {
                if (audioTrack != null) {
                    try {
                        if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                            audioTrack.pause();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        private void playTrackSafe() {
            synchronized (trackLock) {
                if (audioTrack != null && !paused.get() && !released.get()) {
                    try {
                        audioTrack.setVolume(volume);
                        if (audioTrack.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                            audioTrack.play();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        private int convertToPcm16StereoOrMono(ByteBuffer src, int sizeBytes, int srcChannels, int srcEncoding, byte[] dst) {
            int outCh = srcChannels <= 1 ? 1 : 2;
            if (srcEncoding == AudioFormat.ENCODING_PCM_16BIT && srcChannels <= 2) {
                int toCopy = Math.min(sizeBytes, dst.length);
                src.get(dst, 0, toCopy);
                return toCopy;
            }
            if (srcEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                src.order(ByteOrder.LITTLE_ENDIAN);
                int totalSamples = sizeBytes / 4;
                int frames = totalSamples / Math.max(1, srcChannels);
                int outIdx = 0;
                for (int f = 0; f < frames && outIdx + outCh * 2 <= dst.length; f++) {
                    int base = src.position() + f * srcChannels * 4;
                    if (outCh == 1) {
                        float v = src.getFloat(base);
                        short s = (short) Math.max(-32768, Math.min(32767, Math.round(v * 32767f)));
                        dst[outIdx++] = (byte) (s & 0xFF);
                        dst[outIdx++] = (byte) ((s >> 8) & 0xFF);
                    } else {
                        float l = src.getFloat(base);
                        float r = srcChannels > 1 ? src.getFloat(base + 4) : l;
                        if (srcChannels > 2) {
                            float sumL = l;
                            float sumR = r;
                            int count = 1;
                            for (int c = 2; c < srcChannels; c++) {
                                float extra = src.getFloat(base + c * 4);
                                sumL += extra * 0.5f;
                                sumR += extra * 0.5f;
                                count++;
                            }
                            l = sumL / Math.max(1f, count * 0.65f);
                            r = sumR / Math.max(1f, count * 0.65f);
                        }
                        short sl = (short) Math.max(-32768, Math.min(32767, Math.round(l * 32767f)));
                        short sr = (short) Math.max(-32768, Math.min(32767, Math.round(r * 32767f)));
                        dst[outIdx++] = (byte) (sl & 0xFF);
                        dst[outIdx++] = (byte) ((sl >> 8) & 0xFF);
                        dst[outIdx++] = (byte) (sr & 0xFF);
                        dst[outIdx++] = (byte) ((sr >> 8) & 0xFF);
                    }
                }
                return outIdx;
            }
            if (srcEncoding == AudioFormat.ENCODING_PCM_8BIT) {
                int frames = sizeBytes / Math.max(1, srcChannels);
                int outIdx = 0;
                int start = src.position();
                for (int f = 0; f < frames && outIdx + outCh * 2 <= dst.length; f++) {
                    int b0 = (src.get(start + f * srcChannels) & 0xFF) - 128;
                    short sl = (short) (b0 << 8);
                    dst[outIdx++] = (byte) (sl & 0xFF);
                    dst[outIdx++] = (byte) ((sl >> 8) & 0xFF);
                    if (outCh == 2) {
                        int b1 = srcChannels > 1 ? (src.get(start + f * srcChannels + 1) & 0xFF) - 128 : b0;
                        short sr = (short) (b1 << 8);
                        dst[outIdx++] = (byte) (sr & 0xFF);
                        dst[outIdx++] = (byte) ((sr >> 8) & 0xFF);
                    }
                }
                return outIdx;
            }
            src.order(ByteOrder.LITTLE_ENDIAN);
            int frames = (sizeBytes / 2) / Math.max(1, srcChannels);
            int start = src.position();
            int outIdx = 0;
            for (int f = 0; f < frames && outIdx + outCh * 2 <= dst.length; f++) {
                short sl = src.getShort(start + f * srcChannels * 2);
                short sr = srcChannels > 1 ? src.getShort(start + (f * srcChannels + 1) * 2) : sl;
                dst[outIdx++] = (byte) (sl & 0xFF);
                dst[outIdx++] = (byte) ((sl >> 8) & 0xFF);
                if (outCh == 2) {
                    dst[outIdx++] = (byte) (sr & 0xFF);
                    dst[outIdx++] = (byte) ((sr >> 8) & 0xFF);
                }
            }
            return outIdx;
        }

        private int writeChunked(byte[] pcm, int length) {
            int offset = 0;
            int totalWritten = 0;
            int stallCount = 0;
            while (offset < length && !released.get() && !paused.get() && pendingSeekUs.get() < 0L) {
                int chunk = Math.min(4096, length - offset);
                int written;
                synchronized (trackLock) {
                    if (audioTrack == null || paused.get() || released.get()) {
                        break;
                    }
                    if (audioTrack.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                        try {
                            audioTrack.play();
                        } catch (Exception ignored) {
                            break;
                        }
                    }
                    written = audioTrack.write(pcm, offset, chunk, AudioTrack.WRITE_NON_BLOCKING);
                }
                if (written > 0) {
                    offset += written;
                    totalWritten += written;
                    stallCount = 0;
                } else if (written == 0) {
                    stallCount++;
                    if (stallCount > 250) {
                        break;
                    }
                    try {
                        Thread.sleep(4);
                    } catch (InterruptedException e) {
                        break;
                    }
                } else {
                    break;
                }
            }
            return totalWritten;
        }

        private void runLoop() {
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            } catch (Exception ignored) {
            }

            MediaExtractor extractor = null;
            MediaCodec codec = null;
            boolean codecStarted = false;

            try {
                extractor = new MediaExtractor();
                extractor.setDataSource(appContext, uri, null);

                int audioTrackIndex = -1;
                MediaFormat trackFormat = null;
                String mime = null;
                for (int i = 0; i < extractor.getTrackCount(); i++) {
                    MediaFormat f = extractor.getTrackFormat(i);
                    String m = f.getString(MediaFormat.KEY_MIME);
                    if (m != null && m.startsWith("audio/")) {
                        audioTrackIndex = i;
                        trackFormat = f;
                        mime = m;
                        break;
                    }
                }
                if (audioTrackIndex < 0 || trackFormat == null || mime == null) {
                    postError("Formato de áudio não encontrado");
                    return;
                }
                if (released.get()) return;

                extractor.selectTrack(audioTrackIndex);
                int srcSampleRate = trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                        ? trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
                int srcChannels = trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                        ? trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
                int srcPcmEncoding = trackFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ? trackFormat.getInteger(MediaFormat.KEY_PCM_ENCODING) : AudioFormat.ENCODING_PCM_16BIT;
                if (trackFormat.containsKey(MediaFormat.KEY_DURATION)) {
                    long dUs = trackFormat.getLong(MediaFormat.KEY_DURATION);
                    if (dUs > 0L) {
                        durationUs.set(dUs);
                    }
                }

                boolean isRawPcm = "audio/raw".equalsIgnoreCase(mime);
                if (!isRawPcm) {
                    codec = MediaCodec.createDecoderByType(mime);
                    codec.configure(trackFormat, null, null, 0);
                    codec.start();
                    codecStarted = true;
                    MediaFormat outFmt = codec.getOutputFormat();
                    if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    }
                    if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    }
                    if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        srcPcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING);
                    }
                }

                if (released.get()) return;
                swapTrack(srcSampleRate, srcChannels);
                prepared.set(true);
                final int preparedDur = getDurationMs();
                mainHandler.post(() -> listener.onPrepared(generation, preparedDur));

                MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
                byte[] pcmBuf = new byte[65536];
                ByteBuffer rawBuf = isRawPcm ? ByteBuffer.allocate(16384) : null;

                boolean inputEOS = false;
                boolean outputEOS = false;
                boolean completionSent = false;
                boolean anchorSet = false;
                long seekAnchorUs = 0L;
                long framesSinceAnchor = 0L;
                long skipUntilUs = -1L;
                int skippedBuffers = 0;

                while (!released.get()) {
                    long seekUs = pendingSeekUs.getAndSet(-1L);
                    if (seekUs >= 0L) {
                        synchronized (trackLock) {
                            if (audioTrack != null) {
                                try {
                                    audioTrack.pause();
                                    audioTrack.flush();
                                } catch (Exception ignored) {
                                }
                            }
                        }
                        if (codec != null) {
                            try {
                                codec.flush();
                            } catch (Exception ignored) {
                            }
                        }
                        try {
                            extractor.seekTo(seekUs, isRawPcm
                                    ? MediaExtractor.SEEK_TO_CLOSEST_SYNC
                                    : MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
                        } catch (Exception ignored) {
                        }
                        inputEOS = false;
                        outputEOS = false;
                        completionSent = false;
                        anchorSet = false;
                        seekAnchorUs = seekUs;
                        framesSinceAnchor = 0L;
                        skipUntilUs = (!isRawPcm && preciseSeekMode) ? seekUs : -1L;
                        skippedBuffers = 0;
                        positionUs.set(seekUs);
                        if (!paused.get()) {
                            playTrackSafe();
                        }
                        final int finalSeekMs = (int) (seekUs / 1000L);
                        mainHandler.post(() -> listener.onSeekComplete(generation, finalSeekMs));
                        continue;
                    }

                    if (paused.get() || outputEOS) {
                        releaseWakeLock();
                        pauseTrackSafe();
                        if (outputEOS && !completionSent) {
                            completionSent = true;
                            mainHandler.post(() -> listener.onCompleted(generation));
                        }
                        synchronized (stateLock) {
                            if (!released.get() && pendingSeekUs.get() < 0L && (paused.get() || outputEOS)) {
                                try {
                                    stateLock.wait(100);
                                } catch (InterruptedException ignored) {
                                }
                            }
                        }
                        continue;
                    }

                    acquireWakeLock();

                    if (isRawPcm) {
                        rawBuf.clear();
                        int sampleSize = extractor.readSampleData(rawBuf, 0);
                        if (sampleSize < 0) {
                            outputEOS = true;
                            continue;
                        }
                        long pts = Math.max(0L, extractor.getSampleTime());
                        extractor.advance();
                        rawBuf.position(0);
                        rawBuf.limit(sampleSize);
                        if (sampleSize * 2 > pcmBuf.length) {
                            pcmBuf = new byte[sampleSize * 2];
                        }
                        int outBytes = convertToPcm16StereoOrMono(rawBuf, sampleSize, srcChannels, srcPcmEncoding, pcmBuf);
                        if (outBytes > 0) {
                            if (!anchorSet) {
                                seekAnchorUs = pts;
                                framesSinceAnchor = 0L;
                                anchorSet = true;
                            }
                            int written = writeChunked(pcmBuf, outBytes);
                            if (written > 0) {
                                framesSinceAnchor += written / (2L * Math.max(1, outChannels));
                                long computedUs = seekAnchorUs + (framesSinceAnchor * 1_000_000L) / Math.max(1, outSampleRate);
                                long maxUs = durationUs.get();
                                positionUs.set(maxUs > 0L ? Math.min(computedUs, maxUs) : computedUs);
                            }
                        }
                        continue;
                    }

                    if (!inputEOS) {
                        int inIdx = codec.dequeueInputBuffer(10_000);
                        if (inIdx >= 0) {
                            ByteBuffer inBuf = codec.getInputBuffer(inIdx);
                            if (inBuf != null) {
                                inBuf.clear();
                                int sampleSize = extractor.readSampleData(inBuf, 0);
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                    inputEOS = true;
                                } else {
                                    long pts = Math.max(0L, extractor.getSampleTime());
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0);
                                    extractor.advance();
                                }
                            }
                        }
                    }

                    int outIdx = codec.dequeueOutputBuffer(info, 10_000);
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        MediaFormat outFmt = codec.getOutputFormat();
                        int newRate = outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                                ? outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) : srcSampleRate;
                        int newCh = outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                                ? outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : srcChannels;
                        int newEnc = outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                                ? outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING) : srcPcmEncoding;
                        if (newRate != srcSampleRate || newCh != srcChannels) {
                            swapTrack(newRate, newCh);
                        }
                        srcSampleRate = newRate;
                        srcChannels = newCh;
                        srcPcmEncoding = newEnc;
                    } else if (outIdx >= 0) {
                        ByteBuffer outBuf = codec.getOutputBuffer(outIdx);
                        boolean eosFlag = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                        boolean skipped = false;
                        if (outBuf != null && info.size > 0 && skipUntilUs >= 0L
                                && info.presentationTimeUs < skipUntilUs && skippedBuffers < 180) {
                            skippedBuffers++;
                            skipped = true;
                        }
                        if (!skipped && outBuf != null && info.size > 0) {
                            skipUntilUs = -1L;
                            outBuf.position(info.offset);
                            outBuf.limit(info.offset + info.size);
                            int needed = Math.max(info.size, info.size * 2);
                            if (needed > pcmBuf.length) {
                                pcmBuf = new byte[needed];
                            }
                            int outBytes = convertToPcm16StereoOrMono(outBuf, info.size, srcChannels, srcPcmEncoding, pcmBuf);
                            if (outBytes > 0) {
                                if (!anchorSet) {
                                    seekAnchorUs = Math.max(0L, info.presentationTimeUs);
                                    framesSinceAnchor = 0L;
                                    anchorSet = true;
                                }
                                int written = writeChunked(pcmBuf, outBytes);
                                if (written > 0) {
                                    framesSinceAnchor += written / (2L * Math.max(1, outChannels));
                                    long computedUs = seekAnchorUs + (framesSinceAnchor * 1_000_000L) / Math.max(1, outSampleRate);
                                    long maxUs = durationUs.get();
                                    positionUs.set(maxUs > 0L ? Math.min(computedUs, maxUs) : computedUs);
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false);
                        if (eosFlag) {
                            outputEOS = true;
                        }
                    }
                }
            } catch (Exception e) {
                if (!released.get()) {
                    postError("Erro ao decodificar faixa de áudio");
                }
            } finally {
                prepared.set(false);
                releaseWakeLock();
                synchronized (trackLock) {
                    if (audioTrack != null) {
                        try {
                            audioTrack.pause();
                            audioTrack.flush();
                            audioTrack.release();
                        } catch (Exception ignored) {
                        }
                        audioTrack = null;
                    }
                }
                if (codec != null) {
                    if (codecStarted) {
                        try {
                            codec.stop();
                        } catch (Exception ignored) {
                        }
                    }
                    try {
                        codec.release();
                    } catch (Exception ignored) {
                    }
                }
                if (extractor != null) {
                    try {
                        extractor.release();
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        private void postError(String message) {
            mainHandler.post(() -> listener.onError(generation, message));
        }
    }

    private void setPlayerVolume(float vol) {
        if (audioEngine != null) {
            audioEngine.setVolume(vol);
        }
    }

    private void cancelPendingRetry() {
        if (pendingRetryRunnable != null) {
            handler.removeCallbacks(pendingRetryRunnable);
            pendingRetryRunnable = null;
        }
    }

    private void releaseMediaPlayer() {
        cancelPendingRetry();
        playbackGeneration++;
        isPrepared = false;
        if (audioEngine != null) {
            NativeAudioEngine old = audioEngine;
            audioEngine = null;
            old.release();
        }
    }

    private void startQueueFrom(List<Song> source, int index) {
        originalQueue.clear();
        originalQueue.addAll(source);
        queue.clear();
        queue.addAll(source);
        isShuffleOn = false;
        updateShuffleButtonUi();
        currentQueueIndex = index;
        playCurrentSong();
    }

    private void shuffleAndPlay() {
        shuffleAndPlaySongs(displayedSongs);
    }

    private void shuffleAndPlaySongs(List<Song> source) {
        if (source == null || source.isEmpty()) return;
        originalQueue.clear();
        originalQueue.addAll(source);
        queue.clear();
        queue.addAll(source);
        Collections.shuffle(queue);
        isShuffleOn = true;
        updateShuffleButtonUi();
        currentQueueIndex = 0;
        playCurrentSong();
    }

    private void syncPlaybackToUi() {
        if (songAdapter != null) {
            songAdapter.notifyDataSetChanged();
        }
        if (albumSongAdapter != null) {
            albumSongAdapter.notifyDataSetChanged();
        }
        if (currentQueueIndex < 0 || currentQueueIndex >= queue.size()) {
            miniPlayer.setVisibility(View.GONE);
            updateFavoriteIcon();
            return;
        }
        Song song = queue.get(currentQueueIndex);
        miniPlayer.setVisibility(View.VISIBLE);
        miniTitle.setText(song.title);
        miniArtist.setText(song.artist);
        fullTitle.setText(song.title);
        fullArtist.setText(song.artist);
        long dur = song.durationMs;
        int pos = 0;
        if (audioEngine != null && isPrepared) {
            dur = Math.max(dur, audioEngine.getDurationMs());
            pos = clampPosition(audioEngine.getCurrentPositionMs(), (int) dur);
        }
        fullSeekBar.setMax(Math.max(1, (int) dur));
        fullSeekBar.setProgress(pos);
        fullElapsed.setText(formatDuration(pos));
        fullTotal.setText(formatDuration(dur));
        loadArtInto(song, miniArt);
        loadArtInto(song, fullArt);
        updateFileInfoPills(song);
        updatePlayIcons();
        updateFavoriteIcon();
        updateRepeatButtonUi();
        updateShuffleButtonUi();
        applyCurrentPadding();
    }

    private void playCurrentSong() {
        cancelPendingRetry();
        playbackRetryCount = 0;
        lastKnownPlaybackPositionMs = 0;
        lastRetryStartMs = 0;
        startCurrentSongAt(0, false);
    }

    private void startCurrentSongAt(int startPositionMs, boolean isRetry) {
        if (currentQueueIndex < 0 || currentQueueIndex >= queue.size()) return;
        final Song song = queue.get(currentQueueIndex);
        releaseMediaPlayer();
        final int gen = playbackGeneration;
        resumeOnFocusGain = false;
        lastRetryStartMs = Math.max(0, startPositionMs);
        lastKnownPlaybackPositionMs = Math.max(0, startPositionMs);
        PlaybackService.syncFromActivity(this);

        audioEngine = new NativeAudioEngine(
                this,
                song.uri,
                song.durationMs,
                gen,
                preciseSeek,
                handler,
                new EngineListener() {
                    @Override
                    public void onPrepared(int g, int durationMs) {
                        if (isDestroyedState) {
                            PlaybackService.syncFromActivity(MusicPlayer.this);
                            return;
                        }
                        handleEnginePrepared(g, song, startPositionMs, durationMs);
                    }

                    @Override
                    public void onSeekComplete(int g, int positionMs) {
                        if (isDestroyedState) return;
                        handleEngineSeekComplete(g, positionMs);
                    }

                    @Override
                    public void onCompleted(int g) {
                        if (isDestroyedState) {
                            PlaybackService.bgPlayNext();
                            return;
                        }
                        handleEngineCompleted(g);
                    }

                    @Override
                    public void onError(int g, String message) {
                        if (isDestroyedState) {
                            PlaybackService.sharedRetryCount = playbackRetryCount;
                            PlaybackService.sharedLastPosMs = lastKnownPlaybackPositionMs;
                            PlaybackService.sharedEngine = audioEngine;
                            if (PlaybackService.sharedRetryCount < MAX_PLAYBACK_RETRIES) {
                                PlaybackService.sharedRetryCount++;
                                PlaybackService.bgStartCurrentAt(PlaybackService.sharedLastPosMs, true);
                            } else {
                                PlaybackService.bgPause(true);
                            }
                            return;
                        }
                        handleEngineError(g, song, message);
                    }
                }
        );
        PlaybackService.sharedEngine = audioEngine;
        audioEngine.start();

        if (!isRetry) {
            syncPlaybackToUi();
            if (queueAdapter != null) {
                queueAdapter.notifyDataSetChanged();
            }
        }
    }

    private void handleEnginePrepared(int g, Song song, int startPositionMs, int durationMs) {
        if (isDestroyedState || g != playbackGeneration || audioEngine == null) return;
        isPrepared = true;
        int dur = Math.max(1, durationMs);
        int safeMax = dur > 250 ? dur - 250 : dur;
        int safeStart = Math.max(0, Math.min(startPositionMs, safeMax));
        fullSeekBar.setMax(dur);
        fullSeekBar.setProgress(safeStart);
        fullTotal.setText(formatDuration(durationMs));
        fullElapsed.setText(formatDuration(safeStart));
        if (safeStart > 0) {
            audioEngine.seekTo(safeStart);
            lastKnownPlaybackPositionMs = safeStart;
            updateMiniProgressBar(safeStart, dur);
        }
        if (requestAudioFocus()) {
            audioEngine.setVolume(1.0f);
            audioEngine.play();
            isPlaying = true;
        } else {
            audioEngine.pause();
            isPlaying = false;
            resumeOnFocusGain = true;
        }
        PlaybackService.syncFromActivity(this);
        updatePlayIcons();
        updateMediaSessionMetadata(song, artCache.get(song.id));
        updateNotification();
        handler.removeCallbacks(progressTicker);
        handler.post(progressTicker);
    }

    private void handleEngineSeekComplete(int g, int positionMs) {
        if (isDestroyedState || g != playbackGeneration || audioEngine == null) return;
        if (!isSeeking) {
            int dur = Math.max(1, audioEngine.getDurationMs());
            int pos = clampPosition(positionMs, dur);
            lastKnownPlaybackPositionMs = pos;
            PlaybackService.sharedLastPosMs = pos;
            fullSeekBar.setProgress(pos);
            fullElapsed.setText(formatDuration(pos));
            updateMiniProgressBar(pos, dur);
        }
        updateMediaSessionState();
    }

    private void handleEngineCompleted(int g) {
        if (isDestroyedState || g != playbackGeneration || audioEngine == null) return;
        if (isSeeking) return;
        playbackRetryCount = 0;
        if (isRepeatOne) {
            isPlaying = true;
            lastKnownPlaybackPositionMs = 0;
            audioEngine.seekTo(0);
            audioEngine.play();
            PlaybackService.syncFromActivity(this);
            updatePlayIcons();
            return;
        }
        playNext();
    }

    private void handleEngineError(int g, Song song, String message) {
        if (isDestroyedState || g != playbackGeneration) return;
        int resumePos = lastKnownPlaybackPositionMs;
        if (audioEngine != null) {
            resumePos = Math.max(resumePos, audioEngine.getCurrentPositionMs());
        }
        int safeMax = song.durationMs > 250 ? (int) (song.durationMs - 250) : Math.max(0, (int) song.durationMs);
        resumePos = safeMax > 0 ? Math.max(0, Math.min(resumePos, safeMax)) : 0;

        playbackGeneration++;
        isPrepared = false;
        if (audioEngine != null) {
            NativeAudioEngine old = audioEngine;
            audioEngine = null;
            old.release();
        }
        PlaybackService.syncFromActivity(this);

        if (playbackRetryCount < MAX_PLAYBACK_RETRIES) {
            playbackRetryCount++;
            final int retryPos = resumePos;
            final int retryGen = playbackGeneration;
            final long retrySongId = song.id;
            lastKnownPlaybackPositionMs = retryPos;
            PlaybackService.sharedRetryCount = playbackRetryCount;
            PlaybackService.sharedLastPosMs = retryPos;
            pendingRetryRunnable = () -> {
                pendingRetryRunnable = null;
                if (isDestroyedState) {
                    PlaybackService.bgStartCurrentAt(retryPos, true);
                    return;
                }
                if (retryGen != playbackGeneration) return;
                if (currentQueueIndex < 0 || currentQueueIndex >= queue.size()
                        || queue.get(currentQueueIndex).id != retrySongId) {
                    return;
                }
                startCurrentSongAt(retryPos, true);
            };
            handler.postDelayed(pendingRetryRunnable, RETRY_DELAY_MS);
            return;
        }

        playbackRetryCount = 0;
        isPlaying = false;
        PlaybackService.releaseWakeLock();
        abandonAudioFocus();
        PlaybackService.syncFromActivity(this);
        updatePlayIcons();
        showToast(message != null && !message.isEmpty() ? message : "Erro na reprodução");
    }

    private int clampPosition(int pos, int dur) {
        if (dur <= 0) return Math.max(0, pos);
        return Math.max(0, Math.min(pos, dur));
    }

    private void updateFileInfoPills(Song song) {
        if (!showFileInfo || song == null || pillSize == null) return;
        pillSize.setText(formatSize(song.sizeBytes));
        if (song.metaLoaded) {
            pillCodec.setText(song.cachedCodec);
            pillContainer.setText(song.cachedContainer);
            pillBitrate.setText(song.cachedBitrateKbps > 0 ? song.cachedBitrateKbps + " kbps" : "- kbps");
            return;
        }
        pillCodec.setText("...");
        pillContainer.setText("...");
        pillBitrate.setText("...");
        executor.execute(() -> {
            String codec = "-";
            String container = containerFromMime(song.mimeType);
            int bitrateKbps = 0;

            MediaMetadataRetriever mmr = new MediaMetadataRetriever();
            try {
                mmr.setDataSource(this, song.uri);
                String br = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
                if (br != null) {
                    bitrateKbps = Math.round(Integer.parseInt(br) / 1000f);
                }
                String mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE);
                if (mime != null && !mime.isEmpty() && container.equals("-")) {
                    container = containerFromMime(mime);
                }
            } catch (Exception ignored) {
            } finally {
                try {
                    mmr.release();
                } catch (Exception ignored) {
                }
            }

            MediaExtractor extractor = new MediaExtractor();
            try {
                extractor.setDataSource(this, song.uri, null);
                for (int i = 0; i < extractor.getTrackCount(); i++) {
                    MediaFormat format = extractor.getTrackFormat(i);
                    String m = format.getString(MediaFormat.KEY_MIME);
                    if (m != null && m.startsWith("audio/")) {
                        codec = codecFromMime(m);
                        if (bitrateKbps == 0 && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                            bitrateKbps = Math.round(format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000f);
                        }
                        break;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                try {
                    extractor.release();
                } catch (Exception ignored) {
                }
            }

            if (codec.equals("-")) {
                codec = container;
            }

            song.cachedCodec = codec;
            song.cachedContainer = container;
            song.cachedBitrateKbps = bitrateKbps;
            song.metaLoaded = true;

            final String finalCodec = codec;
            final String finalContainer = container;
            final int finalBr = bitrateKbps;
            handler.post(() -> {
                if (isDestroyedState) return;
                if (currentQueueIndex >= 0 && currentQueueIndex < queue.size()
                        && queue.get(currentQueueIndex).id == song.id) {
                    pillCodec.setText(finalCodec);
                    pillContainer.setText(finalContainer);
                    pillBitrate.setText(finalBr > 0 ? finalBr + " kbps" : "- kbps");
                }
            });
        });
    }

    private String containerFromMime(String mime) {
        if (mime == null) return "-";
        String m = mime.toLowerCase(Locale.ROOT);
        if (m.contains("mpeg")) return "MP3";
        if (m.contains("mp4") || m.contains("m4a")) return "M4A";
        if (m.contains("flac")) return "FLAC";
        if (m.contains("ogg") || m.contains("vorbis")) return "OGG";
        if (m.contains("opus")) return "OPUS";
        if (m.contains("wav") || m.contains("wave")) return "WAV";
        if (m.contains("aac")) return "AAC";
        return m.replace("audio/", "").toUpperCase(Locale.ROOT);
    }

    private String codecFromMime(String mime) {
        if (mime == null) return "-";
        String m = mime.toLowerCase(Locale.ROOT);
        if (m.contains("mpeg")) return "MP3";
        if (m.contains("mp4a-latm") || m.contains("aac")) return "AAC";
        if (m.contains("flac")) return "FLAC";
        if (m.contains("opus")) return "OPUS";
        if (m.contains("vorbis")) return "VORBIS";
        if (m.contains("raw")) return "PCM";
        return m.replace("audio/", "").toUpperCase(Locale.ROOT);
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        float kb = bytes / 1024f;
        if (kb < 1024f) return String.format(Locale.ROOT, "%.0f KB", kb);
        float mb = kb / 1024f;
        return String.format(Locale.ROOT, "%.1f MB", mb);
    }

    private void pausePlaybackInternal(boolean abandonFocus) {
        cancelPendingRetry();
        if (audioEngine != null) {
            audioEngine.pause();
        }
        isPlaying = false;
        if (abandonFocus) {
            abandonAudioFocus();
        }
        updatePlayIcons();
        if (fullArt != null) {
            fullArt.animate().scaleX(0.95f).scaleY(0.95f).setDuration(180).start();
        }
    }

    private void resumePlaybackInternal() {
        if (audioEngine == null || !isPrepared) return;
        if (!requestAudioFocus()) {
            resumeOnFocusGain = true;
            showToast("Aguardando foco de áudio");
            return;
        }
        audioEngine.setVolume(1.0f);
        audioEngine.play();
        isPlaying = true;
        updatePlayIcons();
        if (fullArt != null) {
            fullArt.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
        }
    }

    private void togglePlayPause() {
        if (pendingRetryRunnable != null) {
            cancelPendingRetry();
            isPlaying = false;
            abandonAudioFocus();
            updatePlayIcons();
            return;
        }
        if (audioEngine == null) {
            if (!queue.isEmpty() && currentQueueIndex >= 0) {
                playCurrentSong();
            }
            return;
        }
        if (!isPrepared) return;
        if (isPlaying) {
            resumeOnFocusGain = false;
            pausePlaybackInternal(true);
        } else {
            resumePlaybackInternal();
        }
        fullPlayBtn.animate().scaleX(0.86f).scaleY(0.86f).setDuration(80).withEndAction(() ->
                fullPlayBtn.animate().scaleX(1f).scaleY(1f).setDuration(110).start()).start();
        miniPlayBtn.animate().scaleX(0.86f).scaleY(0.86f).setDuration(80).withEndAction(() ->
                miniPlayBtn.animate().scaleX(1f).scaleY(1f).setDuration(110).start()).start();
    }

    private void toggleCurrentFavorite() {
        if (currentQueueIndex < 0 || currentQueueIndex >= queue.size()) return;
        Song song = queue.get(currentQueueIndex);
        if (favoriteIds.contains(song.id)) {
            favoriteIds.remove(song.id);
            showToast("Removida das favoritas");
        } else {
            favoriteIds.add(song.id);
            showToast("Adicionada às favoritas");
        }
        savePreferencesAndNotifyBackup();
        updateFavoriteIcon();
        if (currentPage == PAGE_FAVORITES) {
            applyFilter();
        }
    }

    private void updateFavoriteIcon() {
        if (fullFavBtn == null) return;
        boolean fav = currentQueueIndex >= 0 && currentQueueIndex < queue.size()
                && favoriteIds.contains(queue.get(currentQueueIndex).id);
        fullFavBtn.setColor(fav ? theme.accentPink : theme.textDim);
        fullFavBtn.setBackground(roundBg(
                fav ? withAlpha(theme.accentPink, theme.dark ? 0x28 : 0x22) : theme.surface,
                22,
                fav ? theme.accentPink : theme.border,
                1
        ));
    }

    private void toggleRepeatOne() {
        isRepeatOne = !isRepeatOne;
        savePreferencesAndNotifyBackup();
        updateRepeatButtonUi();
        showToast(isRepeatOne ? "Repetir faixa ativado" : "Repetir faixa desativado");
    }

    private void updateRepeatButtonUi() {
        if (fullRepeatBtn == null) return;
        fullRepeatBtn.setBackground(roundBg(
                isRepeatOne ? theme.accent : theme.surface,
                20,
                isRepeatOne ? theme.accent : theme.border,
                1
        ));
        fullRepeatBtn.setColor(isRepeatOne ? theme.accentText : theme.textDim);
    }

    private void updateShuffleButtonUi() {
        if (fullShuffleQueueBtn == null) return;
        fullShuffleQueueBtn.setBackground(roundBg(
                isShuffleOn ? theme.accent : theme.surface,
                20,
                isShuffleOn ? theme.accent : theme.border,
                1
        ));
        fullShuffleQueueBtn.setColor(isShuffleOn ? theme.accentText : theme.textDim);
    }

    private void toggleShuffleQueue() {
        if (queue.isEmpty() || currentQueueIndex < 0 || currentQueueIndex >= queue.size()) return;
        Song current = queue.get(currentQueueIndex);
        isShuffleOn = !isShuffleOn;
        if (isShuffleOn) {
            List<Song> rest = new ArrayList<>();
            for (int i = 0; i < queue.size(); i++) {
                if (i != currentQueueIndex) {
                    rest.add(queue.get(i));
                }
            }
            Collections.shuffle(rest);
            queue.clear();
            queue.add(current);
            queue.addAll(rest);
            currentQueueIndex = 0;
        } else {
            queue.clear();
            queue.addAll(originalQueue);
            int restoredIndex = 0;
            for (int i = 0; i < queue.size(); i++) {
                if (queue.get(i).id == current.id) {
                    restoredIndex = i;
                    break;
                }
            }
            currentQueueIndex = restoredIndex;
        }
        updateShuffleButtonUi();
        if (queueAdapter != null) {
            queueAdapter.notifyDataSetChanged();
        }
    }

    private void playNext() {
        if (queue.isEmpty()) return;
        currentQueueIndex = (currentQueueIndex + 1) % queue.size();
        playCurrentSong();
    }

    private void playPrevious() {
        if (queue.isEmpty()) return;
        if (audioEngine != null && isPrepared && audioEngine.getCurrentPositionMs() > 3000) {
            requestSeek(0);
            return;
        }
        currentQueueIndex = (currentQueueIndex - 1 + queue.size()) % queue.size();
        playCurrentSong();
    }

    private void updatePlayIcons() {
        int type = isPlaying ? IconView.TYPE_PAUSE : IconView.TYPE_PLAY;
        if (miniPlayBtn != null) miniPlayBtn.setType(type);
        if (fullPlayBtn != null) fullPlayBtn.setType(type);
        updateNotification();
    }

    private void requestSeek(int requestedMs) {
        if (audioEngine == null || !isPrepared) return;
        int dur = Math.max(0, audioEngine.getDurationMs());
        int safeMax = dur > 250 ? dur - 250 : dur;
        int target = Math.max(0, Math.min(requestedMs, safeMax));
        lastKnownPlaybackPositionMs = target;
        fullSeekBar.setProgress(target);
        fullElapsed.setText(formatDuration(target));
        updateMiniProgressBar(target, Math.max(1, dur));
        audioEngine.seekTo(target);
        updateMediaSessionState();
    }

    private void updateMiniProgressBar(int pos, int dur) {
        if (miniProgressTrack == null || miniProgressFill == null) return;
        int trackW = miniProgressTrack.getWidth();
        if (trackW > 0 && dur > 0) {
            ViewGroup.LayoutParams lp = miniProgressFill.getLayoutParams();
            lp.width = (int) ((long) trackW * clampPosition(pos, dur) / dur);
            miniProgressFill.setLayoutParams(lp);
        }
    }

    private void updateProgressUi() {
        if (audioEngine == null || !isPrepared || isSeeking) return;
        int dur = Math.max(1, audioEngine.getDurationMs());
        int pos = clampPosition(audioEngine.getCurrentPositionMs(), dur);
        lastKnownPlaybackPositionMs = pos;
        if (isPlaying && playbackRetryCount > 0 && pos >= lastRetryStartMs + 2000) {
            playbackRetryCount = 0;
        }
        fullSeekBar.setProgress(pos);
        fullElapsed.setText(formatDuration(pos));
        updateMiniProgressBar(pos, dur);
    }

    private int computeInSampleSize(BitmapFactory.Options opts, int reqSize) {
        int height = opts.outHeight;
        int width = opts.outWidth;
        int inSampleSize = 1;
        if (height > reqSize || width > reqSize) {
            int halfH = height / 2;
            int halfW = width / 2;
            while ((halfH / inSampleSize) >= reqSize && (halfW / inSampleSize) >= reqSize) {
                inSampleSize *= 2;
            }
        }
        return Math.max(1, inSampleSize);
    }

    private void loadArtInto(Song song, ImageView iv) {
        if (iv == null || song == null) return;
        iv.setTag(song.id);
        Bitmap cached = artCache.get(song.id);
        if (cached != null) {
            iv.setImageBitmap(cached);
            return;
        }
        iv.setImageBitmap(null);
        executor.execute(() -> {
            Bitmap bmp = null;
            MediaMetadataRetriever mmr = new MediaMetadataRetriever();
            try {
                mmr.setDataSource(this, song.uri);
                byte[] data = mmr.getEmbeddedPicture();
                if (data != null && data.length > 0) {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = computeInSampleSize(bounds, 512);
                    bmp = BitmapFactory.decodeByteArray(data, 0, data.length, opts);
                }
            } catch (Exception ignored) {
            } finally {
                try {
                    mmr.release();
                } catch (Exception ignored) {
                }
            }
            if (bmp != null) {
                artCache.put(song.id, bmp);
                final Bitmap finalBmp = bmp;
                handler.post(() -> {
                    if (isDestroyedState) return;
                    if (Long.valueOf(song.id).equals(iv.getTag())) {
                        iv.setImageBitmap(finalBmp);
                    }
                    if (currentQueueIndex >= 0 && currentQueueIndex < queue.size()
                            && queue.get(currentQueueIndex).id == song.id) {
                        updateMediaSessionMetadata(song, finalBmp);
                        updateNotification();
                    }
                });
            }
        });
    }

    private void loadAlbumArtInto(Album album, ImageView iv) {
        if (iv == null || album == null) return;
        iv.setTag(album.key);
        for (Song s : album.songs) {
            Bitmap cached = artCache.get(s.id);
            if (cached != null) {
                iv.setImageBitmap(cached);
                return;
            }
        }
        iv.setImageBitmap(null);
        final List<Song> candidates = new ArrayList<>(album.songs);
        executor.execute(() -> {
            Bitmap bmp = null;
            Song matched = null;
            for (Song s : candidates) {
                Bitmap cached = artCache.get(s.id);
                if (cached != null) {
                    bmp = cached;
                    matched = s;
                    break;
                }
                MediaMetadataRetriever mmr = new MediaMetadataRetriever();
                try {
                    mmr.setDataSource(this, s.uri);
                    byte[] data = mmr.getEmbeddedPicture();
                    if (data != null && data.length > 0) {
                        BitmapFactory.Options bounds = new BitmapFactory.Options();
                        bounds.inJustDecodeBounds = true;
                        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inSampleSize = computeInSampleSize(bounds, 512);
                        bmp = BitmapFactory.decodeByteArray(data, 0, data.length, opts);
                        if (bmp != null) {
                            matched = s;
                            break;
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    try {
                        mmr.release();
                    } catch (Exception ignored) {
                    }
                }
            }
            if (bmp != null && matched != null) {
                artCache.put(matched.id, bmp);
                final Bitmap finalBmp = bmp;
                handler.post(() -> {
                    if (isDestroyedState) return;
                    if (album.key.equals(iv.getTag())) {
                        iv.setImageBitmap(finalBmp);
                    }
                });
            }
        });
    }

    private String formatDuration(long ms) {
        long safeMs = Math.max(0, ms);
        long totalSec = safeMs / 1000;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        if (h > 0) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.ROOT, "%d:%02d", m, s);
    }

    private void initMediaSession() {
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        mediaSession = new MediaSession(getApplicationContext(), "MusicPlayerSession");
        PlaybackService.sharedSession = mediaSession;
        attachMediaSessionCallback();
        mediaSession.setActive(true);
    }

    private void attachMediaSessionCallback() {
        if (mediaSession == null) return;
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                PlaybackService.bgHandler.post(() -> {
                    MusicPlayer ui = PlaybackService.uiRef;
                    if (ui != null && !ui.isDestroyedState) {
                        if (!ui.isPlaying) ui.resumePlaybackInternal();
                    } else if (!PlaybackService.sharedIsPlaying) {
                        PlaybackService.bgResume();
                    }
                });
            }

            @Override
            public void onPause() {
                PlaybackService.bgHandler.post(() -> {
                    MusicPlayer ui = PlaybackService.uiRef;
                    if (ui != null && !ui.isDestroyedState) {
                        if (ui.isPlaying) {
                            ui.resumeOnFocusGain = false;
                            ui.pausePlaybackInternal(true);
                        }
                    } else if (PlaybackService.sharedIsPlaying) {
                        PlaybackService.sharedResumeOnFocusGain = false;
                        PlaybackService.bgPause(true);
                    }
                });
            }

            @Override
            public void onStop() {
                PlaybackService.bgHandler.post(() -> {
                    MusicPlayer ui = PlaybackService.uiRef;
                    if (ui != null && !ui.isDestroyedState) {
                        ui.resumeOnFocusGain = false;
                        ui.pausePlaybackInternal(true);
                    } else {
                        PlaybackService.sharedResumeOnFocusGain = false;
                        PlaybackService.bgPause(true);
                    }
                });
            }

            @Override
            public void onSkipToNext() {
                PlaybackService.bgHandler.post(() -> {
                    MusicPlayer ui = PlaybackService.uiRef;
                    if (ui != null && !ui.isDestroyedState) ui.playNext();
                    else PlaybackService.bgPlayNext();
                });
            }

            @Override
            public void onSkipToPrevious() {
                PlaybackService.bgHandler.post(() -> {
                    MusicPlayer ui = PlaybackService.uiRef;
                    if (ui != null && !ui.isDestroyedState) ui.playPrevious();
                    else PlaybackService.bgPlayPrevious();
                });
            }

            @Override
            public void onSeekTo(long pos) {
                PlaybackService.bgHandler.post(() -> {
                    MusicPlayer ui = PlaybackService.uiRef;
                    if (ui != null && !ui.isDestroyedState && ui.isPrepared) {
                        ui.requestSeek((int) pos);
                    } else if (PlaybackService.sharedIsPrepared) {
                        PlaybackService.bgSeekTo((int) pos);
                    }
                });
            }
        });
    }

    private void createNotificationChannel() {
        PlaybackService.ensureChannel(this);
    }

    private void updateMediaSessionMetadata(Song song, Bitmap art) {
        if (mediaSession == null || song == null) return;
        MediaMetadata.Builder mb = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, song.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, song.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, song.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, song.durationMs);
        if (art != null) {
            mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
        }
        try {
            mediaSession.setMetadata(mb.build());
        } catch (Exception ignored) {
        }
    }

    private void updateMediaSessionState() {
        if (mediaSession == null) return;
        long pos = 0;
        if (audioEngine != null && isPrepared) {
            pos = Math.max(0, audioEngine.getCurrentPositionMs());
        }
        long actions = PlaybackState.ACTION_PLAY
                | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_STOP
                | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                | PlaybackState.ACTION_SEEK_TO;
        int state = isPlaying ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED;
        PlaybackState.Builder pb = new PlaybackState.Builder()
                .setActions(actions)
                .setState(state, pos, isPlaying ? 1.0f : 0.0f);
        try {
            mediaSession.setPlaybackState(pb.build());
        } catch (Exception ignored) {
        }
    }

    private void updateNotification() {
        if (mediaSession == null) return;
        if (currentQueueIndex < 0 || currentQueueIndex >= queue.size()) return;
        Song song = queue.get(currentQueueIndex);
        PlaybackService.syncFromActivity(this);
        updateMediaSessionState();
        Bitmap art = artCache != null ? artCache.get(song.id) : PlaybackService.sharedArt;
        Notification notif = PlaybackService.buildServiceNotification(getApplicationContext(), song, isPlaying, art);
        PlaybackService.syncServiceState(getApplicationContext(), notif, isPlaying || resumeOnFocusGain);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (ACTION_PREV.equals(action)) {
            playPrevious();
        } else if (ACTION_PLAY_PAUSE.equals(action)) {
            togglePlayPause();
        } else if (ACTION_NEXT.equals(action)) {
            playNext();
        }
    }

    @Override
    public void onBackPressed() {
        if (modalBackdrop != null && modalBackdrop.getVisibility() == View.VISIBLE) {
            closeModal();
        } else if (isDrawerOpen) {
            closeDrawer();
        } else if (isQueueOpen) {
            closeQueue();
        } else if (isPlayerOpen) {
            closeFullPlayer();
        } else if (isSearchOpen) {
            closeSearch();
        } else if (currentPage == PAGE_ALBUM_DETAIL) {
            switchPage(PAGE_ALBUMS, true);
        } else if (currentPage != PAGE_LIBRARY) {
            switchPage(PAGE_LIBRARY, true);
        } else {
            super.onBackPressed();
        }
    }

    private class SongAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return displayedSongs.size();
        }

        @Override
        public Object getItem(int position) {
            return displayedSongs.get(position);
        }

        @Override
        public long getItemId(int position) {
            return displayedSongs.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Song s = displayedSongs.get(position);
            ViewHolder vh;
            if (convertView == null) {
                LinearLayout row = new LinearLayout(MusicPlayer.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(8), dp(14), dp(8));

                ImageView art = new ImageView(MusicPlayer.this);
                art.setScaleType(ImageView.ScaleType.CENTER_CROP);
                art.setBackground(roundBg(theme.surfaceAlt, 10, 0, 0));
                art.setClipToOutline(true);
                row.addView(art, new LinearLayout.LayoutParams(dp(46), dp(46)));

                LinearLayout meta = new LinearLayout(MusicPlayer.this);
                meta.setOrientation(LinearLayout.VERTICAL);
                meta.setPadding(dp(12), 0, dp(10), 0);

                TextView title = new TextView(MusicPlayer.this);
                title.setTextColor(theme.text);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                meta.addView(title);

                TextView artist = new TextView(MusicPlayer.this);
                artist.setTextColor(theme.textDim);
                artist.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                artist.setSingleLine(true);
                artist.setEllipsize(TextUtils.TruncateAt.END);
                meta.addView(artist);

                row.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView dur = new TextView(MusicPlayer.this);
                dur.setTextColor(theme.textDim);
                dur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                row.addView(dur, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                vh = new ViewHolder(art, title, artist, dur);
                row.setTag(vh);
                convertView = row;
            } else {
                vh = (ViewHolder) convertView.getTag();
            }

            boolean isCurrent = currentQueueIndex >= 0 && currentQueueIndex < queue.size()
                    && queue.get(currentQueueIndex).id == s.id;
            vh.title.setTextColor(isCurrent ? (theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f)) : theme.text);
            vh.title.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
            vh.title.setText(s.title);
            vh.artist.setText(s.artist);
            vh.duration.setText(formatDuration(s.durationMs));
            loadArtInto(s, vh.art);
            return convertView;
        }
    }

    private class QueueAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return queue.size();
        }

        @Override
        public Object getItem(int position) {
            return queue.get(position);
        }

        @Override
        public long getItemId(int position) {
            return queue.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Song s = queue.get(position);
            ViewHolder vh;
            if (convertView == null) {
                LinearLayout row = new LinearLayout(MusicPlayer.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(8), dp(14), dp(8));

                ImageView art = new ImageView(MusicPlayer.this);
                art.setScaleType(ImageView.ScaleType.CENTER_CROP);
                art.setBackground(roundBg(theme.surfaceAlt, 10, 0, 0));
                art.setClipToOutline(true);
                row.addView(art, new LinearLayout.LayoutParams(dp(46), dp(46)));

                LinearLayout meta = new LinearLayout(MusicPlayer.this);
                meta.setOrientation(LinearLayout.VERTICAL);
                meta.setPadding(dp(12), 0, dp(10), 0);

                TextView title = new TextView(MusicPlayer.this);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                meta.addView(title);

                TextView artist = new TextView(MusicPlayer.this);
                artist.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                artist.setSingleLine(true);
                artist.setEllipsize(TextUtils.TruncateAt.END);
                meta.addView(artist);

                row.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView dur = new TextView(MusicPlayer.this);
                dur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                row.addView(dur);

                vh = new ViewHolder(art, title, artist, dur);
                row.setTag(vh);
                convertView = row;
            } else {
                vh = (ViewHolder) convertView.getTag();
            }

            boolean isCurrent = position == currentQueueIndex;
            boolean isPast = position < currentQueueIndex;
            convertView.setAlpha(isPast ? 0.45f : 1f);
            vh.title.setTextColor(isCurrent ? (theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f)) : theme.text);
            vh.title.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
            vh.artist.setTextColor(theme.textDim);
            vh.duration.setTextColor(theme.textDim);
            vh.title.setText(s.title);
            vh.artist.setText(s.artist);
            vh.duration.setText(formatDuration(s.durationMs));
            loadArtInto(s, vh.art);
            return convertView;
        }
    }

    private static class ViewHolder {
        final ImageView art;
        final TextView title;
        final TextView artist;
        final TextView duration;

        ViewHolder(ImageView art, TextView title, TextView artist, TextView duration) {
            this.art = art;
            this.title = title;
            this.artist = artist;
            this.duration = duration;
        }
    }

    private static class SquareFrameLayout extends FrameLayout {
        SquareFrameLayout(Context ctx) {
            super(ctx);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, widthMeasureSpec);
        }
    }

    private class AlbumAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return displayedAlbums.size();
        }

        @Override
        public Object getItem(int position) {
            return displayedAlbums.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Album album = displayedAlbums.get(position);
            AlbumViewHolder vh;
            if (convertView == null) {
                LinearLayout card = new LinearLayout(MusicPlayer.this);
                card.setOrientation(LinearLayout.VERTICAL);

                SquareFrameLayout artBox = new SquareFrameLayout(MusicPlayer.this);
                artBox.setBackground(roundBg(theme.surfaceAlt, 14, theme.border, 1));
                artBox.setClipToOutline(true);
                IconView placeholder = new IconView(MusicPlayer.this, IconView.TYPE_ALBUM, theme.textDim);
                artBox.addView(placeholder, new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));
                ImageView art = new ImageView(MusicPlayer.this);
                art.setScaleType(ImageView.ScaleType.CENTER_CROP);
                artBox.addView(art, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                card.addView(artBox, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                TextView title = new TextView(MusicPlayer.this);
                title.setTextColor(theme.text);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                title.setTypeface(null, Typeface.BOLD);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tLp.topMargin = dp(6);
                card.addView(title, tLp);

                TextView sub = new TextView(MusicPlayer.this);
                sub.setTextColor(theme.textDim);
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                sLp.topMargin = dp(2);
                card.addView(sub, sLp);

                vh = new AlbumViewHolder(art, title, sub);
                card.setTag(vh);
                convertView = card;
            } else {
                vh = (AlbumViewHolder) convertView.getTag();
            }

            vh.title.setText(album.name);
            String countText = album.songs.size() == 1 ? "1 música" : album.songs.size() + " músicas";
            vh.subtitle.setText(countText + " · " + album.artist);
            loadAlbumArtInto(album, vh.art);
            return convertView;
        }
    }

    private static class AlbumViewHolder {
        final ImageView art;
        final TextView title;
        final TextView subtitle;

        AlbumViewHolder(ImageView art, TextView title, TextView subtitle) {
            this.art = art;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    private class AlbumSongAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return displayedAlbumSongs.size();
        }

        @Override
        public Object getItem(int position) {
            return displayedAlbumSongs.get(position);
        }

        @Override
        public long getItemId(int position) {
            return displayedAlbumSongs.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Song s = displayedAlbumSongs.get(position);
            AlbumSongViewHolder vh;
            if (convertView == null) {
                LinearLayout row = new LinearLayout(MusicPlayer.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(8), dp(14), dp(8));

                TextView num = new TextView(MusicPlayer.this);
                num.setGravity(Gravity.CENTER);
                num.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                num.setTypeface(null, Typeface.BOLD);
                num.setBackground(roundBg(theme.surfaceAlt, 10, theme.border, 1));
                row.addView(num, new LinearLayout.LayoutParams(dp(38), dp(38)));

                LinearLayout meta = new LinearLayout(MusicPlayer.this);
                meta.setOrientation(LinearLayout.VERTICAL);
                meta.setPadding(dp(12), 0, dp(10), 0);

                TextView title = new TextView(MusicPlayer.this);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                meta.addView(title);

                TextView artist = new TextView(MusicPlayer.this);
                artist.setTextColor(theme.textDim);
                artist.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                artist.setSingleLine(true);
                artist.setEllipsize(TextUtils.TruncateAt.END);
                meta.addView(artist);

                row.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView dur = new TextView(MusicPlayer.this);
                dur.setTextColor(theme.textDim);
                dur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                row.addView(dur, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                vh = new AlbumSongViewHolder(num, title, artist, dur);
                row.setTag(vh);
                convertView = row;
            } else {
                vh = (AlbumSongViewHolder) convertView.getTag();
            }

            boolean isCurrent = currentQueueIndex >= 0 && currentQueueIndex < queue.size()
                    && queue.get(currentQueueIndex).id == s.id;
            int trackDisplay = s.trackNumber > 0 ? (s.trackNumber % 1000) : (position + 1);
            if (trackDisplay <= 0) trackDisplay = position + 1;
            vh.trackNum.setText(String.valueOf(trackDisplay));
            int activeColor = theme.dark ? theme.accent : darkenColor(theme.accent, 0.55f);
            vh.trackNum.setTextColor(isCurrent ? activeColor : theme.textDim);
            vh.trackNum.setBackground(roundBg(
                    isCurrent ? withAlpha(theme.accent, theme.dark ? 0x24 : 0x30) : theme.surfaceAlt,
                    10,
                    isCurrent ? theme.accent : theme.border,
                    1));
            vh.title.setTextColor(isCurrent ? activeColor : theme.text);
            vh.title.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
            vh.title.setText(s.title);
            vh.artist.setText(s.artist);
            vh.duration.setText(formatDuration(s.durationMs));
            return convertView;
        }
    }

    private static class AlbumSongViewHolder {
        final TextView trackNum;
        final TextView title;
        final TextView artist;
        final TextView duration;

        AlbumSongViewHolder(TextView trackNum, TextView title, TextView artist, TextView duration) {
            this.trackNum = trackNum;
            this.title = title;
            this.artist = artist;
            this.duration = duration;
        }
    }

    private static class IconView extends View {
        static final int TYPE_PLAY = 1;
        static final int TYPE_PAUSE = 2;
        static final int TYPE_NEXT = 3;
        static final int TYPE_PREV = 4;
        static final int TYPE_SHUFFLE = 5;
        static final int TYPE_CLOSE = 6;
        static final int TYPE_QUEUE = 7;
        static final int TYPE_SEARCH = 8;
        static final int TYPE_REPEAT = 9;
        static final int TYPE_MENU = 10;
        static final int TYPE_HEART = 11;
        static final int TYPE_SETTINGS = 12;
        static final int TYPE_DOC = 13;
        static final int TYPE_NOTE = 14;
        static final int TYPE_PLAYLIST = 15;
        static final int TYPE_PLAYLIST_ADD = 16;
        static final int TYPE_PLUS = 17;
        static final int TYPE_IMPORT = 18;
        static final int TYPE_ALBUM = 19;
        static final int TYPE_BACK = 20;

        private int type;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        IconView(Context ctx, int type, int color) {
            super(ctx);
            this.type = type;
            paint.setColor(color);
        }

        void setType(int type) {
            this.type = type;
            invalidate();
        }

        void setColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float l = getPaddingLeft();
            float t = getPaddingTop();
            float r = getWidth() - getPaddingRight();
            float b = getHeight() - getPaddingBottom();
            float w = Math.max(1f, r - l);
            float h = Math.max(1f, b - t);
            float cx = (l + r) * 0.5f;
            float cy = (t + b) * 0.5f;

            paint.setStyle(Paint.Style.FILL);
            path.reset();

            switch (type) {
                case TYPE_PLAY:
                    path.moveTo(l + w * 0.25f, t + h * 0.15f);
                    path.lineTo(l + w * 0.85f, cy);
                    path.lineTo(l + w * 0.25f, t + h * 0.85f);
                    path.close();
                    c.drawPath(path, paint);
                    break;
                case TYPE_PAUSE:
                    c.drawRect(l + w * 0.22f, t + h * 0.18f, l + w * 0.42f, t + h * 0.82f, paint);
                    c.drawRect(l + w * 0.58f, t + h * 0.18f, l + w * 0.78f, t + h * 0.82f, paint);
                    break;
                case TYPE_NEXT:
                    path.moveTo(l + w * 0.18f, t + h * 0.2f);
                    path.lineTo(l + w * 0.65f, cy);
                    path.lineTo(l + w * 0.18f, t + h * 0.8f);
                    path.close();
                    c.drawPath(path, paint);
                    c.drawRect(l + w * 0.70f, t + h * 0.2f, l + w * 0.82f, t + h * 0.8f, paint);
                    break;
                case TYPE_PREV:
                    c.drawRect(l + w * 0.18f, t + h * 0.2f, l + w * 0.30f, t + h * 0.8f, paint);
                    path.moveTo(l + w * 0.82f, t + h * 0.2f);
                    path.lineTo(l + w * 0.35f, cy);
                    path.lineTo(l + w * 0.82f, t + h * 0.8f);
                    path.close();
                    c.drawPath(path, paint);
                    break;
                case TYPE_CLOSE:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.5f, w * 0.11f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(l + w * 0.22f, t + h * 0.22f, l + w * 0.78f, t + h * 0.78f, paint);
                    c.drawLine(l + w * 0.78f, t + h * 0.22f, l + w * 0.22f, t + h * 0.78f, paint);
                    break;
                case TYPE_QUEUE:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.5f, w * 0.11f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(l + w * 0.15f, t + h * 0.28f, l + w * 0.85f, t + h * 0.28f, paint);
                    c.drawLine(l + w * 0.15f, cy, l + w * 0.85f, cy, paint);
                    c.drawLine(l + w * 0.15f, t + h * 0.72f, l + w * 0.65f, t + h * 0.72f, paint);
                    break;
                case TYPE_MENU:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.5f, w * 0.11f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(l + w * 0.14f, t + h * 0.26f, l + w * 0.86f, t + h * 0.26f, paint);
                    c.drawLine(l + w * 0.14f, cy, l + w * 0.86f, cy, paint);
                    c.drawLine(l + w * 0.14f, t + h * 0.74f, l + w * 0.86f, t + h * 0.74f, paint);
                    break;
                case TYPE_SHUFFLE:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.5f, w * 0.10f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    path.moveTo(l + w * 0.15f, t + h * 0.3f);
                    path.lineTo(l + w * 0.38f, t + h * 0.3f);
                    path.lineTo(l + w * 0.62f, t + h * 0.7f);
                    path.lineTo(l + w * 0.85f, t + h * 0.7f);
                    c.drawPath(path, paint);
                    path.reset();
                    path.moveTo(l + w * 0.15f, t + h * 0.7f);
                    path.lineTo(l + w * 0.38f, t + h * 0.7f);
                    path.lineTo(l + w * 0.62f, t + h * 0.3f);
                    path.lineTo(l + w * 0.85f, t + h * 0.3f);
                    c.drawPath(path, paint);
                    break;
                case TYPE_SEARCH:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.5f, w * 0.12f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    float rad = w * 0.28f;
                    float scx = l + w * 0.42f;
                    float scy = t + h * 0.42f;
                    c.drawCircle(scx, scy, rad, paint);
                    c.drawLine(scx + rad * 0.72f, scy + rad * 0.72f, l + w * 0.86f, t + h * 0.86f, paint);
                    break;
                case TYPE_REPEAT:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.5f, w * 0.11f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeJoin(Paint.Join.ROUND);
                    RectF rf = new RectF(l + w * 0.16f, t + h * 0.24f, r - w * 0.16f, b - h * 0.24f);
                    c.drawRoundRect(rf, w * 0.18f, h * 0.18f, paint);
                    path.moveTo(r - w * 0.34f, t + h * 0.12f);
                    path.lineTo(r - w * 0.18f, t + h * 0.24f);
                    path.lineTo(r - w * 0.34f, t + h * 0.36f);
                    c.drawPath(path, paint);
                    break;
                case TYPE_HEART:
                    path.moveTo(cx, b - h * 0.18f);
                    path.cubicTo(l + w * 0.05f, cy + h * 0.05f, l + w * 0.08f, t + h * 0.12f, cx, t + h * 0.34f);
                    path.cubicTo(r - w * 0.08f, t + h * 0.12f, r - w * 0.05f, cy + h * 0.05f, cx, b - h * 0.18f);
                    path.close();
                    c.drawPath(path, paint);
                    break;
                case TYPE_SETTINGS:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.2f, w * 0.11f));
                    c.drawCircle(cx, cy, w * 0.24f, paint);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    for (int i = 0; i < 8; i++) {
                        double ang = Math.PI * 0.25 * i;
                        float x1 = cx + (float) Math.cos(ang) * w * 0.29f;
                        float y1 = cy + (float) Math.sin(ang) * h * 0.29f;
                        float x2 = cx + (float) Math.cos(ang) * w * 0.42f;
                        float y2 = cy + (float) Math.sin(ang) * h * 0.42f;
                        c.drawLine(x1, y1, x2, y2, paint);
                    }
                    break;
                case TYPE_DOC:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.2f, w * 0.10f));
                    paint.setStrokeJoin(Paint.Join.ROUND);
                    RectF df = new RectF(l + w * 0.18f, t + h * 0.12f, r - w * 0.18f, b - h * 0.12f);
                    c.drawRoundRect(df, w * 0.08f, h * 0.08f, paint);
                    c.drawLine(l + w * 0.32f, t + h * 0.36f, r - w * 0.32f, t + h * 0.36f, paint);
                    c.drawLine(l + w * 0.32f, t + h * 0.54f, r - w * 0.32f, t + h * 0.54f, paint);
                    c.drawLine(l + w * 0.32f, t + h * 0.72f, cx + w * 0.05f, t + h * 0.72f, paint);
                    break;
                case TYPE_NOTE:
                    paint.setStyle(Paint.Style.FILL);
                    c.drawCircle(l + w * 0.34f, b - h * 0.24f, w * 0.15f, paint);
                    c.drawRect(l + w * 0.43f, t + h * 0.18f, l + w * 0.53f, b - h * 0.24f, paint);
                    path.moveTo(l + w * 0.43f, t + h * 0.18f);
                    path.lineTo(r - w * 0.18f, t + h * 0.10f);
                    path.lineTo(r - w * 0.18f, t + h * 0.28f);
                    path.lineTo(l + w * 0.43f, t + h * 0.36f);
                    path.close();
                    c.drawPath(path, paint);
                    break;
                case TYPE_PLAYLIST:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.2f, w * 0.10f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(l + w * 0.14f, t + h * 0.28f, l + w * 0.68f, t + h * 0.28f, paint);
                    c.drawLine(l + w * 0.14f, cy, l + w * 0.62f, cy, paint);
                    c.drawLine(l + w * 0.14f, t + h * 0.72f, l + w * 0.48f, t + h * 0.72f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    path.moveTo(l + w * 0.68f, t + h * 0.54f);
                    path.lineTo(l + w * 0.90f, t + h * 0.67f);
                    path.lineTo(l + w * 0.68f, t + h * 0.80f);
                    path.close();
                    c.drawPath(path, paint);
                    break;
                case TYPE_PLAYLIST_ADD:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.2f, w * 0.10f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(l + w * 0.14f, t + h * 0.28f, l + w * 0.72f, t + h * 0.28f, paint);
                    c.drawLine(l + w * 0.14f, cy, l + w * 0.60f, cy, paint);
                    c.drawLine(l + w * 0.14f, t + h * 0.72f, l + w * 0.48f, t + h * 0.72f, paint);
                    c.drawLine(l + w * 0.74f, t + h * 0.54f, l + w * 0.74f, t + h * 0.84f, paint);
                    c.drawLine(l + w * 0.59f, t + h * 0.69f, l + w * 0.89f, t + h * 0.69f, paint);
                    break;
                case TYPE_PLUS:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.4f, w * 0.12f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    c.drawLine(cx, t + h * 0.18f, cx, b - h * 0.18f, paint);
                    c.drawLine(l + w * 0.18f, cy, r - w * 0.18f, cy, paint);
                    break;
                case TYPE_IMPORT:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.2f, w * 0.11f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeJoin(Paint.Join.ROUND);
                    c.drawLine(cx, t + h * 0.16f, cx, t + h * 0.64f, paint);
                    path.moveTo(cx - w * 0.22f, t + h * 0.46f);
                    path.lineTo(cx, t + h * 0.66f);
                    path.lineTo(cx + w * 0.22f, t + h * 0.46f);
                    c.drawPath(path, paint);
                    c.drawLine(l + w * 0.18f, t + h * 0.82f, r - w * 0.18f, t + h * 0.82f, paint);
                    break;
                case TYPE_ALBUM:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.2f, w * 0.10f));
                    c.drawCircle(cx, cy, Math.min(w, h) * 0.36f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, cy, Math.min(w, h) * 0.11f, paint);
                    break;
                case TYPE_BACK:
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2.4f, w * 0.12f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeJoin(Paint.Join.ROUND);
                    c.drawLine(r - w * 0.18f, cy, l + w * 0.22f, cy, paint);
                    path.moveTo(l + w * 0.44f, t + h * 0.26f);
                    path.lineTo(l + w * 0.20f, cy);
                    path.lineTo(l + w * 0.44f, b - h * 0.26f);
                    c.drawPath(path, paint);
                    break;
                default:
                    break;
            }
        }
    }

    private class ThickProgressDrawable extends Drawable {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float currentFraction = 0.38f;
        private ValueAnimator animator;

        ThickProgressDrawable(int trackColor, int progressColor) {
            bgPaint.setColor(trackColor);
            bgPaint.setStyle(Paint.Style.FILL);
            fgPaint.setColor(progressColor);
            fgPaint.setStyle(Paint.Style.FILL);
        }

        void animateExpanded(boolean expanded) {
            float target = expanded ? 0.90f : 0.38f;
            if (animator != null) {
                animator.cancel();
            }
            animator = ValueAnimator.ofFloat(currentFraction, target);
            animator.setDuration(expanded ? 140 : 180);
            animator.addUpdateListener(a -> {
                currentFraction = (float) a.getAnimatedValue();
                invalidateSelf();
            });
            animator.start();
        }

        @Override
        protected boolean onLevelChange(int level) {
            invalidateSelf();
            return true;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float h = Math.max(dp(8), b.height() * currentFraction);
            float top = b.exactCenterY() - h * 0.5f;
            float bottom = b.exactCenterY() + h * 0.5f;
            float r = h * 0.5f;
            RectF track = new RectF(b.left, top, b.right, bottom);
            canvas.drawRoundRect(track, r, r, bgPaint);

            float pct = Math.max(0f, Math.min(1f, getLevel() / 10000f));
            if (pct > 0f) {
                float right = b.left + (b.width() * pct);
                if (right - b.left < h) {
                    right = Math.min(b.right, b.left + h);
                }
                RectF prog = new RectF(b.left, top, right, bottom);
                canvas.drawRoundRect(prog, r, r, fgPaint);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            bgPaint.setAlpha(alpha);
            fgPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            bgPaint.setColorFilter(cf);
            fgPaint.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
