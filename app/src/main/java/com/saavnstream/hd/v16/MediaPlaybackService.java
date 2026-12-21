package com.saavnstream.hd.v16;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import androidx.core.app.NotificationCompat;

public class MediaPlaybackService extends Service {
    public static final String CHANNEL_ID = "saavnstream_playback_channel";
    public static final int NOTIF_ID = 101;
    public static final String ACTION_START = "com.saavnstream.hd.v16.START";
    public static final String ACTION_STOP = "com.saavnstream.hd.v16.STOP";
    public static final String ACTION_NEXT = "com.saavnstream.hd.v16.NEXT";
    public static final String ACTION_PREV = "com.saavnstream.hd.v16.PREV";
    public static final String ACTION_TOGGLE = "com.saavnstream.hd.v16.TOGGLE";

    private MediaSessionCompat mediaSession;
    private PowerManager.WakeLock wakeLock;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        mediaSession = new MediaSessionCompat(this, "SaavnStreamSession");
        mediaSession.setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS |
                MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
        );
        mediaSession.setCallback(new MediaSessionCompat.Callback() {
            @Override
            public void onPlay() {
                updatePlaybackState(PlaybackStateCompat.STATE_PLAYING);
                sendControlBroadcast(ACTION_START);
            }

            @Override
            public void onPause() {
                updatePlaybackState(PlaybackStateCompat.STATE_PAUSED);
                sendControlBroadcast(ACTION_STOP);
            }

            @Override
            public void onSkipToNext() {
                sendControlBroadcast(ACTION_NEXT);
            }

            @Override
            public void onSkipToPrevious() {
                sendControlBroadcast(ACTION_PREV);
            }
        });
        mediaSession.setActive(true);
        updatePlaybackState(PlaybackStateCompat.STATE_PLAYING);

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SaavnStream:AudioWakeLock");
            wakeLock.setReferenceCounted(false);
        }
    }

    private void sendControlBroadcast(String action) {
        Intent i = new Intent(action);
        i.setPackage(getPackageName());
        sendBroadcast(i);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = (intent != null) ? intent.getAction() : null;

        if (ACTION_STOP.equals(action)) {
            updatePlaybackState(PlaybackStateCompat.STATE_PAUSED);
            releaseWakeLock();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_NEXT.equals(action)) {
            sendControlBroadcast(ACTION_NEXT);
            return START_STICKY;
        }

        if (ACTION_PREV.equals(action)) {
            sendControlBroadcast(ACTION_PREV);
            return START_STICKY;
        }

        if (ACTION_TOGGLE.equals(action)) {
            sendControlBroadcast(ACTION_START);
            return START_STICKY;
        }

        String title = (intent != null && intent.getStringExtra("title") != null)
                ? intent.getStringExtra("title") : "SaavnStream HD v16";
        String artist = (intent != null && intent.getStringExtra("artist") != null)
                ? intent.getStringExtra("artist") : "Background Audio Active";

        updatePlaybackState(PlaybackStateCompat.STATE_PLAYING);
        acquireWakeLock();
        startForeground(NOTIF_ID, buildNotification(title, artist, true));
        return START_STICKY;
    }

    private PendingIntent actionPendingIntent(String action, int requestCode) {
        Intent i = new Intent(this, MediaPlaybackService.class);
        i.setAction(action);
        return PendingIntent.getService(
                this,
                requestCode,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private Notification buildNotification(String title, String artist, boolean isPlaying) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Action prevAction = new NotificationCompat.Action(
                android.R.drawable.ic_media_previous, "Previous", actionPendingIntent(ACTION_PREV, 11)
        );
        NotificationCompat.Action playPauseAction = new NotificationCompat.Action(
                isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                isPlaying ? "Pause" : "Play",
                actionPendingIntent(isPlaying ? ACTION_STOP : ACTION_TOGGLE, 12)
        );
        NotificationCompat.Action nextAction = new NotificationCompat.Action(
                android.R.drawable.ic_media_next, "Next", actionPendingIntent(ACTION_NEXT, 13)
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(artist)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(contentIntent)
                .addAction(prevAction)
                .addAction(playPauseAction)
                .addAction(nextAction)
                .setStyle(new androidx.media.app.NotificationCompat.MediaStyle()
                        .setMediaSession(mediaSession.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build();
    }

    private void updatePlaybackState(int state) {
        if (mediaSession == null) return;
        PlaybackStateCompat playbackState = new PlaybackStateCompat.Builder()
                .setActions(
                        PlaybackStateCompat.ACTION_PLAY |
                        PlaybackStateCompat.ACTION_PAUSE |
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT |
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS |
                        PlaybackStateCompat.ACTION_STOP
                )
                .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                .build();
        mediaSession.setPlaybackState(playbackState);
    }

    private void acquireWakeLock() {
        try {
            if (wakeLock != null && !wakeLock.isHeld()) {
                wakeLock.acquire(6 * 60 * 60 * 1000L);
            }
        } catch (Exception ignored) {}
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Exception ignored) {}
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "SaavnStream Background Playback",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        releaseWakeLock();
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
