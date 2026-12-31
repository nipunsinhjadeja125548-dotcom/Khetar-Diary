package com.khetardiary.app.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.khetardiary.app.R;
import com.khetardiary.app.data.Crop;
import com.khetardiary.app.data.PhotoItem;
import com.khetardiary.app.data.PhotoNote;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Dates;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.SimpleAdapter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Crop photo notes (disease / pest observations) with camera and gallery attachment. */
public class PhotoNotesActivity extends BaseActivity {

    public static final String EXTRA_CROP_ID = "cropId";

    private static final int REQ_CAPTURE = 301;
    private static final int REQ_PICK = 302;

    private View cropSelectorBox;
    private MaterialAutoCompleteTextView actPhotoCrop;
    private SimpleAdapter<PhotoItem> adapter;
    private RecyclerView rvPhotos;
    private View emptyView;
    private TextView tvEmpty;

    private final List<Crop> crops = new ArrayList<>();
    private int selectedCropId = 0;
    private int prefillCropId = 0;
    private LruCache<String, Bitmap> thumbCache;

    // Active "add photo note" dialog state
    private AlertDialog photoDialog;
    private String pendingPhotoPath;
    private String capturePhotoPath;
    private boolean photoDialogSaved;
    private ImageView ivDialogPhoto;
    private TextView tvDialogPhotoHint;
    private TextInputLayout tilDialogNote;
    private EditText etDialogNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_notes);
        setupToolbar();

        prefillCropId = getIntent().getIntExtra(EXTRA_CROP_ID, 0);

        cropSelectorBox = findViewById(R.id.cropSelectorBox);
        actPhotoCrop = findViewById(R.id.actPhotoCrop);
        rvPhotos = findViewById(R.id.rvPhotos);
        emptyView = findViewById(R.id.emptyView);
        tvEmpty = findViewById(R.id.tvEmpty);

        thumbCache = new LruCache<String, Bitmap>(8 * 1024) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return Math.max(1, value.getByteCount() / 1024);
            }
        };

        actPhotoCrop.setInputType(InputType.TYPE_NULL);
        actPhotoCrop.setOnItemClickListener((p, v, pos, id) -> {
            if (pos >= 0 && pos < crops.size()) {
                selectedCropId = crops.get(pos).id;
                load();
            }
        });

        rvPhotos.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new SimpleAdapter<>(R.layout.item_photo_note, this::bindPhoto);
        rvPhotos.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(v -> openAddDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        final int wantCrop = selectedCropId != 0 ? selectedCropId : prefillCropId;
        Bg.io(() -> {
            List<Crop> cs = dao.getAllCropsPlain();
            int resolved = 0;
            for (Crop c : cs) {
                if (c.id == wantCrop) resolved = c.id;
            }
            if (resolved == 0 && !cs.isEmpty()) resolved = cs.get(0).id;
            final int fResolved = resolved;
            List<PhotoItem> items = resolved == 0
                    ? new ArrayList<>() : dao.getPhotoItemsByCrop(resolved);
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (cs.isEmpty()) {
                    toast(R.string.photos_no_crop);
                    finish();
                    return;
                }
                crops.clear();
                crops.addAll(cs);
                selectedCropId = fResolved;
                prefillCropId = 0;

                List<String> labels = new ArrayList<>();
                int selIdx = 0;
                for (int i = 0; i < cs.size(); i++) {
                    labels.add(cs.get(i).name);
                    if (cs.get(i).id == fResolved) selIdx = i;
                }
                actPhotoCrop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
                if (!labels.isEmpty()) actPhotoCrop.setText(labels.get(selIdx), false);

                adapter.submit(items);
                boolean empty = items.isEmpty();
                emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
                rvPhotos.setVisibility(empty ? View.GONE : View.VISIBLE);
                tvEmpty.setText(R.string.photos_empty);
            });
        });
    }

    private static Bitmap decodeSampled(String path, int reqPx) {
        if (path == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= reqPx && bounds.outHeight / (sample * 2) >= reqPx) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Exception e) {
            return null;
        }
    }

    private void bindPhoto(View v, PhotoItem item, int position) {
        ImageView ivPhoto = v.findViewById(R.id.ivPhoto);
        TextView tvNote = v.findViewById(R.id.tvNote);
        TextView tvDate = v.findViewById(R.id.tvDate);
        View btnDelete = v.findViewById(R.id.btnDelete);

        final PhotoNote p = item.photo;
        tvNote.setText(p.note);
        String dateText = Fmt.date(p.date);
        if (!Fmt.isBlank(item.cropName)) dateText += " · " + item.cropName;
        tvDate.setText(dateText);

        final String path = p.photoPath;
        ivPhoto.setTag(path);
        Bitmap cached = path == null ? null : thumbCache.get(path);
        if (cached != null) {
            ivPhoto.setImageBitmap(cached);
        } else {
            ivPhoto.setImageDrawable(null);
            if (path != null) {
                Bg.io(() -> {
                    File f = new File(path);
                    Bitmap bm = f.exists() ? decodeSampled(path, 320) : null;
                    if (bm != null) thumbCache.put(path, bm);
                    Bg.ui(() -> {
                        if (path.equals(ivPhoto.getTag()) && bm != null) {
                            ivPhoto.setImageBitmap(bm);
                        }
                    });
                });
            }
        }

        btnDelete.setOnClickListener(x ->
                confirm(R.string.photo_delete_title, R.string.cannot_undo, () ->
                        Bg.io(() -> {
                            PhotoNote dbPhoto = dao.getPhoto(p.id);
                            if (dbPhoto != null) dao.deletePhoto(dbPhoto);
                            if (p.photoPath != null) {
                                File f = new File(p.photoPath);
                                if (f.exists()) f.delete();
                            }
                            thumbCache.remove(p.photoPath);
                            Bg.ui(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                toast(R.string.deleted);
                                load();
                            });
                        })));
    }

    // ------------------------------------------------------------------ Add photo note dialog

    private void openAddDialog() {
        if (selectedCropId == 0 || crops.isEmpty()) {
            toast(R.string.photos_no_crop);
            return;
        }
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_photo_note, null);
        ivDialogPhoto = view.findViewById(R.id.ivDialogPhoto);
        tvDialogPhotoHint = view.findViewById(R.id.tvDialogPhotoHint);
        btnFrom(view, R.id.btnTakePhoto).setOnClickListener(v -> launchCamera());
        btnFrom(view, R.id.btnPickGallery).setOnClickListener(v -> launchGallery());

        EditText etDate = view.findViewById(R.id.etDialogDate);
        tilDialogNote = view.findViewById(R.id.tilDialogNote);
        etDialogNote = view.findViewById(R.id.etDialogNote);

        final long[] photoDate = {Dates.today()};
        etDate.setText(Fmt.date(photoDate[0]));
        etDate.setOnClickListener(v -> Dates.pickDate(this, photoDate[0], ms -> {
            photoDate[0] = Dates.normalize(ms);
            etDate.setText(Fmt.date(photoDate[0]));
        }));

        pendingPhotoPath = null;
        capturePhotoPath = null;
        photoDialogSaved = false;
        refreshPhotoHint();

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.photo_add)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.photo_save, null)
                .create();
        photoDialog = dialog;
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> savePhotoNote(dialog, photoDate[0])));
        dialog.setOnDismissListener(d -> {
            if (photoDialog == dialog) photoDialog = null;
            if (!photoDialogSaved && pendingPhotoPath != null) {
                File f = new File(pendingPhotoPath);
                if (f.exists()) f.delete();
            }
            if (capturePhotoPath != null) {
                File f = new File(capturePhotoPath);
                if (f.exists()) f.delete();
            }
            pendingPhotoPath = null;
            capturePhotoPath = null;
            ivDialogPhoto = null;
            tvDialogPhotoHint = null;
            tilDialogNote = null;
            etDialogNote = null;
        });
        dialog.show();
    }

    private static MaterialButton btnFrom(View root, int id) {
        return root.findViewById(id);
    }

    private void savePhotoNote(AlertDialog dialog, long photoDate) {
        if (pendingPhotoPath == null || !new File(pendingPhotoPath).exists()) {
            toast(R.string.photo_required);
            tvDialogPhotoHint.setText(R.string.photo_required);
            return;
        }
        String note = Fmt.clean(etDialogNote.getText().toString());
        if (note.isEmpty()) {
            tilDialogNote.setError(getString(R.string.photo_note_required));
            etDialogNote.requestFocus();
            return;
        }
        final PhotoNote p = new PhotoNote();
        p.cropId = selectedCropId;
        p.photoPath = pendingPhotoPath;
        p.note = note;
        p.date = photoDate;

        photoDialogSaved = true; // keep the photo file when the dialog dismisses
        Bg.io(() -> {
            dao.insertPhoto(p);
            Bg.ui(() -> {
                if (dialog.isShowing()) dialog.dismiss();
                if (isFinishing() || isDestroyed()) return;
                toast(R.string.photo_saved);
                load();
            });
        });
    }

    private void refreshPhotoHint() {
        if (ivDialogPhoto == null || tvDialogPhotoHint == null) return;
        if (pendingPhotoPath == null) {
            ivDialogPhoto.setImageDrawable(null);
            ivDialogPhoto.setVisibility(View.GONE);
            tvDialogPhotoHint.setVisibility(View.VISIBLE);
            tvDialogPhotoHint.setText(R.string.photo_tap_hint);
            return;
        }
        final String path = pendingPhotoPath;
        ivDialogPhoto.setTag(path);
        Bg.io(() -> {
            Bitmap bm = decodeSampled(path, 480);
            Bg.ui(() -> {
                if (ivDialogPhoto != null && path.equals(ivDialogPhoto.getTag()) && bm != null) {
                    ivDialogPhoto.setImageBitmap(bm);
                    ivDialogPhoto.setVisibility(View.VISIBLE);
                    tvDialogPhotoHint.setVisibility(View.GONE);
                }
            });
        });
    }

    private void replacePendingPhoto(String newPath) {
        if (pendingPhotoPath != null && !pendingPhotoPath.equals(newPath)) {
            File old = new File(pendingPhotoPath);
            if (old.exists()) old.delete();
        }
        pendingPhotoPath = newPath;
        refreshPhotoHint();
    }

    private File newPhotoFile() {
        File dir = new File(getFilesDir(), "photos");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "photo_" + System.currentTimeMillis() + ".jpg");
    }

    private void launchCamera() {
        File file = newPhotoFile();
        capturePhotoPath = file.getAbsolutePath();
        try {
            Uri uri = FileProvider.getUriForFile(this, FILE_PROVIDER_AUTHORITY, file);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (i.resolveActivity(getPackageManager()) == null) {
                toast(R.string.photo_camera_error);
                deleteCaptureFile();
                return;
            }
            startActivityForResult(i, REQ_CAPTURE);
        } catch (Exception e) {
            toast(R.string.photo_camera_error);
            deleteCaptureFile();
        }
    }

    private void deleteCaptureFile() {
        if (capturePhotoPath != null) {
            File f = new File(capturePhotoPath);
            if (f.exists()) f.delete();
        }
        capturePhotoPath = null;
    }

    private void launchGallery() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, getString(R.string.photo_gallery)), REQ_PICK);
        } catch (Exception e) {
            toast(R.string.photo_load_error);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_CAPTURE) {
            String path = capturePhotoPath;
            capturePhotoPath = null;
            if (resultCode == Activity.RESULT_OK && path != null) {
                File f = new File(path);
                if (f.exists() && f.length() > 0 && photoDialog != null) {
                    replacePendingPhoto(path);
                } else {
                    if (f.exists()) f.delete();
                    toast(R.string.photo_camera_error);
                }
            } else if (path != null) {
                File f = new File(path);
                if (f.exists()) f.delete();
            }
            return;
        }

        if (requestCode == REQ_PICK) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
            final Uri uri = data.getData();
            final File target = newPhotoFile();
            Bg.io(() -> {
                boolean ok = false;
                try (InputStream in = getContentResolver().openInputStream(uri);
                     FileOutputStream out = new FileOutputStream(target)) {
                    if (in != null) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                        ok = target.length() > 0;
                    }
                } catch (Exception e) {
                    ok = false;
                }
                final boolean fOk = ok;
                Bg.ui(() -> {
                    if (isFinishing() || isDestroyed()) {
                        target.delete();
                        return;
                    }
                    if (fOk && photoDialog != null) {
                        replacePendingPhoto(target.getAbsolutePath());
                    } else {
                        target.delete();
                        if (!fOk) toast(R.string.photo_load_error);
                    }
                });
            });
        }
    }

    @Override
    protected void onDestroy() {
        if (photoDialog != null && photoDialog.isShowing()) photoDialog.dismiss();
        super.onDestroy();
    }
}
