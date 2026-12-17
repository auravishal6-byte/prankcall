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
import android.telephony.TelephonyManager;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The fake call itself: a countdown, then a ringing incoming-call screen, then a fake in-call
 * screen with a running timer. Nothing here touches telephony - it is a local screen and sound.
 * The look follows his Vivo dialer: yellow band with the number, grey panel with the controls.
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
    private TextView tvCountdown;
    private TextView tvClock;
    private TextView tvNumber;
    private TextView tvSub;
    private TextView tvSimLine;
    private TextView tvTimer;
    private TextView tvMuteLabel;
    private CircleImageView photoAvatar;
    private TextView initialsAvatar;
    private ImageView iconMute;
    private ImageView iconSpeaker;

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
    private int iconColor;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            seconds++;
            tvTimer.setText("· " + Ui.clock(seconds));
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            tvClock.setText(new SimpleDateFormat("h:mm", Locale.US).format(new Date()));
            handler.postDelayed(this, 30000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_call);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }

        iconColor = getResources().getColor(R.color.call_icon, getTheme());

        CallBackdrop backdrop = findViewById(R.id.backdrop);
        backdrop.setColors(getResources().getColor(R.color.call_band, getTheme()),
                getResources().getColor(R.color.call_panel, getTheme()));

        countdownState = findViewById(R.id.countdownState);
        incomingState = findViewById(R.id.incomingState);
        inCallState = findViewById(R.id.inCallState);
        btnAnswer = findViewById(R.id.btnAnswer);
        btnDecline = findViewById(R.id.btnDecline);
        btnEnd = findViewById(R.id.btnEnd);
        btnMute = findViewById(R.id.btnMute);
        btnSpeaker = findViewById(R.id.btnSpeaker);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvClock = findViewById(R.id.tvClock);
        tvNumber = findViewById(R.id.tvNumber);
        tvSub = findViewById(R.id.tvSub);
        tvSimLine = findViewById(R.id.tvSimLine);
        tvTimer = findViewById(R.id.tvTimer);
        tvMuteLabel = findViewById(R.id.tvMuteLabel);
        photoAvatar = findViewById(R.id.photoAvatar);
        initialsAvatar = findViewById(R.id.initialsAvatar);
        iconMute = findViewById(R.id.iconMute);
        iconSpeaker = findViewById(R.id.iconSpeaker);

        Intent intent = getIntent();
        callerName = safe(intent.getStringExtra(EXTRA_NAME), "Unknown");
        callerNumber = safe(intent.getStringExtra(EXTRA_NUMBER), "");
        photoUri = intent.getStringExtra(EXTRA_PHOTO);
        audioUri = intent.getStringExtra(EXTRA_AUDIO);
        int delay = intent.getIntExtra(EXTRA_DELAY, 0);

        tvNumber.setText(displayNumber(callerNumber));
        tvSub.setText(subLine(callerNumber));
        tvSimLine.setText(getString(R.string.sim_ringing));
        initialsAvatar.setText(Ui.initials(callerName));
        initialsAvatar.setBackground(Ui.avatar(this, callerName));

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

        tvClock.setText(new SimpleDateFormat("h:mm", Locale.US).format(new Date()));
        handler.postDelayed(clockTicker, 30000);

        if (delay > 0) {
            startCountdown(delay);
        } else {
            startRinging();
        }
    }

    private static String safe(String value, String fallback) {
        return value == null || value.length() == 0 ? fallback : value;
    }

    /** "+918871839311" style: digits only, with the country code kept in front. */
    private static String displayNumber(String raw) {
        String digits = raw.replaceAll("[^0-9+]", "");
        if (digits.length() == 0) {
            return raw;
        }
        return digits.startsWith("+") ? digits : "+" + digits;
    }

    /** "+91 88718 39311   Carrier" line, like the dialer shows under the number. */
    private String subLine(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        String pretty;
        if (digits.length() == 10) {
            pretty = "+91 " + digits.substring(0, 5) + " " + digits.substring(5);
        } else if (digits.length() == 12 && digits.startsWith("91")) {
            pretty = "+91 " + digits.substring(2, 7) + " " + digits.substring(7);
        } else if (digits.length() == 11 && digits.startsWith("0")) {
            pretty = "+91 " + digits.substring(1, 6) + " " + digits.substring(6);
        } else {
            pretty = displayNumber(raw);
        }
        return pretty + "   " + carrierName();
    }

    /** The SIM's own carrier name needs no permission; falls back to a plain label. */
    private String carrierName() {
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null) {
                String name = tm.getSimOperatorName();
                if (name != null && name.trim().length() > 0) {
                    return name.trim();
                }
            }
        } catch (Exception ignored) {
            // fall through to the plain label
        }
        return getString(R.string.carrier_fallback);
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
        tvSimLine.setText(getString(R.string.sim_label));
        tvTimer.setVisibility(View.VISIBLE);
        tvTimer.setText("· " + Ui.clock(0));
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
        tvMuteLabel.setText(muted ? R.string.unmute : R.string.mute);
        iconMute.setImageResource(muted ? R.drawable.ic_mic_off : R.drawable.ic_mic);
        iconMute.setColorFilter(muted ? 0xFFEF4444 : iconColor);
        if (voicePlayer != null) {
            voicePlayer.setVolume(muted ? 0f : 1f, muted ? 0f : 1f);
        }
    }

    @SuppressWarnings("deprecation")
    private void toggleSpeaker() {
        speakerOn = !speakerOn;
        iconSpeaker.setColorFilter(speakerOn ? 0xFF22C55E : iconColor);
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
                        photoAvatar.setBitmap(bitmap);
                        photoAvatar.setVisibility(View.VISIBLE);
                        initialsAvatar.setVisibility(View.GONE);
                    }
                });
            }
        }).start();
    }
}
