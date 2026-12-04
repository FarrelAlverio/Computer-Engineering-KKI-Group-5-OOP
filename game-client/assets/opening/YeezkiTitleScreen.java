package yeezki;

import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URL;
import java.util.Random;

/**
 * Title screen YEEZKI (Music + Christmas Edition).
 *
 * Cara pake:
 *   YeezkiTitleScreen title = new YeezkiTitleScreen(() -> pindahKeGameplay());
 *   frame.add(title);
 *   title.start();
 *
 * Semua koordinat di sini pake ukuran logis 1920x1080, nanti otomatis
 * di-scale sesuai ukuran window (ada letterbox hitam kalo rasionya beda).
 *
 * Timeline intro (detik):
 *   0.0 - 1.0  tuts piano kebuka satu2 + garis paranada
 *   1.0 - 2.3  tirai kebuka
 *   2.0 - 2.9  8 lampu sorot nyala satu2
 *   2.5        layar + lampu natal nyala
 *   2.6 - 4.0  YE lari masuk ke tengah panggung
 *   4.0 - 4.6  YE lompat, 4.5 judul YEEZKI masuk (flash + getar)
 *   5.0        pita subjudul
 *   5.5        tombol START muncul
 *   6.5        hit penutup, abis itu idle loop
 * Klik / tekan tombol apa aja waktu intro = skip ke akhir intro.
 */
public class YeezkiTitleScreen extends JPanel {

    public static final int W = 1920, H = 1080;
    public static final double INTRO_END = 7.0;

    // ===== setting gampang =====
    public static boolean SANTA_HAT = true;      // false kalo mau YE tanpa topi santa
    public static boolean PLAY_AUDIO = true;
    public static String ASSET_ROOT = "/yeezki/"; // lokasi asset di classpath (folder resources)

    // posisi2 penting
    private static final double YE_X = 960, YE_FEET = 850, YE_SCALE = 1.8;
    private static final double BTN_X = 960, BTN_Y = 985;
    public static boolean PIXEL_BUTTON = true;   // tombol pixel art: digambar tanpa blur
    private Rectangle2D BTN_HIT = new Rectangle2D.Double(BTN_X - 240, BTN_Y - 66, 480, 132); // diupdate dari gambar tombol
    private static final double SCX = 960, SCY = 830, SRX = 560, SRY = 105, RIM = 40;
    private static final double[] LAMP_X = {250, 470, 690, 860, 1060, 1230, 1450, 1670};
    private static final double LAMP_Y = 134;
    private static final double[] SCREEN = {708, 238, 1212, 544};

    private static final Color YEL = new Color(255, 214, 96);
    private static final Color CYAN = new Color(110, 232, 255);
    private static final Color PINK = new Color(255, 110, 190);
    private static final Color[] LAMP_COL = {YEL, CYAN, YEL, CYAN, CYAN, YEL, CYAN, YEL};

    // asset
    private BufferedImage bg, fg, lightsA, lightsB, curtainL, curtainR, title, subtitle;
    private BufferedImage btnIdle, btnHover, btnPressed;
    private final BufferedImage[] idleF = new BufferedImage[8], runF = new BufferedImage[8], jumpF = new BufferedImage[8];
    private BufferedImage shineBuf;

    // geometri tuts piano di pinggir panggung
    private Path2D[] whiteKeys, blackKeys;
    private Path2D rimBody;
    private int keyCount = 46;

    // salju
    private static final int SNOW_N = 260;
    private final double[] sx = new double[SNOW_N], sy = new double[SNOW_N], sv = new double[SNOW_N],
            sr = new double[SNOW_N], sa = new double[SNOW_N], sf = new double[SNOW_N], sp = new double[SNOW_N];
    private final double[][] burst = new double[48][4];

    // state
    private long startNanos;
    private double pressT = -1;
    private boolean hover = false, finished = false;
    private final Runnable onStart;
    private Timer timer;
    private Clip music, sfxStart, sfxHover;
    private double musicFadeFrom = -1;

    // cache layer biar ga di-scale ulang tiap frame (jauh lebih enteng)
    private static final int SLOT_BG = 0, SLOT_LA = 1, SLOT_LB = 2, SLOT_FG = 3, SLOT_RIM = 4, SLOT_TITLE = 5, SLOT_SUB = 6, SLOT_N = 7;
    private final BufferedImage[] cache = new BufferedImage[SLOT_N];
    private final double[] cacheScale = new double[SLOT_N];
    private final Point[] layerPos = new Point[SLOT_N];
    private BufferedImage rimLayer;
    private final java.util.Map<String, BufferedImage> tex = new java.util.HashMap<>();
    private final java.util.Map<String, BufferedImage> scaled = new java.util.LinkedHashMap<String, BufferedImage>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, BufferedImage> e) { return size() > 220; }
    };

    public YeezkiTitleScreen(Runnable onStart) {
        this.onStart = onStart;
        startNanos = System.nanoTime();
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
        setFocusable(true);
        loadAssets();
        buildKeys();
        initSnow();

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mousePressed(MouseEvent e) {
                double t = now();
                if (t < INTRO_END - 0.3) { skipIntro(); return; }
                if (pressT < 0 && toLogical(e.getX(), e.getY()) != null && BTN_HIT.contains(toLogical(e.getX(), e.getY()))) press();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (now() < INTRO_END - 0.3) { skipIntro(); return; }
                int k = e.getKeyCode();
                if (pressT < 0 && (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE)) press();
            }
        });
    }

    // ===================== lifecycle =====================

    public void start() {
        startNanos = System.nanoTime();
        pressT = -1; finished = false;
        if (PLAY_AUDIO) {
            music = loadClip("audio/yeezki_title_theme.wav");
            sfxStart = loadClip("audio/sfx_start.wav");
            sfxHover = loadClip("audio/sfx_hover.wav");
            if (music != null) {
                // intro 7 detik main sekali, abis itu bagian menu loop terus
                int loopStart = (int) Math.round(INTRO_END * music.getFormat().getFrameRate());
                music.setLoopPoints(loopStart, -1);
                music.setFramePosition(0);
                music.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }
        if (timer != null) timer.stop();
        timer = new Timer(15, e -> tick());
        timer.start();
        requestFocusInWindow();
    }

    public void stop() {
        if (timer != null) timer.stop();
        for (Clip c : new Clip[]{music, sfxStart, sfxHover}) if (c != null) { c.stop(); c.close(); }
    }

    private void tick() {
        double t = now();
        if (pressT >= 0) {
            double p = t - pressT;
            if (music != null && music.isRunning()) setClipVolume(music, Math.max(0, 1 - p / 1.2));
            if (p > 1.9 && !finished) {
                finished = true;
                timer.stop();
                if (music != null) music.stop();
                if (onStart != null) SwingUtilities.invokeLater(onStart);
            }
        }
        repaint();
    }

    private double now() {
        return (System.nanoTime() - startNanos) / 1e9;
    }

    private void skipIntro() {
        startNanos = System.nanoTime() - (long) (INTRO_END * 1e9);
        if (music != null) music.setFramePosition((int) (INTRO_END * music.getFormat().getFrameRate()));
    }

    private void press() {
        pressT = now();
        play(sfxStart);
    }

    private void updateHover(int mx, int my) {
        Point2D p = toLogical(mx, my);
        boolean h = p != null && BTN_HIT.contains(p) && now() > 5.8 && pressT < 0;
        if (h && !hover) play(sfxHover);
        hover = h;
        setCursor(h ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    private Point2D toLogical(int mx, int my) {
        double s = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        if (s <= 0) return null;
        double ox = (getWidth() - W * s) / 2, oy = (getHeight() - H * s) / 2;
        return new Point2D.Double((mx - ox) / s, (my - oy) / s);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        renderFrame(g, getWidth(), getHeight(), now(), pressT, hover);
        g.dispose();
    }

    // ===================== RENDER =====================

    /** gambar 1 frame. dipisah biar bisa dipake buat render preview juga */
    public void renderFrame(Graphics2D g, int w, int h, double t, double pressAt, boolean hov) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, w, h);
        double s = Math.min(w / (double) W, h / (double) H);
        g.translate((w - W * s) / 2, (h - H * s) / 2);
        g.scale(s, s);
        g.clip(new Rectangle2D.Double(0, 0, W, H));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        double pe = pressAt >= 0 ? t - pressAt : -1;   // detik sejak tombol dipencet

        // getar kamera waktu judul masuk
        double shx = 0, shy = 0;
        if (t > 4.5 && t < 5.0) {
            double k = t - 4.5, amp = 14 * Math.exp(-k * 9);
            shx = amp * Math.sin(k * 70); shy = amp * Math.cos(k * 55);
        }
        if (pe > 0.36 && pe < 0.7) {
            double k = pe - 0.36, amp = 9 * Math.exp(-k * 10);
            shx += amp * Math.sin(k * 80); shy += amp * Math.cos(k * 63);
        }
        AffineTransform base = g.getTransform();
        g.translate(shx, shy);

        // 1. background panggung
        drawLayer(g, bg, SLOT_BG, 1f);

        // 2. layar LED
        drawScreen(g, t, pe);

        // 3. lampu natal kedip
        double lightsOn = ramp(t, 2.5, 2.8);
        if (lightsOn > 0) {
            double a = 0.5 + 0.5 * Math.sin(t * Math.PI / 0.6);
            if (t < 7) a = 0.5 + 0.5 * Math.sin(t * 9);
            if (t > 4.5 && t < 5.2) a = 1;
            if (pe >= 0) a = 0.5 + 0.5 * Math.sin(pe * 30);
            drawLayer(g, lightsA, SLOT_LA, (float) (lightsOn * (0.25 + 0.75 * a)));
            drawLayer(g, lightsB, SLOT_LB, (float) (lightsOn * (0.25 + 0.75 * (1 - a))));
        }

        // 4. pinggiran panggung tuts piano
        drawRim(g, t, pe);

        // 5. paranada di dinding (idle)
        double staffA = ramp(t, 3.0, 3.8) * (pe >= 0 ? Math.max(0, 1 - pe * 2) : 1);
        if (staffA > 0) drawStaff(g, t, 175, 13, 1500, 140, 1780, staffA * 0.75, false);

        // 6. gelapin panggung sebelum lampu nyala
        double amb = 0.30 + 0.70 * smooth(ramp(t, 2.0, 3.0));
        if (pe >= 0) amb *= 1 - 0.35 * ramp(pe, 0, 0.6);
        if (amb < 0.999) {
            g.setColor(ca(new Color(6, 2, 20), (1 - amb) * 0.9));
            g.fillRect(-20, -20, W + 40, H + 40);
        }

        // 7. sorot lampu
        drawBeams(g, t, pe);

        // 8. judul + subjudul
        drawTitle(g, t, pe);

        // 9. YE (di depan pita biar topinya ga ketutup pas lompat)
        drawYe(g, t, pe);

        // 10. foreground
        drawLayer(g, fg, SLOT_FG, 1f);

        // 11. salju
        drawSnow(g, t);

        // 12. tombol
        drawButton(g, t, pe, hov);

        // 13. tirai pembuka + garis paranada pembuka
        drawCurtains(g, t);
        if (t < 1.6) {
            double a = ramp(t, 0.15, 0.3) * (1 - ramp(t, 1.05, 1.5));
            if (a > 0) drawStaff(g, t, 520, 26, Math.min(1, smooth(ramp(t, 0.15, 0.85))) * 1960, -20, 1940, a, true);
        }

        g.setTransform(base);

        // 14. flash
        double flash = 0;
        if (t > 4.5) flash += 0.75 * Math.exp(-(t - 4.5) * 7);
        if (t > 6.5) flash += 0.28 * Math.exp(-(t - 6.5) * 8);
        if (t > 1.0 && t < 1.6) flash += 0.15 * Math.exp(-(t - 1.0) * 10);
        if (pe > 0.36) flash += 0.6 * Math.exp(-(pe - 0.36) * 6);
        if (pe > 0.95) flash += 0.5 * Math.exp(-(pe - 0.95) * 5) * ramp(pe, 0.95, 1.0);
        if (flash > 0.003) {
            g.setColor(ca(new Color(255, 250, 235), Math.min(1, flash)));
            g.fillRect(0, 0, W, H);
        }

        // 15. tuts piano wipe (pembuka & penutup)
        drawKeyWipe(g, t, pe);

        // fade hitam paling akhir
        double fade = 0;
        if (t < 0.12) fade = 1 - t / 0.12;
        if (pe > 1.55) fade = Math.max(fade, ramp(pe, 1.55, 1.85));
        if (fade > 0) {
            g.setColor(ca(Color.BLACK, fade));
            g.fillRect(0, 0, W, H);
        }
    }

    // ---------- layar LED ----------
    private void drawScreen(Graphics2D g, double t, double pe) {
        if (t < 2.45) return;
        int cols = 4, rows = 3;
        double gap = 8;
        double tw = (SCREEN[2] - SCREEN[0] - gap * (cols + 1)) / cols;
        double th = (SCREEN[3] - SCREEN[1] - gap * (rows + 1)) / rows;
        double beat = Math.floor((t - INTRO_END) / 0.5);
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            double on = t - (2.5 + (c + r) * 0.07);
            if (on < 0) continue;
            double a = on < 0.05 ? 1 : on < 0.09 ? 0.25 : 1;   // kedip pas nyala
            double pulse = 0;
            if (t > INTRO_END) {
                int idx = (int) (Math.abs(hash((long) beat) % 12));
                double since = (t - INTRO_END) - beat * 0.5;
                if (idx == r * cols + c || (idx + 5) % 12 == r * cols + c) pulse = Math.exp(-since * 5);
            }
            if (pe >= 0) pulse = 0.5 + 0.5 * Math.sin(pe * 25 + c + r);
            double x0 = SCREEN[0] + gap + c * (tw + gap), y0 = SCREEN[1] + gap + r * (th + gap);
            Color c1 = mix(new Color(95, 235, 255), Color.WHITE, pulse * 0.45);
            Color c2 = mix(new Color(40, 110, 225), new Color(120, 200, 255), pulse * 0.5);
            g.setPaint(new GradientPaint((float) x0, (float) y0, ca(c1, a), (float) (x0 + tw), (float) (y0 + th), ca(c2, a)));
            g.fill(new RoundRectangle2D.Double(x0, y0, tw, th, 10, 10));
            // garis kilau
            g.setColor(ca(Color.WHITE, 0.18 * a));
            Path2D sh = new Path2D.Double();
            sh.moveTo(x0 + 10, y0 + 6); sh.lineTo(x0 + 46, y0 + 6); sh.lineTo(x0 + 18, y0 + th - 6); sh.lineTo(x0 + 8, y0 + th - 6); sh.closePath();
            g.fill(sh);
        }
        // sapuan cahaya diagonal tiap 3 detik
        double ph = ((t - 2.6) % 3.0) / 3.0;
        if (t > 2.6) {
            Shape old = g.getClip();
            g.clip(new Rectangle2D.Double(SCREEN[0], SCREEN[1], SCREEN[2] - SCREEN[0], SCREEN[3] - SCREEN[1]));
            double x = SCREEN[0] - 200 + ph * 900;
            Path2D band = new Path2D.Double();
            band.moveTo(x, SCREEN[1]); band.lineTo(x + 70, SCREEN[1]); band.lineTo(x - 50, SCREEN[3]); band.lineTo(x - 120, SCREEN[3]); band.closePath();
            g.setColor(ca(Color.WHITE, 0.16));
            g.fill(band);
            g.setClip(old);
        }
        // glow layar
        double gl = 0.35 * ramp(t, 2.5, 3.0);
        drawTex(g, glowTex(CYAN), 960, 390, 420, 420, gl * 0.5);
    }

    // ---------- pinggir panggung tuts piano ----------
    private void buildKeys() {
        int n = keyCount;
        double a0 = Math.PI * 0.985, a1 = Math.PI * 0.015;
        whiteKeys = new Path2D[n];
        java.util.List<Path2D> blacks = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            double ta = a0 + (a1 - a0) * i / n, tb = a0 + (a1 - a0) * (i + 1) / n;
            whiteKeys[i] = rimQuad(ta, tb, 5, RIM - 4);
            int pos = i % 7;
            if ((pos == 0 || pos == 1 || pos == 3 || pos == 4 || pos == 5) && i < n - 1) {
                double mid = tb, half = (tb - ta) * 0.3;
                blacks.add(rimQuad(mid - half, mid + half, 5, RIM * 0.56));
            }
        }
        blackKeys = blacks.toArray(new Path2D[0]);
        rimBody = new Path2D.Double();
        int seg = 80;
        for (int i = 0; i <= seg; i++) {
            double a = Math.PI - Math.PI * i / seg;
            double x = SCX + SRX * Math.cos(a), y = SCY + SRY * Math.sin(a);
            if (i == 0) rimBody.moveTo(x, y); else rimBody.lineTo(x, y);
        }
        for (int i = seg; i >= 0; i--) {
            double a = Math.PI - Math.PI * i / seg;
            rimBody.lineTo(SCX + SRX * Math.cos(a), SCY + SRY * Math.sin(a) + RIM);
        }
        rimBody.closePath();
    }

    private Path2D rimQuad(double ta, double tb, double top, double bot) {
        Path2D p = new Path2D.Double();
        int seg = 4;
        for (int i = 0; i <= seg; i++) {
            double a = ta + (tb - ta) * i / seg;
            double x = SCX + SRX * Math.cos(a), y = SCY + SRY * Math.sin(a) + top;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        for (int i = seg; i >= 0; i--) {
            double a = ta + (tb - ta) * i / seg;
            p.lineTo(SCX + SRX * Math.cos(a), SCY + SRY * Math.sin(a) + bot);
        }
        p.closePath();
        return p;
    }

    /** bagian panggung yg ga berubah (badan + tuts) digambar sekali ke image */
    private void buildRimLayer() {
        int x0 = (int) (SCX - SRX - 70), y0 = (int) SCY - 10;
        int w = (int) (SRX * 2 + 140), h = (int) (SRY + RIM + 60);
        rimLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        layerPos[SLOT_RIM] = new Point(x0, y0);
        Graphics2D g = rimLayer.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(-x0, -y0);
        // bayangan bawah panggung
        drawTex(g, glowTex(new Color(8, 3, 25)), SCX, SCY + SRY + RIM - 4, SRX + 60, 44, 0.6);
        g.setPaint(new GradientPaint(0, (float) (SCY), new Color(150, 26, 70), 0, (float) (SCY + SRY + RIM), new Color(70, 8, 40)));
        g.fill(rimBody);
        for (Path2D wk : whiteKeys) {
            Rectangle2D b = wk.getBounds2D();
            g.setPaint(new GradientPaint(0, (float) b.getMinY(), new Color(255, 253, 246), 0, (float) b.getMaxY(), new Color(205, 200, 222)));
            g.fill(wk);
            g.setColor(new Color(60, 40, 80, 200));
            g.setStroke(new BasicStroke(1.4f));
            g.draw(wk);
        }
        for (Path2D bk : blackKeys) {
            Rectangle2D b = bk.getBounds2D();
            g.setPaint(new GradientPaint(0, (float) b.getMinY(), new Color(50, 40, 70), 0, (float) b.getMaxY(), new Color(12, 8, 22)));
            g.fill(bk);
        }
        g.dispose();
    }

    private void drawRim(Graphics2D g, double t, double pe) {
        if (rimLayer == null) buildRimLayer();
        drawLayer(g, rimLayer, SLOT_RIM, 1f);
        double[] lit = keyLights(t, pe);
        for (int i = 0; i < whiteKeys.length; i++) {
            if (lit[i] < 0.02) continue;
            Color lc = (i % 3 == 0) ? PINK : (i % 3 == 1 ? CYAN : YEL);
            g.setColor(ca(lc, Math.min(1, lit[i]) * 0.8));
            g.fill(whiteKeys[i]);
            Rectangle2D b = whiteKeys[i].getBounds2D();
            drawTex(g, glowTex(lc), b.getCenterX(), b.getCenterY(), 46, 46, Math.min(1, lit[i]) * 0.55);
        }
    }

    private double[] keyLights(double t, double pe) {
        int n = whiteKeys.length;
        double[] lit = new double[n];
        // chase pas intro 5.5 - 6.5
        if (t > 5.45 && t < 6.9) {
            double head = (t - 5.5) / 0.9 * (n + 6);
            for (int i = 0; i < n; i++) {
                double d = head - i;
                if (d > 0) lit[i] = Math.max(lit[i], Math.exp(-d * 0.35));
            }
        }
        if (t > 6.5 && t < 7.2) for (int i = 0; i < n; i++) lit[i] = Math.max(lit[i], Math.exp(-(t - 6.5) * 5));
        // idle: tuts nyala ngikutin ketukan 8th
        if (t > INTRO_END) {
            double tt = t - INTRO_END;
            long step = (long) Math.floor(tt / 0.25);
            for (long s = step - 4; s <= step; s++) {
                if (s < 0) continue;
                double since = tt - s * 0.25;
                double e = Math.exp(-since * 5.5);
                int k1 = (int) Math.abs(hash(s) % n), k2 = (int) Math.abs(hash(s * 7 + 3) % n);
                lit[k1] = Math.max(lit[k1], e);
                lit[k2] = Math.max(lit[k2], e * 0.7);
                if (s % 2 == 0) {
                    int c = n / 2 + (int) ((s / 2) % 5) - 2;
                    if (c >= 0 && c < n) lit[c] = Math.max(lit[c], e * 0.8);
                }
            }
        }
        // pencet start: riak dari tengah ke pinggir
        if (pe >= 0) {
            double r = pe * 40;
            for (int i = 0; i < n; i++) {
                double d = Math.abs(i - n / 2.0);
                lit[i] = Math.max(lit[i], Math.exp(-Math.abs(r - d) * 0.6));
            }
        }
        return lit;
    }

    // ---------- paranada (garis musik) ----------
    private void drawStaff(Graphics2D g, double t, double yc, double gapY, double reveal, double xa, double xb, double alpha, boolean intro) {
        Shape old = g.getClip();
        g.clip(new Rectangle2D.Double(xa, 0, Math.max(0, Math.min(xb, xa + reveal) - xa), H));
        double amp = intro ? 70 : 16;
        double speed = intro ? 2.2 : 1.4;
        Color lineC = intro ? new Color(255, 232, 160) : new Color(255, 225, 170);
        for (int pass = 0; pass < 2; pass++) {
            g.setStroke(new BasicStroke(pass == 0 ? (intro ? 10f : 7f) : (intro ? 3f : 2.2f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(ca(pass == 0 ? PINK : lineC, alpha * (pass == 0 ? 0.18 : 0.85)));
            for (int l = 0; l < 5; l++) {
                Path2D p = new Path2D.Double();
                for (double x = xa; x <= xb; x += 20) {
                    double y = yc + (l - 2) * gapY + amp * Math.sin(x * (intro ? 0.0045 : 0.006) + t * speed) * edgeFade(x, xa, xb);
                    if (x == xa) p.moveTo(x, y); else p.lineTo(x, y);
                }
                g.draw(p);
            }
        }
        // not balok jalan di atas garis
        int notes = intro ? 14 : 9;
        for (int i = 0; i < notes; i++) {
            double span = xb - xa;
            double x = xa + ((i * 0.137 * span + t * (intro ? 260 : 70)) % span);
            int line = (int) Math.abs(hash(i * 31 + 7) % 9);
            double y = yc + (line - 4) * gapY / 2.0 + amp * Math.sin(x * (intro ? 0.0045 : 0.006) + t * speed) * edgeFade(x, xa, xb);
            double a = alpha * edgeFade(x, xa, xb);
            drawNote(g, x, y, intro ? 1.6 : 1.0, (int) Math.abs(hash(i) % 2), a);
        }
        g.setClip(old);
    }

    private double edgeFade(double x, double xa, double xb) {
        double m = 120;
        return Math.min(1, Math.min((x - xa) / m, (xb - x) / m)) * 0.999 + 0.001;
    }

    private void drawNote(Graphics2D g, double x, double y, double s, int type, double a) {
        if (a <= 0.01) return;
        AffineTransform at = g.getTransform();
        g.translate(x, y);
        g.scale(s, s);
        g.setColor(ca(new Color(255, 245, 210), a));
        AffineTransform at2 = g.getTransform();
        g.rotate(-0.35);
        g.fill(new Ellipse2D.Double(-8, -5.5, 16, 11));
        g.setTransform(at2);
        g.setStroke(new BasicStroke(2.6f));
        g.draw(new Line2D.Double(7, -2, 7, -34));
        if (type == 1) {
            Path2D f = new Path2D.Double();
            f.moveTo(7, -34); f.curveTo(16, -28, 20, -22, 14, -12);
            g.draw(f);
        }
        g.setTransform(at);
    }

    // ---------- lampu sorot ----------
    private void drawBeams(Graphics2D g, double t, double pe) {
        double[] tx = new double[8], ty = new double[8], on = new double[8];
        double yeX = yeX(t);
        for (int k = 0; k < 8; k++) {
            // mode idle: goyang silang
            double base = new double[]{1110, 600, 1250, 760, 1160, 680, 1320, 820}[k];
            double ix = base + 190 * Math.sin(t * (0.55 + k * 0.04) + k * 0.9);
            double iy = 800 + 45 * Math.sin(t * 0.8 + k);
            double x = ix, y = iy;
            // lampu tengah ngikutin YE pas lari
            double follow = (k == 3 || k == 4) ? ramp(t, 2.6, 2.8) * (1 - ramp(t, 6.0, 6.8)) : 0;
            x = lerp(x, yeX + (k == 3 ? -30 : 30), follow);
            y = lerp(y, YE_FEET - 10, follow);
            // semua nyorot YE pas judul masuk
            double hero = ramp(t, 4.35, 4.55) * (1 - smooth(ramp(t, 5.6, 6.8)));
            x = lerp(x, YE_X + (k - 3.5) * 22, hero);
            y = lerp(y, YE_FEET - 20, hero);
            // pencet start: semua ke tombol
            if (pe >= 0) {
                double w = easeOutBack(Math.min(1, pe / 0.6));
                x = lerp(x, BTN_X + (k - 3.5) * 14, w);
                y = lerp(y, BTN_Y + 10, w);
            }
            tx[k] = x; ty[k] = y;
            double tOn = 2.0 + k * 0.125;
            double d = t - tOn;
            double o = d < 0 ? 0 : d < 0.04 ? 1 : d < 0.075 ? 0.15 : 1;
            if (t > 4.5 && t < 4.85) o *= 0.6 + 0.4 * (Math.sin((t - 4.5) * 90) > 0 ? 1 : 0); // strobo
            o *= 0.88 + 0.12 * Math.sin(t * 2.3 + k * 1.7);
            if (pe >= 0) o = Math.min(1.25, o * (1 + 0.4 * ramp(pe, 0.3, 0.6)));
            on[k] = o;
        }
        for (int k = 0; k < 8; k++) {
            double ang = Math.atan2(tx[k] - LAMP_X[k], ty[k] - LAMP_Y);
            double ox = LAMP_X[k] + Math.sin(ang) * 62, oy = LAMP_Y + Math.cos(ang) * 62;
            drawBeam(g, ox, oy, tx[k], ty[k], LAMP_COL[k], on[k]);
        }
        // body lampu digambar setelah beam
        for (int k = 0; k < 8; k++) {
            double ang = Math.atan2(tx[k] - LAMP_X[k], ty[k] - LAMP_Y);
            drawLamp(g, LAMP_X[k], LAMP_Y, ang, LAMP_COL[k], on[k]);
        }
    }

    private void drawBeam(Graphics2D g, double ox, double oy, double tx, double ty, Color c, double inten) {
        if (inten <= 0.01) return;
        double dx = tx - ox, dy = ty - oy, len = Math.hypot(dx, dy);
        double nx = -dy / len, ny = dx / len;
        double w0 = 20, w1 = Math.max(70, len * 0.16);
        double in = Math.min(1, inten);
        for (int pass = 0; pass < 2; pass++) {
            double ww0 = pass == 0 ? w0 : w0 * 0.45, ww1 = pass == 0 ? w1 : w1 * 0.4;
            Path2D p = new Path2D.Double();
            p.moveTo(ox + nx * ww0, oy + ny * ww0);
            p.lineTo(tx + nx * ww1, ty + ny * ww1);
            p.lineTo(tx - nx * ww1, ty - ny * ww1);
            p.lineTo(ox - nx * ww0, oy - ny * ww0);
            p.closePath();
            double a0 = (pass == 0 ? 0.5 : 0.42) * in;
            g.setPaint(new GradientPaint((float) ox, (float) oy, ca(c, a0), (float) (ox + dx * 1.05), (float) (oy + dy * 1.05), ca(c, 0)));
            // inti beam ga perlu antialias (ketutup beam luar), lumayan ngirit
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, pass == 0 ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF);
            g.fill(p);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // genangan cahaya di lantai
        double r = w1 * 1.2;
        drawTex(g, poolTex(c), tx, ty, r, r * 0.32, in);
        if (inten > 1) drawTex(g, poolTex(c), tx, ty, r * 0.7, r * 0.22, inten - 1);
    }

    private void drawLamp(Graphics2D g, double px, double py, double ang, Color c, double on) {
        g.setColor(new Color(30, 24, 56));
        g.fill(new Rectangle2D.Double(px - 4, 100, 8, py - 100));
        AffineTransform at = g.getTransform();
        g.translate(px, py);
        g.rotate(-ang);
        // yoke
        g.setColor(new Color(42, 34, 76));
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D yk = new Path2D.Double();
        yk.moveTo(-34, 26); yk.lineTo(-34, -6); yk.lineTo(34, -6); yk.lineTo(34, 26);
        g.draw(yk);
        // badan
        Path2D body = new Path2D.Double();
        body.moveTo(-22, -2); body.lineTo(22, -2); body.lineTo(30, 56); body.lineTo(-30, 56); body.closePath();
        g.setPaint(new GradientPaint(-30, 0, new Color(70, 60, 120), 30, 0, new Color(22, 16, 44)));
        g.fill(body);
        g.setColor(new Color(12, 8, 26));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(body);
        g.setColor(new Color(110, 96, 170, 160));
        g.fill(new Rectangle2D.Double(-18, 4, 5, 46));
        // lensa
        double o = Math.min(1, on);
        Color lens = mix(new Color(40, 36, 60), mix(c, Color.WHITE, 0.55), o);
        if (o > 0.05) drawTex(g, glowTex(c), 0, 60, 60, 60, 0.75 * o);
        g.setColor(lens);
        g.fill(new Ellipse2D.Double(-31, 50, 62, 16));
        g.setColor(new Color(12, 8, 26));
        g.draw(new Ellipse2D.Double(-31, 50, 62, 16));
        g.setTransform(at);
    }

    // ---------- YE ----------
    private double yeX(double t) {
        if (t < 2.6) return -260;
        if (t < 4.0) {
            double p = (t - 2.6) / 1.4;
            return lerp(-260, YE_X, easeOutCubic(p));
        }
        return YE_X;
    }

    private void drawYe(Graphics2D g, double t, double pe) {
        if (t < 2.6) return;
        BufferedImage f;
        double x = yeX(t), lift = 0;
        if (t < 4.0) {
            int fi = (int) ((t - 2.6) * 15) % 8;
            f = runF[fi];
        } else if (t < 4.65) {
            double j = t - 4.0;
            if (j < 0.06) f = jumpF[0];
            else if (j < 0.2) f = jumpF[1];
            else if (j < 0.32) f = jumpF[2];
            else if (j < 0.45) f = jumpF[3];
            else if (j < 0.55) f = jumpF[5];
            else f = jumpF[4];
            if (j > 0.05 && j < 0.47) {
                double q = (j - 0.05) / 0.42;
                lift = 110 * 4 * q * (1 - q);
            }
        } else {
            f = idleFrame(t);
        }
        // lompat girang pas start dipencet
        if (pe >= 0 && pe < 0.55) {
            double j = pe;
            if (j < 0.05) f = jumpF[0];
            else if (j < 0.4) f = jumpF[j < 0.2 ? 1 : 2];
            else f = jumpF[5];
            if (j > 0.05 && j < 0.42) {
                double q = (j - 0.05) / 0.37;
                lift = 70 * 4 * q * (1 - q);
            }
        }
        // bayangan
        double sh = 1 - lift / 200;
        g.setColor(new Color(20, 4, 30, (int) (110 * sh)));
        g.fill(new Ellipse2D.Double(x - 85 * sh, YE_FEET - 12, 170 * sh, 30 * sh));
        if (f == null) return;
        Object oldI = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double dw = f.getWidth() * YE_SCALE, dh = f.getHeight() * YE_SCALE;
        double dx = x - 111 * YE_SCALE, dy = YE_FEET - 252 * YE_SCALE - lift;
        g.drawImage(f, (int) Math.round(dx), (int) Math.round(dy), (int) Math.round(dw), (int) Math.round(dh), null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldI);
    }

    private BufferedImage idleFrame(double t) {
        double cyc = (t % 3.2);
        if (cyc > 3.0) return idleF[5];   // kedip
        int[] seq = {0, 1, 2, 3, 4, 3, 2, 1};
        return idleF[seq[(int) (t * 6) % seq.length]];
    }

    // ---------- judul ----------
    private void drawTitle(Graphics2D g, double t, double pe) {
        if (t < 4.5 || title == null) return;
        double k = t - 4.5;
        double sc, a;
        if (k < 0.16) { sc = lerp(2.6, 1.0, easeInCubic(k / 0.16)); a = Math.min(1, k / 0.08); }
        else { double q = Math.min(1, (k - 0.16) / 0.5); sc = q >= 1 ? 1 : 1 + 0.09 * Math.sin(q * Math.PI * 2.2) * (1 - q); a = 1; }
        double bob = t > 5.2 ? 5 * Math.sin((t - 5.2) * 1.7) : 0;
        if (pe >= 0) { sc *= 1 + 0.04 * ramp(pe, 0, 0.3); }
        double cx = 960, cy = 262 + bob;
        // kilau lewat tiap 3.5 detik
        double sp = (t - 5.3) % 3.5;
        boolean shining = t > 5.3 && sp < 0.8;
        if (shining) drawCentered(g, shine(title, sp / 0.8), cx, cy, sc, sc, a);
        else if (Math.abs(sc - 1) < 0.002 && a >= 1) drawLayerAt(g, title, SLOT_TITLE, cx - title.getWidth() / 2.0, cy - title.getHeight() / 2.0, 1f);
        else drawCentered(g, title, cx, cy, sc, sc, a);

        if (t > 5.0 && subtitle != null) {
            double q = Math.min(1, (t - 5.0) / 0.35);
            double sxs = easeOutBack(q);
            if (q >= 1 && pe < 0) drawLayerAt(g, subtitle, SLOT_SUB, 960 - subtitle.getWidth() / 2.0, 422 + bob * 0.6 - subtitle.getHeight() / 2.0, 1f);
            else drawCentered(g, subtitle, 960, 422 + bob * 0.6, Math.max(0.01, sxs), 1, Math.min(1, q * 3));
        }
    }

    private BufferedImage shine(BufferedImage src, double p) {
        if (shineBuf == null) shineBuf = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = shineBuf.createGraphics();
        sg.setComposite(AlphaComposite.Clear);
        sg.fillRect(0, 0, shineBuf.getWidth(), shineBuf.getHeight());
        sg.setComposite(AlphaComposite.SrcOver);
        sg.drawImage(src, 0, 0, null);
        sg.setComposite(AlphaComposite.SrcAtop);
        double x = -300 + p * (src.getWidth() + 600);
        sg.setPaint(new GradientPaint((float) (x - 90), 0, new Color(255, 255, 255, 0), (float) x, 0, new Color(255, 255, 255, 150), true));
        Path2D band = new Path2D.Double();
        band.moveTo(x - 90, 0); band.lineTo(x + 90, 0); band.lineTo(x - 30, src.getHeight()); band.lineTo(x - 210, src.getHeight()); band.closePath();
        sg.fill(band);
        sg.dispose();
        return shineBuf;
    }

    // ---------- tombol ----------
    private void drawButton(Graphics2D g, double t, double pe, boolean hov) {
        if (t < 5.5 || btnIdle == null) return;
        double q = Math.min(1, (t - 5.5) / 0.4);
        double sc = easeOutBack(q);
        double yOff = 0;
        BufferedImage img = btnIdle;
        // idle: tombol loncat dikit tiap ketukan (gaya pixel, bukan di-scale biar ga blur)
        if (t > 6.6 && pe < 0) {
            double ph = ((t - INTRO_END) % 0.5 + 0.5) % 0.5;
            if (ph < 0.12) yOff = -3;
        }
        if (hov) { img = btnHover; yOff = -3; }
        if (pe >= 0) {
            img = pe < 0.16 ? btnPressed : btnHover;
            yOff = 0;
        }
        if (q >= 1) sc = 1;
        // glow di belakang tombol
        double gl = 0.35 + 0.15 * Math.sin(t * 4);
        if (hov) gl = 0.7;
        if (pe >= 0) gl = 0.95;
        drawTex(g, glowTex(new Color(255, 220, 120)), BTN_X, BTN_Y, 300, 120, gl * Math.min(1, q * 2) * 0.55);
        // tombol digambar di tengah (BTN_X, BTN_Y) pake titik tengah gambarnya
        Object oldI = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        if (PIXEL_BUTTON) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        AffineTransform at2 = g.getTransform();
        g.translate(BTN_X, BTN_Y + yOff);
        g.scale(sc, sc);
        g.drawImage(img, -img.getWidth() / 2, -img.getHeight() / 2, null);
        g.setTransform(at2);
        if (oldI != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldI);
    }

    // ---------- tirai ----------
    private void drawCurtains(Graphics2D g, double t) {
        if (t > 2.4 || curtainL == null) return;
        double p = easeInOutCubic(ramp(t, 1.0, 2.3));
        double cw = curtainL.getWidth();
        double w = cw * (1 - 0.7 * p);
        double rightEdge = 960 - p * 1020;
        g.drawImage(curtainL, (int) (rightEdge - w), 0, (int) w, H, null);
        double leftEdge = 960 + p * 1020;
        g.drawImage(curtainR, (int) leftEdge, 0, (int) w, H, null);
        // bayangan di sambungan tengah pas masih ketutup
        if (p < 0.05) {
            g.setPaint(new GradientPaint(930, 0, new Color(0, 0, 0, 0), 960, 0, new Color(0, 0, 0, 110), true));
            g.fill(new Rectangle2D.Double(930, 0, 60, H));
        }
        // spotlight kecil di tirai
        double sa = ramp(t, 0.3, 0.6) * (1 - ramp(t, 1.0, 1.4));
        if (sa > 0) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(960, 640), 330f, new float[]{0f, 0.7f, 1f},
                    new Color[]{ca(new Color(255, 230, 170), 0.35 * sa), ca(new Color(255, 200, 140), 0.12 * sa), ca(Color.WHITE, 0)}));
            g.fill(new Ellipse2D.Double(630, 310, 660, 660));
        }
    }

    // ---------- wipe tuts piano ----------
    private void drawKeyWipe(Graphics2D g, double t, double pe) {
        boolean opening = t < 1.2;
        boolean closing = pe > 1.0;
        if (!opening && !closing) return;
        int n = 24;
        double kw = W / (double) n;
        for (int i = 0; i < n; i++) {
            double off;
            if (opening) {
                double st = 0.12 + i * 0.028;
                double q = ramp(t, st, st + 0.3);
                off = -H * 1.05 * easeInCubic(q);
            } else {
                int j = n - 1 - i;
                double st = 1.0 + Math.abs(i - (n - 1) / 2.0) * 0.016 + j * 0.0;
                double q = ramp(pe, st, st + 0.32);
                off = -H * 1.05 * (1 - easeOutCubic(q));
            }
            if (off <= -H * 1.04) continue;
            double x = i * kw;
            g.setPaint(new GradientPaint(0, (float) off, new Color(255, 252, 244), 0, (float) (off + H), new Color(214, 208, 228)));
            g.fill(new Rectangle2D.Double(x, off, kw + 0.5, H));
            g.setColor(new Color(70, 50, 90));
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Line2D.Double(x, off, x, off + H));
            // garis glow di ujung bawah tuts yg lagi gerak
            if (off < -2) {
                g.setColor(ca(CYAN, 0.9));
                g.fill(new Rectangle2D.Double(x, off + H - 6, kw, 6));
                g.setPaint(new GradientPaint(0, (float) (off + H), ca(CYAN, 0.45), 0, (float) (off + H + 60), ca(CYAN, 0)));
                g.fill(new Rectangle2D.Double(x, off + H, kw, 60));
            }
            int pos = i % 7;
            if (pos == 0 || pos == 1 || pos == 3 || pos == 4 || pos == 5) {
                double bw = kw * 0.58;
                double bx = x + kw - bw / 2;
                g.setPaint(new GradientPaint(0, (float) off, new Color(40, 32, 60), 0, (float) (off + H * 0.6), new Color(10, 6, 20)));
                g.fill(new RoundRectangle2D.Double(bx, off - 10, bw, H * 0.6 + 10, 10, 10));
                g.setColor(new Color(110, 100, 150, 120));
                g.fill(new Rectangle2D.Double(bx + 6, off, 5, H * 0.56));
            }
        }
    }

    // ---------- salju ----------
    private void initSnow() {
        Random r = new Random(2026);
        for (int i = 0; i < SNOW_N; i++) {
            int layer = i % 3;
            sx[i] = r.nextDouble() * (W + 80);
            sy[i] = r.nextDouble() * (H + 80);
            sv[i] = layer == 0 ? 35 + r.nextDouble() * 25 : layer == 1 ? 65 + r.nextDouble() * 35 : 110 + r.nextDouble() * 50;
            sr[i] = layer == 0 ? 1.6 + r.nextDouble() : layer == 1 ? 2.8 + r.nextDouble() * 1.4 : 4.5 + r.nextDouble() * 2.5;
            sa[i] = 10 + r.nextDouble() * 30;
            sf[i] = 0.4 + r.nextDouble() * 1.2;
            sp[i] = r.nextDouble() * Math.PI * 2;
        }
        for (int i = 0; i < burst.length; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            double v = 300 + r.nextDouble() * 900;
            burst[i][0] = Math.cos(ang) * v;
            burst[i][1] = Math.sin(ang) * v * 0.6 - 200;
            burst[i][2] = 3 + r.nextDouble() * 5;
            burst[i][3] = r.nextDouble();
        }
    }

    private void drawSnow(Graphics2D g, double t) {
        double dens = ramp(t, 0.2, 1.5);
        int count = (int) (SNOW_N * dens);
        for (int i = 0; i < count; i++) {
            double y = (sy[i] + sv[i] * t) % (H + 80) - 40;
            double x = (sx[i] + 18 * t + sa[i] * Math.sin(t * sf[i] + sp[i])) % (W + 80) - 40;
            int layer = i % 3;
            double a = layer == 0 ? 0.55 : layer == 1 ? 0.8 : 0.92;
            double r = sr[i];
            if (layer == 2) {
                g.setColor(ca(Color.WHITE, 0.18));
                g.fill(new Ellipse2D.Double(x - r * 1.8, y - r * 1.8, r * 3.6, r * 3.6));
            }
            g.setColor(ca(new Color(248, 250, 255), a));
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        }
        // ledakan salju pas judul masuk
        if (t > 4.5 && t < 6.6) {
            double k = t - 4.5;
            for (double[] b : burst) {
                double drag = 2.2;
                double px = 960 + b[0] * (1 - Math.exp(-drag * k)) / drag;
                double py = 270 + b[1] * (1 - Math.exp(-drag * k)) / drag + 160 * k * k;
                double a = Math.max(0, 1 - k / 2.0);
                double r = b[2];
                if (b[3] < 0.3) {
                    drawSparkle(g, px, py, r * 2.2, a);
                } else {
                    g.setColor(ca(Color.WHITE, a));
                    g.fill(new Ellipse2D.Double(px - r, py - r, r * 2, r * 2));
                }
            }
        }
    }

    private void drawSparkle(Graphics2D g, double x, double y, double r, double a) {
        Path2D p = new Path2D.Double();
        for (int k = 0; k < 8; k++) {
            double ang = k * Math.PI / 4;
            double rr = k % 2 == 0 ? r : r * 0.25;
            double px = x + Math.cos(ang) * rr, py = y + Math.sin(ang) * rr;
            if (k == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        g.setColor(ca(new Color(255, 240, 180), a));
        g.fill(p);
    }

    // ===================== helper gambar =====================

    private void drawCentered(Graphics2D g, BufferedImage img, double cx, double cy, double scx, double scy, double alpha) {
        if (img == null || alpha <= 0) return;
        Composite oc = g.getComposite();
        if (alpha < 1) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, alpha)));
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.scale(scx, scy);
        g.drawImage(img, -img.getWidth() / 2, -img.getHeight() / 2, null);
        g.setTransform(at);
        g.setComposite(oc);
    }

    /** gambar layer statis pake versi yg udah di-scale ke ukuran layar (posisi di layerPos[slot]) */
    private void drawLayer(Graphics2D g, BufferedImage img, int slot, float alpha) {
        Point pos = layerPos[slot] != null ? layerPos[slot] : new Point(0, 0);
        drawLayerAt(g, img, slot, pos.x, pos.y, alpha);
    }

    private void drawLayerAt(Graphics2D g, BufferedImage img, int slot, double x, double y, float alpha) {
        if (img == null || alpha <= 0.003f) return;
        AffineTransform at = g.getTransform();
        double s = at.getScaleX();
        Composite oc = g.getComposite();
        if (alpha < 1f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        if (at.getShearX() != 0 || at.getShearY() != 0) {
            g.drawImage(img, (int) Math.round(x), (int) Math.round(y), null);
        } else {
            int tw = Math.max(1, (int) Math.round(img.getWidth() * s)), th = Math.max(1, (int) Math.round(img.getHeight() * at.getScaleY()));
            if (cache[slot] == null || cacheScale[slot] != s || cache[slot].getWidth() != tw) {
                BufferedImage c = compatible(tw, th);
                Graphics2D cg = c.createGraphics();
                cg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                cg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                cg.drawImage(img, 0, 0, tw, th, null);
                cg.dispose();
                cache[slot] = c; cacheScale[slot] = s;
            }
            double dx = at.getTranslateX() + x * s, dy = at.getTranslateY() + y * at.getScaleY();
            g.setTransform(new AffineTransform(1, 0, 0, 1, Math.round(dx), Math.round(dy)));
            g.drawImage(cache[slot], 0, 0, null);
            g.setTransform(at);
        }
        g.setComposite(oc);
    }

    /** gambar tekstur glow dengan ukuran & alpha tertentu. tekstur di-scale sekali terus di-cache
     *  sesuai ukuran di layar, jadi tiap frame cuma blit biasa (cepet walau tanpa GPU) */
    private void drawTex(Graphics2D g, BufferedImage t, double cx, double cy, double rx, double ry, double alpha) {
        if (alpha <= 0.004 || rx < 0.5 || ry < 0.5) return;
        AffineTransform at = g.getTransform();
        double scx = Math.hypot(at.getScaleX(), at.getShearY()), scy = Math.hypot(at.getShearX(), at.getScaleY());
        int w = Math.max(4, (int) (Math.round(rx * 2 * scx / 4.0) * 4)), h = Math.max(4, (int) (Math.round(ry * 2 * scy / 4.0) * 4));
        String key = System.identityHashCode(t) + ":" + w + "x" + h;
        BufferedImage sc = scaled.get(key);
        if (sc == null) {
            sc = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D sg = sc.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            sg.drawImage(t, 0, 0, w, h, null);
            sg.dispose();
            scaled.put(key, sc);
        }
        Point2D c = at.transform(new Point2D.Double(cx, cy), null);
        Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, alpha)));
        g.setTransform(new AffineTransform());
        g.drawImage(sc, (int) Math.round(c.getX() - w / 2.0), (int) Math.round(c.getY() - h / 2.0), null);
        g.setTransform(at);
        g.setComposite(oc);
    }

    /** glow bulet: warna c di tengah -> transparan di pinggir */
    private BufferedImage glowTex(Color c) {
        String key = "glow" + c.getRGB();
        BufferedImage t = tex.get(key);
        if (t != null) return t;
        int n = 128;
        t = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double dx = (x + 0.5) / n * 2 - 1, dy = (y + 0.5) / n * 2 - 1;
            double r = Math.sqrt(dx * dx + dy * dy);
            double a = r >= 1 ? 0 : Math.pow(1 - r, 1.6);
            t.setRGB(x, y, ((int) (a * 255) << 24) | (c.getRGB() & 0xFFFFFF));
        }
        tex.put(key, t);
        return t;
    }

    /** genangan cahaya: putih di tengah, warna lampu, terus pudar */
    private BufferedImage poolTex(Color c) {
        String key = "pool" + c.getRGB();
        BufferedImage t = tex.get(key);
        if (t != null) return t;
        int n = 128;
        t = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = t.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(n / 2f, n / 2f), n / 2f, new float[]{0f, 0.5f, 1f},
                new Color[]{ca(Color.WHITE, 0.42), ca(c, 0.36), ca(c, 0)}));
        g.fillOval(0, 0, n, n);
        g.dispose();
        tex.put(key, t);
        return t;
    }

    private BufferedImage compatible(int w, int h) {
        if (!GraphicsEnvironment.isHeadless()) {
            try {
                return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                        .getDefaultConfiguration().createCompatibleImage(w, h, Transparency.TRANSLUCENT);
            } catch (Exception ignored) { }
        }
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    /** potong bagian transparan biar yg digambar tiap frame lebih kecil */
    private BufferedImage cropToContent(BufferedImage src, int slot) {
        if (src == null) return null;
        int w = src.getWidth(), h = src.getHeight();
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y += 2) for (int x = 0; x < w; x += 2) {
            if ((src.getRGB(x, y) >>> 24) > 2) {
                if (x < x0) x0 = x; if (y < y0) y0 = y; if (x > x1) x1 = x; if (y > y1) y1 = y;
            }
        }
        if (x1 < 0) { layerPos[slot] = new Point(0, 0); return src; }
        x0 = Math.max(0, x0 - 4); y0 = Math.max(0, y0 - 4); x1 = Math.min(w - 1, x1 + 4); y1 = Math.min(h - 1, y1 + 4);
        layerPos[slot] = new Point(x0, y0);
        BufferedImage out = compatible(x1 - x0 + 1, y1 - y0 + 1);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, -x0, -y0, null);
        g.dispose();
        return out;
    }

    // ===================== load asset =====================

    private void loadAssets() {
        bg = img("stage/bg_stage.png");
        fg = cropToContent(img("stage/fg_stage.png"), SLOT_FG);
        lightsA = cropToContent(img("stage/lights_a.png"), SLOT_LA);
        lightsB = cropToContent(img("stage/lights_b.png"), SLOT_LB);
        curtainL = img("stage/curtain_left.png");
        curtainR = img("stage/curtain_right.png");
        title = img("ui/title_yeezki.png");
        subtitle = img("ui/title_subtitle.png");
        btnIdle = img("ui/btn_start_idle.png");
        btnHover = img("ui/btn_start_hover.png");
        btnPressed = img("ui/btn_start_pressed.png");
        if (btnIdle != null) {
            // area klik = bagian tombol yg keliatan (bukan margin transparan)
            int w = btnIdle.getWidth(), h = btnIdle.getHeight(), x0 = w, y0 = h, x1 = 0, y1 = 0;
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                if ((btnIdle.getRGB(x, y) >>> 24) > 20) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
            }
            if (x1 > x0) BTN_HIT = new Rectangle2D.Double(BTN_X - w / 2.0 + x0, BTN_Y - h / 2.0 + y0, x1 - x0 + 1, y1 - y0 + 1);
        }
        BufferedImage sheet = img(SANTA_HAT ? "sprites/ye_sheet_xmas.png" : "sprites/ye_sheet.png");
        if (sheet != null) {
            int cw = 222, ch = 262;
            for (int i = 0; i < 8; i++) {
                idleF[i] = sheet.getSubimage(i * cw, 0, cw, ch);
                runF[i] = sheet.getSubimage(i * cw, ch, cw, ch);
                jumpF[i] = sheet.getSubimage(i * cw, ch * 2, cw, ch);
            }
        }
    }

    private InputStream open(String path) throws IOException {
        URL u = getClass().getResource(ASSET_ROOT + path);
        if (u != null) return u.openStream();
        // fallback kalo asset ditaruh di folder biasa (bukan resources)
        for (String dir : new String[]{"res/yeezki/", "resources/yeezki/", "assets/yeezki/", "src/main/resources/yeezki/", "src/yeezki/"}) {
            File f = new File(dir + path);
            if (f.exists()) return new FileInputStream(f);
        }
        throw new FileNotFoundException("asset ga ketemu: " + ASSET_ROOT + path);
    }

    private BufferedImage img(String path) {
        try (InputStream in = open(path)) {
            BufferedImage raw = ImageIO.read(in);
            // convert ke format yg cepet digambar
            BufferedImage out = compatible(raw.getWidth(), raw.getHeight());
            Graphics2D g = out.createGraphics();
            g.drawImage(raw, 0, 0, null);
            g.dispose();
            return out;
        } catch (IOException e) {
            System.err.println("[YEEZKI] gagal load gambar " + path + " : " + e.getMessage());
            return null;
        }
    }

    private Clip loadClip(String path) {
        try (InputStream in = open(path)) {
            AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
            Clip c = AudioSystem.getClip();
            c.open(ais);
            return c;
        } catch (Exception e) {
            System.err.println("[YEEZKI] gagal load audio " + path + " : " + e.getMessage());
            return null;
        }
    }

    private void play(Clip c) {
        if (c == null) return;
        c.stop();
        c.setFramePosition(0);
        c.start();
    }

    private void setClipVolume(Clip c, double v) {
        try {
            FloatControl fc = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
            float db = (float) (v <= 0.0001 ? fc.getMinimum() : 20 * Math.log10(v));
            fc.setValue(Math.max(fc.getMinimum(), Math.min(fc.getMaximum(), db)));
        } catch (Exception ignored) { }
    }

    // ===================== math kecil2 =====================

    private static double ramp(double t, double a, double b) { return t <= a ? 0 : t >= b ? 1 : (t - a) / (b - a); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static double smooth(double x) { return x * x * (3 - 2 * x); }
    private static double easeOutCubic(double x) { return 1 - Math.pow(1 - x, 3); }
    private static double easeInCubic(double x) { return x * x * x; }
    private static double easeInOutCubic(double x) { return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2; }
    private static double easeOutBack(double x) {
        double c1 = 1.70158, c3 = c1 + 1;
        return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2);
    }
    private static long hash(long s) {
        long h = s * 0x9E3779B97F4A7C15L;
        h ^= (h >>> 29); h *= 0xBF58476D1CE4E5B9L; h ^= (h >>> 32);
        return h;
    }
    private static Color ca(Color c, double a) {
        int al = (int) Math.round(Math.max(0, Math.min(1, a)) * 255);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), al);
    }
    private static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) lerp(a.getRed(), b.getRed(), t), (int) lerp(a.getGreen(), b.getGreen(), t), (int) lerp(a.getBlue(), b.getBlue(), t));
    }
}
