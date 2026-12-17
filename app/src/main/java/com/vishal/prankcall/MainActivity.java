package com.vishal.prankcall;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.CycleInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;

public class MainActivity extends Activity {

    private static final int REQ_PHOTO = 1101;
    private static final int REQ_AUDIO = 1102;

    private EditText etName;
    private EditText etNumber;
    private EditText etCustom;
    private TextView[] chips;
    private int selectedDelay = 0;
    private Uri photoUri;
    private Uri audioUri;
    private CircleImageView avatarImage;
    private TextView avatarInitials;
    private TextView tvAudioName;
    private View btnClearAudio;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = getSharedPreferences("prankcall", MODE_PRIVATE);

        etName = findViewById(R.id.etName);
        etNumber = findViewById(R.id.etNumber);
        etCustom = findViewById(R.id.etCustom);
        avatarImage = findViewById(R.id.avatarImage);
        avatarInitials = findViewById(R.id.avatarInitials);
        tvAudioName = findViewById(R.id.tvAudioName);
        btnClearAudio = findViewById(R.id.btnClearAudio);

        etName.setText(prefs.getString("name", ""));
        etNumber.setText(prefs.getString("number", ""));
        updateInitials();

        int[] ids = {R.id.chipNow, R.id.chip5, R.id.chip10, R.id.chip30, R.id.chipCustom};
        chips = new TextView[ids.length];
        for (int i = 0; i < ids.length; i++) {
            final int index = i;
            chips[i] = findViewById(ids[i]);
            chips[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectDelay(index);
                }
            });
        }
        selectDelay(0);

        etName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateInitials();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        View.OnClickListener pickPhoto = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickPhoto();
            }
        };
        findViewById(R.id.avatarWrap).setOnClickListener(pickPhoto);
        findViewById(R.id.btnPickPhoto).setOnClickListener(pickPhoto);

        findViewById(R.id.btnPickAudio).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickAudio();
            }
        });
        btnClearAudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                audioUri = null;
                tvAudioName.setText(R.string.audio_none);
                btnClearAudio.setVisibility(View.GONE);
            }
        });

        final View btnStart = findViewById(R.id.btnStart);
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startPrank();
            }
        });
        btnStart.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                }
                return false;
            }
        });

        int[] enter = {R.id.heroCard, R.id.fieldsCard, R.id.btnStart, R.id.disclaimerCard};
        for (int i = 0; i < enter.length; i++) {
            View v = findViewById(enter[i]);
            v.setAlpha(0f);
            v.setTranslationY(Ui.dp(this, 18));
            v.animate().alpha(1f).translationY(0f).setStartDelay(70L * i)
                    .setDuration(300).setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void selectDelay(int index) {
        selectedDelay = index;
        for (int i = 0; i < chips.length; i++) {
            chips[i].setSelected(i == index);
        }
        etCustom.setVisibility(index == 4 ? View.VISIBLE : View.GONE);
        if (index == 4) {
            etCustom.requestFocus();
        }
    }

    private void updateInitials() {
        String name = etName.getText().toString();
        avatarInitials.setText(Ui.initials(name));
        avatarInitials.setBackground(Ui.avatar(this, name));
    }

    private void pickPhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        try {
            startActivityForResult(intent, REQ_PHOTO);
        } catch (Exception e) {
            toast(getString(R.string.err_no_picker));
        }
    }

    private void pickAudio() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        try {
            startActivityForResult(intent, REQ_AUDIO);
        } catch (Exception e) {
            toast(getString(R.string.err_no_picker));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
            // Not every provider hands out persistable grants; the session grant still works.
        }
        if (requestCode == REQ_PHOTO) {
            photoUri = uri;
            loadAvatar(uri);
        } else if (requestCode == REQ_AUDIO) {
            audioUri = uri;
            tvAudioName.setText(displayName(uri));
            btnClearAudio.setVisibility(View.VISIBLE);
        }
    }

    private void loadAvatar(final Uri uri) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap bm = decode(uri, 512);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (bm != null) {
                            avatarImage.setBitmap(bm);
                            avatarImage.setVisibility(View.VISIBLE);
                            avatarInitials.setVisibility(View.GONE);
                            avatarImage.setAlpha(0f);
                            avatarImage.animate().alpha(1f).setDuration(260).start();
                        }
                    }
                });
            }
        }).start();
    }

    private Bitmap decode(Uri uri, int target) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in = getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, bounds);
            if (in != null) {
                in.close();
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            InputStream in2 = getContentResolver().openInputStream(uri);
            Bitmap bm = BitmapFactory.decodeStream(in2, null, opts);
            if (in2 != null) {
                in2.close();
            }
            return bm;
        } catch (Exception e) {
            return null;
        }
    }

    private String displayName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String n = c.getString(idx);
                    if (n != null && n.length() > 0) {
                        return n;
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through to the path segment
        } finally {
            if (c != null) {
                c.close();
            }
        }
        String last = uri.getLastPathSegment();
        return last == null ? getString(R.string.audio_picked) : last;
    }

    private void startPrank() {
        String name = etName.getText().toString().trim();
        String number = etNumber.getText().toString().trim();
        if (name.length() == 0) {
            shake(etName);
            toast(getString(R.string.err_name));
            return;
        }
        if (number.length() == 0) {
            number = getString(R.string.unknown_number);
        }
        int delay;
        if (selectedDelay == 4) {
            String raw = etCustom.getText().toString().trim();
            int v = 5;
            if (raw.length() > 0) {
                try {
                    v = Integer.parseInt(raw);
                } catch (NumberFormatException e) {
                    v = 5;
                }
            }
            if (v < 1) {
                v = 1;
            }
            if (v > 600) {
                v = 600;
            }
            delay = v;
        } else if (selectedDelay == 0) {
            delay = 0;
        } else if (selectedDelay == 1) {
            delay = 5;
        } else if (selectedDelay == 2) {
            delay = 10;
        } else {
            delay = 30;
        }

        prefs.edit().putString("name", name).putString("number", number).apply();

        Intent intent = new Intent(this, CallActivity.class);
        intent.putExtra(CallActivity.EXTRA_NAME, name);
        intent.putExtra(CallActivity.EXTRA_NUMBER, number);
        intent.putExtra(CallActivity.EXTRA_DELAY, delay);
        if (photoUri != null) {
            intent.putExtra(CallActivity.EXTRA_PHOTO, photoUri.toString());
        }
        if (audioUri != null) {
            intent.putExtra(CallActivity.EXTRA_AUDIO, audioUri.toString());
        }
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void shake(View v) {
        v.animate().translationX(0f).setDuration(260)
                .setInterpolator(new CycleInterpolator(3f)).start();
        v.setTranslationX(Ui.dp(this, 8));
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
