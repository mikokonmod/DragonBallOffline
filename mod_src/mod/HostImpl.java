package mod;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.EditText;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Vector;
import javax.microedition.util.ContextHolder;
import x.xab6;

/** Phần riêng của bản Android cho menu mới: gọi lại các hàm có sẵn trong AdminMenu + popup lưu/nhập file .nrosav. */
final class HostImpl extends Host implements Runnable {
    private static final String SPEED = "javax.microedition.shell.GameSpeed";
    private static final String SAVE_SUBDIR = "DragonBallOffline";
    private final Object clipLock = new Object();
    private int clipOp;
    private String clipArg;
    private String clipRes;
    private boolean clipOk;
    private boolean clipDone;

    private static void fail(String what, Throwable t) {
        ModLog.logError("HostImpl." + what, t);
        xab6.x3u4("Chưa làm được: " + t.getMessage());
    }

    public Vector bosses(int group) {
        try {
            return AdminMenu.bossRows(group);
        } catch (Throwable t) {
            fail("bosses", t);
            return new Vector();
        }
    }

    public String[] petNames() {
        return AdminMenu.PET_TYPE_NAMES;
    }

    public void goBoss(int id) {
        try {
            AdminMenu.teleportToBoss(id);
        } catch (Throwable t) {
            fail("goBoss", t);
        }
    }

    public void bossPanel(int group) {
        try {
            AdminMenu.openBossListPanel(group == ALL_MINI ? "Mini Boss" : "Boss", group);
        } catch (Throwable t) {
            fail("bossPanel", t);
        }
    }

    public void givePet(int kind) {
        try {
            AdminMenu.givePetByType(kind);
        } catch (Throwable t) {
            fail("givePet", t);
        }
    }

    public void dragonBalls() {
        try {
            AdminMenu.giveDragonBalls();
        } catch (Throwable t) {
            fail("dragonBalls", t);
        }
    }

    public void osinShop() {
        try {
            AdminMenu.openOsinNativeShop();
        } catch (Throwable t) {
            fail("osinShop", t);
        }
    }

    public void lyTieuNuong() {
        try {
            AdminMenu.openLyTieuNuongMenu();
        } catch (Throwable t) {
            fail("lyTieuNuong", t);
        }
    }

    public void keoBuaBao() {
        try {
            AdminMenu.openLtnKbbBetMenu();
        } catch (Throwable t) {
            fail("keoBuaBao", t);
        }
    }

    public void conSo() {
        try {
            AdminMenu.openLtnLuckyNumForm();
        } catch (Throwable t) {
            fail("conSo", t);
        }
    }

    public void chonAi() {
        try {
            AdminMenu.openLtnChonAiDayMenu();
        } catch (Throwable t) {
            fail("chonAi", t);
        }
    }

    public int speed() {
        try {
            return ((Integer) Class.forName(SPEED).getMethod("getMultiplierQuarterUnits").invoke(null)).intValue();
        } catch (Throwable t) {
            return 4;
        }
    }

    public void setSpeed(int quarter) {
        try {
            Class.forName(SPEED).getMethod("setMultiplierQuarterUnits", int.class).invoke(null, Integer.valueOf(quarter));
        } catch (Throwable t) {
            fail("setSpeed", t);
        }
    }

    public boolean unlocked() {
        return AdminMenu.isCheatUnlocked();
    }

    public void lock() {
        AdminMenu.openDisableCheatConfirm();
    }

    private static Context getAndroidContext() {
        try {
            Context ctx = ContextHolder.getActivity();
            if (ctx != null) return ctx;
        } catch (Throwable ignored) {}
        try {
            return ContextHolder.getAppContext();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Activity getAndroidActivity() {
        try {
            return ContextHolder.getActivity();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public boolean hasClipboard() {
        return getAndroidContext() != null;
    }

    private void runClipboardOp() {
        boolean ok = false;
        String res = null;
        try {
            Context ctx = getAndroidContext();
            if (ctx != null) {
                ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    if (clipOp == 1) {
                        cm.setPrimaryClip(ClipData.newPlainText("NRO Save", clipArg == null ? "" : clipArg));
                        ok = true;
                    } else if (clipOp == 2) {
                        ClipData cd = cm.getPrimaryClip();
                        if (cd != null && cd.getItemCount() > 0) {
                            CharSequence cs = cd.getItemAt(0).coerceToText(ctx);
                            if (cs != null) res = cs.toString();
                        }
                        ok = true;
                    }
                }
            }
        } catch (Throwable t) {
            ModLog.logError("HostImpl.clipboard", t);
        }
        synchronized (clipLock) {
            clipOk = ok;
            clipRes = res;
            clipDone = true;
            clipLock.notifyAll();
        }
    }

    public void run() {
        runClipboardOp();
    }

    private boolean invokeClipboard(int op, String arg) {
        if (getAndroidContext() == null) return false;
        synchronized (clipLock) {
            clipOp = op;
            clipArg = arg;
            clipRes = null;
            clipOk = false;
            clipDone = false;
            Looper main = Looper.getMainLooper();
            if (main == null || Looper.myLooper() == main) {
                runClipboardOp();
                return clipOk;
            }
            new Handler(main).post(this);
            long deadline = System.currentTimeMillis() + 800L;
            while (!clipDone) {
                long left = deadline - System.currentTimeMillis();
                if (left <= 0L) break;
                try {
                    clipLock.wait(left);
                } catch (InterruptedException ignored) {
                    break;
                }
            }
            return clipOk;
        }
    }

    public boolean copyText(String s) {
        return invokeClipboard(1, s);
    }

    public String pasteText() {
        invokeClipboard(2, null);
        synchronized (clipLock) {
            return clipRes;
        }
    }

    // ---------------------------------------------------------------- Popup lưu / nhập file .nrosav

    public boolean hasFileDialog() {
        return getAndroidActivity() != null;
    }

    private static String ensureExt(String raw) {
        String name = raw == null ? "save.nrosav" : raw.trim();
        if (name.length() == 0) name = "save.nrosav";
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!name.toLowerCase().endsWith(SaveFile.EXT)) {
            name = name + SaveFile.EXT;
        }
        return name;
    }

    private static File getPublicSaveDir() {
        File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        return new File(dl, SAVE_SUBDIR);
    }

    private static File getAppSaveDir(Context ctx) {
        File base = ctx.getExternalFilesDir("saves");
        if (base == null) base = new File(ctx.getFilesDir(), "saves");
        return base;
    }

    private static String saveToDownloads(Context ctx, String fileName, byte[] data) throws Exception {
        // Android 10+ (API 29+): lưu qua MediaStore vào Downloads/DragonBallOffline/ (không cần xin quyền bộ nhớ)
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
            cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + SAVE_SUBDIR);
            Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri != null) {
                OutputStream os = ctx.getContentResolver().openOutputStream(uri);
                if (os != null) {
                    try {
                        os.write(data);
                        os.flush();
                    } finally {
                        os.close();
                    }
                    return "Downloads/" + SAVE_SUBDIR + "/" + fileName;
                }
            }
        }
        // Android <= 9 hoặc fallback: ghi trực tiếp ra Downloads/DragonBallOffline/
        try {
            File dir = getPublicSaveDir();
            if (dir.exists() || dir.mkdirs()) {
                File out = new File(dir, fileName);
                FileOutputStream fos = new FileOutputStream(out);
                try {
                    fos.write(data);
                    fos.flush();
                } finally {
                    fos.close();
                }
                return out.getAbsolutePath();
            }
        } catch (Throwable ignored) {}
        // Fallback an toàn: thư mục ngoài riêng của app
        File appDir = getAppSaveDir(ctx);
        if (!appDir.exists()) appDir.mkdirs();
        File out = new File(appDir, fileName);
        FileOutputStream fos = new FileOutputStream(out);
        try {
            fos.write(data);
            fos.flush();
        } finally {
            fos.close();
        }
        return out.getAbsolutePath();
    }

    public void exportSaveFile(final String suggestedName, final byte[] data) {
        final Activity act = getAndroidActivity();
        if (act == null || data == null) return;
        act.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    final EditText input = new EditText(act);
                    input.setSingleLine(true);
                    input.setText(suggestedName);
                    int pad = (int) (16 * act.getResources().getDisplayMetrics().density);
                    input.setPadding(pad, pad, pad, pad);

                    new AlertDialog.Builder(act)
                            .setTitle("Xuất save ra file (.nrosav)")
                            .setMessage("File sẽ lưu vào thư mục Downloads/" + SAVE_SUBDIR + "/\n(Không bị xóa khi cập nhật game)")
                            .setView(input)
                            .setPositiveButton("Lưu ngay", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    String fname = ensureExt(input.getText().toString());
                                    try {
                                        String where = saveToDownloads(act, fname, data);
                                        Toast.makeText(act, "Đã lưu: " + where, Toast.LENGTH_LONG).show();
                                        xab6.x3u4("Đã xuất save: " + where);
                                    } catch (Throwable t) {
                                        ModLog.logError("HostImpl.exportSaveFile", t);
                                        Toast.makeText(act, "Lỗi lưu file: " + t.getMessage(), Toast.LENGTH_LONG).show();
                                    }
                                }
                            })
                            .setNegativeButton("Hủy", null)
                            .show();
                } catch (Throwable t) {
                    ModLog.logError("HostImpl.exportDialog", t);
                }
            }
        });
    }

    private static final class SaveEntry {
        final String label;
        final File file;
        final Uri uri;
        final long modified;

        SaveEntry(String label, File file, Uri uri, long modified) {
            this.label = label;
            this.file = file;
            this.uri = uri;
            this.modified = modified;
        }
    }

    private static void collectDir(File dir, String tag, ArrayList<SaveEntry> out) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f != null && f.isFile()) {
                String n = f.getName().toLowerCase();
                if (n.endsWith(SaveFile.EXT) || n.endsWith(".sav") || n.endsWith(".bin")) {
                    out.add(new SaveEntry(f.getName() + " (" + tag + ")", f, null, f.lastModified()));
                }
            }
        }
    }

    private static void collectMediaStore(Context ctx, ArrayList<SaveEntry> out) {
        if (Build.VERSION.SDK_INT < 29) return;
        Cursor cur = null;
        try {
            String[] proj = {
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.RELATIVE_PATH
            };
            String sel = MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?";
            String[] args = { "%" + SAVE_SUBDIR + "%" };
            cur = ctx.getContentResolver().query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    proj, sel, args,
                    MediaStore.MediaColumns.DATE_MODIFIED + " DESC"
            );
            while (cur != null && cur.moveToNext()) {
                long id = cur.getLong(0);
                String name = cur.getString(1);
                long mod = cur.getLong(2) * 1000L;
                if (name == null) continue;
                String low = name.toLowerCase();
                if (low.endsWith(SaveFile.EXT) || low.endsWith(".sav") || low.endsWith(".bin")) {
                    Uri uri = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, String.valueOf(id));
                    out.add(new SaveEntry(name + " (Downloads)", null, uri, mod));
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) cur.close();
        }
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static byte[] loadEntry(Context ctx, SaveEntry e) throws Exception {
        if (e.uri != null) {
            InputStream is = ctx.getContentResolver().openInputStream(e.uri);
            if (is == null) throw new Exception("Không mở được URI");
            try { return readAll(is); } finally { is.close(); }
        }
        FileInputStream fis = new FileInputStream(e.file);
        try { return readAll(fis); } finally { fis.close(); }
    }

    public void importSaveFile() {
        final Activity act = getAndroidActivity();
        if (act == null) return;
        act.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    final ArrayList<SaveEntry> items = new ArrayList<SaveEntry>();
                    collectMediaStore(act, items);
                    collectDir(getPublicSaveDir(), "Downloads", items);
                    collectDir(getAppSaveDir(act), "App", items);
                    // Loại bỏ trùng tên giữa MediaStore và File API trên Android 10+
                    for (int a = 0; a < items.size(); a++) {
                        String la = items.get(a).label;
                        for (int b = items.size() - 1; b > a; b--) {
                            if (la.equals(items.get(b).label)) {
                                items.remove(b);
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        new AlertDialog.Builder(act)
                                .setTitle("Chưa thấy file .nrosav")
                                .setMessage("Hãy chép file .nrosav vào thư mục:\nDownloads/" + SAVE_SUBDIR + "/\nrồi mở lại mục Nhập save.")
                                .setPositiveButton("Đóng", null)
                                .show();
                        return;
                    }

                    Collections.sort(items, new Comparator<SaveEntry>() {
                        @Override
                        public int compare(SaveEntry a, SaveEntry b) {
                            return Long.compare(b.modified, a.modified);
                        }
                    });

                    String[] labels = new String[items.size()];
                    for (int i = 0; i < items.size(); i++) {
                        labels[i] = items.get(i).label;
                    }

                    new AlertDialog.Builder(act)
                            .setTitle("Chọn file save để nhập")
                            .setItems(labels, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    final SaveEntry chosen = items.get(which);
                                    new AlertDialog.Builder(act)
                                            .setTitle("Xác nhận nhập save")
                                            .setMessage("Nhập file:\n" + chosen.label + "\n\nGame sẽ tự lưu dự phòng bản hiện tại rồi thoát. Bạn mở lại game là xong.")
                                            .setPositiveButton("Nhập ngay", new DialogInterface.OnClickListener() {
                                                @Override
                                                public void onClick(DialogInterface d2, int w2) {
                                                    try {
                                                        byte[] bytes = loadEntry(act, chosen);
                                                        SavePage.triggerImportFromFile(bytes);
                                                    } catch (Throwable t) {
                                                        ModLog.logError("HostImpl.importSaveFile", t);
                                                        Toast.makeText(act, "Lỗi đọc file: " + t.getMessage(), Toast.LENGTH_LONG).show();
                                                    }
                                                }
                                            })
                                            .setNegativeButton("Hủy", null)
                                            .show();
                                }
                            })
                            .setNegativeButton("Đóng", null)
                            .show();
                } catch (Throwable t) {
                    ModLog.logError("HostImpl.importDialog", t);
                }
            }
        });
    }
}
