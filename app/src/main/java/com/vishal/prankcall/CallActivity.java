package com.vishal.prankcall;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The fake call itself: a countdown, then a ringing incoming-call screen, then a fake in-call
 * screen with a running timer. Nothing here touches telephony - it is a local screen and sound.
 */
public class CallActivity extends Activity {

    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_NUMBER = "number";
    public static final String EXTRA_PHOTO = "photo";
    public static final String EXTRA_AUDIO = "audio";
    public static final String EXTRA_DELAY = "delay";

    private View countdownState;
    private View incomingState;
    private View inCallState;
    private View btnAnswer;
    private View btnDecline;
    private View btnEnd;
    private View btnMute;
    private View btnSpeaker;
    private View pulse1;
    private View pulse2;
    private TextView tvCountdown;
    private TextView tvState;
    private TextView tvInCallName;
    private TextView tvTimer;
    private TextView tvMuteLabel;
    private TextView tvSpeakerLabel;
    private CircleImageView photoIncoming;
    private CircleImageView photoInCall;
    private TextView initialsIncoming;
    private TextView initialsInCall;
    private ImageView iconMute;

    private MediaPlayer ringPlayer;
    private MediaPlayer voicePlayer;
    private Vibrator vibrator;
    private AudioManager audioManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<ObjectAnimator> animators = new ArrayList<>();

    private boolean answered;
    private boolean muted;
    private boolean speakerOn;
    private int seconds;
    private String callerName = "Unknown";
    private String callerNumber = "";
    private String photoUri;
    private String audioUri;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            seconds++;
            tvTimer.setText(Ui.clock(seconds));
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_call);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }

        countdownState = findViewById(R.id.countdownState);
        incomingState = findViewById(R.id.incomingState);
        inCallState = findViewById(R.id.inCallState);
        btnAnswer = findViewById(R.id.btnAnswer);
        btnDecline = findViewById(R.id.btnDecline);
        btnEnd = findViewById(R.id.btnEnd);
        btnMute = findViewById(R.id.btnMute);
        btnSpeaker = findViewById(R.id.btnSpeaker);
        pulse1 = findViewById(R.id.pulse1);
        pulse2 = findViewById(R.id.pulse2);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvState = findViewById(R.id.tvState);
        tvInCallName = findViewById(R.id.tvInCallName);
        tvTimer = findViewById(R.id.tvTimer);
        tvMuteLabel = findViewById(R.id.tvMuteLabel);
        tvSpeakerLabel = findViewById(R.id.tvSpeakerLabel);
        photoIncoming = findViewById(R.id.photoIncoming);
        photoInCall = findViewById(R.id.photoInCall);
        initialsIncoming = findViewById(R.id.initialsIncoming);
        initialsInCall = findViewById(R.id.initialsInCall);
        iconMute = findViewById(R.id.iconMute);

        Intent intent = getIntent();
        callerName = safe(intent.getStringExtra(EXTRA_NAME), "Unknown");
        callerNumber = safe(intent.getStringExtra(EXTRA_NUMBER), "");
        photoUri = intent.getStringExtra(EXTRA_PHOTO);
        audioUri = intent.getStringExtra(EXTRA_AUDIO);
        int delay = intent.getIntExtra(EXTRA_DELAY, 0);

        ((TextView) findViewById(R.id.tvCallerName)).setText(callerName);
        ((TextView) findViewById(R.id.tvCallerNumber)).setText(callerNumber);
        tvInCallName.setText(callerName);
        initialsIncoming.setText(Ui.initials(callerName));
        initialsInCall.setText(Ui.initials(callerName));
        initialsIncoming.setBackground(Ui.avatar(this, callerName));
        initialsInCall.setBackground(Ui.avatar(this, callerName));

        if (photoUri != null) {
            loadPhoto(Uri.parse(photoUri));
        }

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        btnAnswer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                answer();
            }
        });
        View.OnClickListener hangUp = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hangUp();
            }
        };
        btnDecline.setOnClickListener(hangUp);
        btnEnd.setOnClickListener(hangUp);
        btnMute.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleMute();
            }
        });
        btnSpeaker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleSpeaker();
            }
        });

        if (delay > 0) {
            startCountdown(delay);
        } else {
            startRinging();
        }
    }

    private static String safe(String value, String fallback) {
        return value == null || value.length() == 0 ? fallback : value;
    }

    private void startCountdown(final int secondsLeft) {
        countdownState.setVisibility(View.VISIBLE);
        tvCountdown.setText(String.valueOf(secondsLeft));
        tvCountdown.setAlpha(0f);
        tvCountdown.setScaleX(0.7f);
        tvCountdown.setScaleY(0.7f);
        tvCountdown.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) {
                    return;
                }
                int left = secondsLeft - 1;
                if (left <= 0) {
                    countdownState.animate().alpha(0f).setDuration(180).start();
                    countdownState.setVisibility(View.GONE);
                    startRinging();
                } else {
                    tvCountdown.setText(String.valueOf(left));
                    tvCountdown.setAlpha(0f);
                    tvCountdown.setScaleX(0.7f);
                    tvCountdown.setScaleY(0.7f);
                    tvCountdown.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).start();
                    handler.postDelayed(this, 1000);
                }
            }
        }, 1000);
    }

    private void startRinging() {
        if (answered) {
            return;
        }
        incomingState.setVisibility(View.VISIBLE);
        incomingState.setAlpha(0f);
        incomingState.animate().alpha(1f).setDuration(240).start();
        tvState.setText(R.string.incoming_call);
        tvState.setAlpha(1f);

        Uri ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (ringtone == null) {
            ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        }
        if (ringtone == null) {
            ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        if (ringtone != null) {
            try {
                ringPlayer = new MediaPlayer();
                ringPlayer.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build());
                ringPlayer.setDataSource(this, ringtone);
                ringPlayer.setLooping(true);
                ringPlayer.prepare();
                ringPlayer.start();
            } catch (Exception e) {
                ringPlayer = null;
            }
        }
        startVibration();
        startPulse();
        breathe(btnAnswer);
    }

    private void startVibration() {
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        long[] pattern = {0, 900, 700, 900, 700, 900, 1600};
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        } catch (Exception ignored) {
            // Vibration is a nice-to-have.
        }
    }

    private void startPulse() {
        pulse1.setVisibility(View.VISIBLE);
        pulse2.setVisibility(View.VISIBLE);
        animators.add(pulse(pulse1, 0L));
        animators.add(pulse(pulse2, 900L));
        ObjectAnimator wobble = ObjectAnimator.ofPropertyValuesHolder(tvState,
                PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.45f, 1f));
        wobble.setDuration(1600);
        wobble.setRepeatCount(ValueAnimator.INFINITE);
        wobble.setInterpolator(new LinearInterpolator());
        wobble.start();
        animators.add(wobble);
    }

    private ObjectAnimator pulse(View view, long startDelay) {
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.5f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.5f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.5f, 0f));
        anim.setDuration(1800);
        anim.setStartDelay(startDelay);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.start();
        return anim;
    }

    private void breathe(View view) {
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f));
        anim.setDuration(1100);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.start();
        animators.add(anim);
    }

    private void stopAnimators() {
        for (ObjectAnimator a : animators) {
            try {
                a.cancel();
            } catch (Exception ignored) {
                // already gone
            }
        }
        animators.clear();
    }

    private void answer() {
        if (answered) {
            return;
        }
        answered = true;
        stopRinging();
        stopAnimators();
        incomingState.setVisibility(View.GONE);
        inCallState.setVisibility(View.VISIBLE);
        inCallState.setAlpha(0f);
        inCallState.animate().alpha(1f).setDuration(220).start();
        tvTimer.setText(Ui.clock(0));
        handler.postDelayed(ticker, 1000);
        startVoice();
    }

    private void startVoice() {
        if (audioUri == null) {
            return;
        }
        try {
            voicePlayer = new MediaPlayer();
            voicePlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            voicePlayer.setDataSource(this, Uri.parse(audioUri));
            voicePlayer.setLooping(true);
            voicePlayer.prepare();
            voicePlayer.setVolume(muted ? 0f : 1f, muted ? 0f : 1f);
            voicePlayer.start();
        } catch (Exception e) {
            voicePlayer = null;
            Toast.makeText(this, R.string.err_audio, Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleMute() {
        muted = !muted;
        btnMute.setSelected(muted);
        tvMuteLabel.setText(muted ? R.string.unmute : R.string.mute);
        iconMute.setImageResource(muted ? R.drawable.ic_mic_off : R.drawable.ic_mic);
        iconMute.setColorFilter(muted ? 0xFF0B1220 : 0xFFFFFFFF);
        if (voicePlayer != null) {
            voicePlayer.setVolume(muted ? 0f : 1f, muted ? 0f : 1f);
        }
    }

    @SuppressWarnings("deprecation")
    private void toggleSpeaker() {
        speakerOn = !speakerOn;
        btnSpeaker.setSelected(speakerOn);
        tvSpeakerLabel.setText(speakerOn ? R.string.speaker_off : R.string.speaker);
        ImageView icon = findViewById(R.id.iconSpeaker);
        icon.setColorFilter(speakerOn ? 0xFF0B1220 : 0xFFFFFFFF);
        if (audioManager != null) {
            try {
                audioManager.setSpeakerphoneOn(speakerOn);
            } catch (Exception ignored) {
                // Some devices refuse this; the toggle is still visible.
            }
        }
    }

    private void stopRinging() {
        if (ringPlayer != null) {
            try {
                ringPlayer.stop();
            } catch (Exception ignored) {
                // already stopped
            }
            ringPlayer.release();
            ringPlayer = null;
        }
        if (vibrator != null) {
            try {
                vibrator.cancel();
            } catch (Exception ignored) {
                // nothing to cancel
            }
        }
    }

    private void hangUp() {
        stopRinging();
        stopAnimators();
        handler.removeCallbacksAndMessages(null);
        if (voicePlayer != null) {
            try {
                voicePlayer.stop();
            } catch (Exception ignored) {
                // already stopped
            }
            voicePlayer.release();
            voicePlayer = null;
        }
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    public void onBackPressed() {
        hangUp();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopRinging();
        stopAnimators();
        handler.removeCallbacksAndMessages(null);
        if (voicePlayer != null) {
            try {
                voicePlayer.stop();
            } catch (Exception ignored) {
                // already stopped
            }
            voicePlayer.release();
            voicePlayer = null;
        }
    }

    private void loadPhoto(final Uri uri) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                Bitmap bm = null;
                try {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    InputStream in = getContentResolver().openInputStream(uri);
                    BitmapFactory.decodeStream(in, null, bounds);
                    if (in != null) {
                        in.close();
                    }
                    int sample = 1;
                    while (bounds.outWidth / (sample * 2) >= 400 && bounds.outHeight / (sample * 2) >= 400) {
                        sample *= 2;
                    }
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = sample;
                    InputStream in2 = getContentResolver().openInputStream(uri);
                    bm = BitmapFactory.decodeStream(in2, null, opts);
                    if (in2 != null) {
                        in2.close();
                    }
                } catch (Exception ignored) {
                    bm = null;
                }
                final Bitmap bitmap = bm;
                if (bitmap == null) {
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        photoIncoming.setBitmap(bitmap);
                        photoInCall.setBitmap(bitmap);
                        photoIncoming.setVisibility(View.VISIBLE);
                        photoInCall.setVisibility(View.VISIBLE);
                        initialsIncoming.setVisibility(View.GONE);
                        initialsInCall.setVisibility(View.GONE);
                    }
                });
            }
        }).start();
    }
}
