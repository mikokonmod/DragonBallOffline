package mod;

import java.util.Vector;
import x.*;

/** Popup chọn thư mục / file ngay trong game cho bản J2ME (dùng JSR-75 FileConnection). */
public final class SaveFilePage extends Page {
   public static final int MODE_EXPORT = 1;
   public static final int MODE_IMPORT = 2;

   private final int mode;
   private String dir; // null = đang xem danh sách ổ đĩa / thư mục gốc
   private Vector entries = new Vector();
   private byte[] exportData;
   private String suggestedName;
   private boolean loading;

   public SaveFilePage(int mode, String suggestedName, byte[] exportData) {
      this.mode = mode;
      this.suggestedName = suggestedName;
      this.exportData = exportData;
      refresh();
   }

   private void refresh() {
      this.entries = new Vector();
      if (Host.it == null || !Host.it.hasFs()) {
         return;
      }
      Vector raw = this.dir == null ? Host.it.listRoots() : Host.it.listDir(this.dir);
      if (raw == null) {
         return;
      }
      // Đưa thư mục lên trước, file .nrosav xuống sau
      Vector files = new Vector();
      for (int i = 0; i < raw.size(); i++) {
         String name = (String)raw.elementAt(i);
         if (name == null || name.length() == 0) {
            continue;
         }
         if (name.endsWith("/")) {
            this.entries.addElement(name);
         } else if (this.mode == MODE_IMPORT && isSaveFile(name)) {
            files.addElement(name);
         }
      }
      for (int i = 0; i < files.size(); i++) {
         this.entries.addElement(files.elementAt(i));
      }
      this.sel = 0;
      this.scroll = 0;
   }

   private static boolean isSaveFile(String name) {
      String low = name.toLowerCase();
      return low.endsWith(SaveFile.EXT) || low.endsWith(".sav") || low.endsWith(".bin");
   }

   private int headerCount() {
      int n = 0;
      if (this.dir != null) {
         n++; // Mục ".." lên thư mục cha
         if (this.mode == MODE_EXPORT) {
            n++; // Mục "Lưu vào thư mục này"
         }
      }
      return n;
   }

   private String parentDir(String path) {
      if (path == null) {
         return null;
      }
      String s = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
      int idx = s.lastIndexOf('/');
      if (idx < 0) {
         return null;
      }
      String p = s.substring(0, idx + 1);
      if (p.length() <= 1) {
         return null;
      }
      return p;
   }

   public String title() {
      return this.mode == MODE_EXPORT ? "CHỌN THƯ MỤC LƯU" : "CHỌN FILE .NROSAV";
   }

   public int size() {
      int n = headerCount() + this.entries.size();
      return n == 0 ? 1 : n;
   }

   private boolean isEmptyState() {
      return headerCount() == 0 && this.entries.size() == 0;
   }

   public int icon(int i) {
      if (isEmptyState()) {
         return 12;
      }
      if (this.dir != null && this.mode == MODE_EXPORT && i == 0) {
         return 400;
      }
      int upIdx = (this.dir != null && this.mode == MODE_EXPORT) ? 1 : 0;
      if (this.dir != null && i == upIdx) {
         return 518;
      }
      int idx = i - headerCount();
      if (idx >= 0 && idx < this.entries.size()) {
         String name = (String)this.entries.elementAt(idx);
         return name.endsWith("/") ? 517 : 400;
      }
      return 12;
   }

   public String name(int i) {
      if (isEmptyState()) {
         return "Không truy cập được bộ nhớ";
      }
      if (this.dir != null && this.mode == MODE_EXPORT && i == 0) {
         return "[Lưu tại đây]";
      }
      int upIdx = (this.dir != null && this.mode == MODE_EXPORT) ? 1 : 0;
      if (this.dir != null && i == upIdx) {
         return ".. (Quay lại)";
      }
      int idx = i - headerCount();
      String entry = (String)this.entries.elementAt(idx);
      return entry;
   }

   public String note(int i) {
      if (isEmptyState()) {
         return "Kiểm tra quyền JSR-75 trên giả lập";
      }
      if (this.dir != null && this.mode == MODE_EXPORT && i == 0) {
         return this.dir + this.suggestedName;
      }
      int upIdx = (this.dir != null && this.mode == MODE_EXPORT) ? 1 : 0;
      if (this.dir != null && i == upIdx) {
         return "Đang mở: " + this.dir;
      }
      int idx = i - headerCount();
      String entry = (String)this.entries.elementAt(idx);
      return entry.endsWith("/") ? "Thư mục" : "Chạm để nhập save này";
   }

   public String left() {
      return this.dir != null && this.mode == MODE_EXPORT ? "Lưu ngay" : null;
   }

   public void pressLeft() {
      if (this.dir != null && this.mode == MODE_EXPORT) {
         doExport();
      }
   }

   private void doExport() {
      if (this.loading || this.dir == null || this.exportData == null) {
         return;
      }
      this.loading = true;
      String fullPath = this.dir + this.suggestedName;
      boolean ok = Host.it.writeFile(fullPath, this.exportData);
      this.loading = false;
      if (ok) {
         BuffScr.note("Đã lưu: " + fullPath);
         AdminBuff.say("Đã xuất file save: " + fullPath);
      } else {
         BuffScr.note("Không lưu được vào " + this.dir + " (thử thư mục khác)");
      }
   }

   public void press(int i, boolean side) {
      if (isEmptyState()) {
         return;
      }
      if (this.dir != null && this.mode == MODE_EXPORT && i == 0) {
         doExport();
         return;
      }
      int upIdx = (this.dir != null && this.mode == MODE_EXPORT) ? 1 : 0;
      if (this.dir != null && i == upIdx) {
         this.dir = parentDir(this.dir);
         refresh();
         return;
      }
      int idx = i - headerCount();
      if (idx < 0 || idx >= this.entries.size()) {
         return;
      }
      String entry = (String)this.entries.elementAt(idx);
      if (entry.endsWith("/")) {
         this.dir = this.dir == null ? entry : this.dir + entry;
         refresh();
      } else if (this.mode == MODE_IMPORT) {
         String fullPath = this.dir + entry;
         if (this.sure(900 + idx, "nhập " + entry + ". Game sẽ tự thoát, mở lại là xong")) {
            byte[] bytes = Host.it.readFile(fullPath);
            if (bytes == null) {
               BuffScr.note("Không đọc được file: " + entry);
            } else {
               SavePage.requestImport(this, bytes);
            }
         }
      }
   }

   public void run(x7cd p, int cmd, int arg, Vector list) {
      if (cmd == SavePage.C_IMPORT_BYTES && list != null && list.size() > 0) {
         byte[] bytes = (byte[])list.elementAt(0);
         SavePage.importFromBytes(p, bytes);
      }
   }
}
