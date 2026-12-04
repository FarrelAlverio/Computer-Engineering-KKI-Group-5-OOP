package yeezki;

import javax.swing.*;
import java.awt.*;

/** contoh jalanin title screen. ganti isi showGameplay() pake panel game kalian */
public class Main {

    private static JFrame frame;
    private static YeezkiTitleScreen titleScreen;

    public static void main(String[] args) {
        System.setProperty("sun.java2d.opengl", "false");
        SwingUtilities.invokeLater(() -> {
            frame = new JFrame("YEEZKI - Music Christmas Edition");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1280, 720);
            frame.setLocationRelativeTo(null);

            titleScreen = new YeezkiTitleScreen(Main::showGameplay);
            frame.setContentPane(titleScreen);
            frame.setVisible(true);
            titleScreen.start();
        });
    }

    // dipanggil otomatis abis animasi tombol START selesai
    private static void showGameplay() {
        titleScreen.stop();
        JPanel game = new JPanel(new BorderLayout());
        game.setBackground(new Color(20, 12, 50));
        JLabel l = new JLabel("GAMEPLAY DI SINI", SwingConstants.CENTER);
        l.setForeground(Color.WHITE);
        l.setFont(new Font("SansSerif", Font.BOLD, 40));
        game.add(l);
        frame.setContentPane(game);
        frame.revalidate();
        frame.repaint();
    }
}
