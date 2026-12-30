package mod;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Enumeration;
import java.util.Vector;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import javax.microedition.io.file.FileSystemRegistry;
import x.xab6;

/** Phần riêng của bản J2ME cho menu mới: gọi lại các hàm có sẵn trong AdminMenu + JSR-75 lưu file ngoài. */
final class HostImpl extends Host {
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
        return J2meBridge.getMultiplierQuarterUnits();
    }

    public void setSpeed(int quarter) {
        J2meBridge.setMultiplierQuarterUnits(quarter);
    }

    public boolean unlocked() {
        return AdminMenu.isCheatUnlocked();
    }

    public void lock() {
        AdminMenu.openDisableCheatConfirm();
    }

    public boolean hasFs() {
        try {
            Enumeration e = FileSystemRegistry.listRoots();
            return e != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public Vector listRoots() {
        Vector v = new Vector();
        try {
            Enumeration e = FileSystemRegistry.listRoots();
            while (e != null && e.hasMoreElements()) {
                String r = (String)e.nextElement();
                if (r != null && r.length() > 0) {
                    v.addElement(r.endsWith("/") ? r : r + "/");
                }
            }
        } catch (Throwable t) {
            ModLog.logError("HostImpl.listRoots", t);
        }
        return v;
    }

    public Vector listDir(String path) {
        Vector v = new Vector();
        FileConnection fc = null;
        try {
            String url = "file:///" + path;
            fc = (FileConnection)Connector.open(url, Connector.READ);
            if (fc.exists() && fc.isDirectory()) {
                Enumeration e = fc.list();
                while (e != null && e.hasMoreElements()) {
                    String item = (String)e.nextElement();
                    if (item != null && item.length() > 0) {
                        v.addElement(item);
                    }
                }
            }
        } catch (Throwable t) {
            ModLog.logError("HostImpl.listDir", t);
        } finally {
            try {
                if (fc != null) {
                    fc.close();
                }
            } catch (Throwable ignored) {}
        }
        return v;
    }

    public boolean writeFile(String path, byte[] data) {
        if (path == null || data == null) {
            return false;
        }
        FileConnection fc = null;
        OutputStream os = null;
        try {
            String url = "file:///" + path;
            fc = (FileConnection)Connector.open(url, Connector.READ_WRITE);
            if (!fc.exists()) {
                fc.create();
            } else {
                fc.truncate(0L);
            }
            os = fc.openOutputStream();
            os.write(data);
            os.flush();
            return true;
        } catch (Throwable t) {
            ModLog.logError("HostImpl.writeFile", t);
            return false;
        } finally {
            try { if (os != null) os.close(); } catch (Throwable ignored) {}
            try { if (fc != null) fc.close(); } catch (Throwable ignored) {}
        }
    }

    public byte[] readFile(String path) {
        if (path == null) {
            return null;
        }
        FileConnection fc = null;
        InputStream is = null;
        try {
            String url = "file:///" + path;
            fc = (FileConnection)Connector.open(url, Connector.READ);
            if (!fc.exists() || fc.isDirectory()) {
                return null;
            }
            is = fc.openInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } catch (Throwable t) {
            ModLog.logError("HostImpl.readFile", t);
            return null;
        } finally {
            try { if (is != null) is.close(); } catch (Throwable ignored) {}
            try { if (fc != null) fc.close(); } catch (Throwable ignored) {}
        }
    }
}
