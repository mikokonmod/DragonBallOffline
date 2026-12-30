package mod;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Calendar;
import java.util.Date;
import x.*;

/** Định dạng file save rời (.nrosav) dùng chung giữa Android, J2ME Loader và AngelChipEmulator. */
public final class SaveFile {
   public static final String EXT = ".nrosav";
   private static final int MAGIC = 0x4E524F31; // "NRO1"
   private static final int FORMAT_VER = 1;

   /** Kết quả giải mã file save rời. */
   public static final class Parsed {
      public long time;
      public long power;
      public long gold;
      public long items;
      public String name;
      public byte[] raw;
   }

   private SaveFile() {}

   private static String two(int v) {
      return v < 10 ? "0" + v : "" + v;
   }

   private static String safeName(String s) {
      if (s == null || s.length() == 0) {
         return "player";
      }
      StringBuffer sb = new StringBuffer();
      for (int i = 0; i < s.length() && sb.length() < 20; i++) {
         char c = s.charAt(i);
         boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-';
         sb.append(ok ? c : '_');
      }
      String out = sb.toString();
      return out.length() == 0 ? "player" : out;
   }

   /** Tạo tên file gợi ý: <ten>_yyyyMMdd_HHmm.nrosav */
   public static String suggestFileName(x7cd p) {
      Calendar c = Calendar.getInstance();
      c.setTime(new Date(System.currentTimeMillis()));
      String stamp = "" + c.get(Calendar.YEAR)
         + two(c.get(Calendar.MONTH) + 1)
         + two(c.get(Calendar.DAY_OF_MONTH))
         + "_"
         + two(c.get(Calendar.HOUR_OF_DAY))
         + two(c.get(Calendar.MINUTE));
      return safeName(p != null ? p.x3u4_String : null) + "_" + stamp + EXT;
   }

   /** Tính checksum đơn giản (tương thích CLDC 1.1, không cần java.util.zip). */
   private static int checksum(byte[] b) {
      int h = 0x811C9DC5;
      for (int i = 0; i < b.length; i++) {
         h ^= (b[i] & 0xFF);
         h *= 0x01000193;
      }
      return h;
   }

   /** Đóng gói dữ liệu nhân vật hiện tại thành file .nrosav. */
   public static byte[] encode(x7cd p, byte[] raw) throws Exception {
      if (p == null || raw == null || raw.length < 100) {
         throw new Exception("Không có dữ liệu nhân vật");
      }
      long items = 0L;
      for (int w = 0; w < AdminBuff.PLACES; w++) {
         xe73[] l = AdminBuff.place(p, w);
         items += l == null ? 0L : (long)(l.length - AdminBuff.room(l));
      }
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      DataOutputStream d = new DataOutputStream(o);
      d.writeInt(MAGIC);
      d.writeInt(FORMAT_VER);
      d.writeLong(System.currentTimeMillis());
      d.writeLong(p.x4qd_J);
      d.writeLong(p.x3u4_J);
      d.writeLong(items);
      d.writeUTF(p.x3u4_String == null ? "" : p.x3u4_String);
      d.writeInt(checksum(raw));
      d.writeInt(raw.length);
      d.write(raw);
      return o.toByteArray();
   }

   /** Giải mã file .nrosav (hoặc fallback chấp nhận dữ liệu raw xmf7.x3u4_aB). */
   public static Parsed decode(byte[] fileBytes) throws Exception {
      if (fileBytes == null || fileBytes.length < 100) {
         throw new Exception("File quá nhỏ hoặc rỗng");
      }
      Parsed res = new Parsed();
      if (fileBytes.length >= 4) {
         DataInputStream head = new DataInputStream(new ByteArrayInputStream(fileBytes));
         int magic = head.readInt();
         if (magic == MAGIC) {
            int ver = head.readInt();
            if (ver != FORMAT_VER) {
               throw new Exception("Phiên bản file không hỗ trợ: " + ver);
            }
            res.time = head.readLong();
            res.power = head.readLong();
            res.gold = head.readLong();
            res.items = head.readLong();
            res.name = head.readUTF();
            int expectSum = head.readInt();
            int rawLen = head.readInt();
            if (rawLen < 100 || rawLen > fileBytes.length) {
               throw new Exception("Kích thước dữ liệu không hợp lệ");
            }
            byte[] raw = new byte[rawLen];
            head.readFully(raw);
            if (checksum(raw) != expectSum) {
               throw new Exception("File save bị lỗi hoặc đã bị sửa đổi (sai checksum)");
            }
            res.raw = raw;
            return res;
         }
      }
      // Fallback: cho phép nhập trực tiếp byte[] raw từ bản save cũ
      if (!xmf7.xyhq_Z(fileBytes)) {
         throw new Exception("File không phải save Ngọc Rồng Offline hợp lệ");
      }
      res.raw = fileBytes;
      res.name = "";
      return res;
   }
}
