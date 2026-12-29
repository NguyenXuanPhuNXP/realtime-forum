package forum.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Window;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

/** Plays a local or downloaded attachment inside the Swing client. */
final class VideoPlayerDialog extends JDialog {
    private static final int SEEK_STEPS = 1000;
    private static boolean toolkitStarted;

    private final JFXPanel surface = new JFXPanel();
    private final JButton playback = ForumTheme.primaryButton("Phát");
    private final JSlider position = new JSlider(0, SEEK_STEPS);
    private final JLabel status = ForumTheme.muted("Đang mở video…");
    private boolean updatingPosition;
    private volatile boolean closed;
    // Accessed only on the JavaFX application thread.
    private MediaPlayer player;
    private boolean ended;

    static void play(Window owner, Path file, boolean temporary) {
        VideoPlayerDialog dialog = new VideoPlayerDialog(owner);
        try {
            Platform.runLater(() -> dialog.load(file));
            dialog.setVisible(true);
        } finally {
            dialog.closed = true;
            dialog.dispose();
            Platform.runLater(() -> {
                if (dialog.player != null) dialog.player.dispose();
                dialog.surface.setScene(null);
                if (temporary) deleteTemporary(file);
            });
        }
    }

    private VideoPlayerDialog(Window owner) {
        super(owner, "Phát video", ModalityType.DOCUMENT_MODAL);
        toolkitStarted = true;
        Platform.setImplicitExit(false);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        Rectangle screen = owner.getGraphicsConfiguration().getBounds();
        surface.setPreferredSize(new Dimension(Math.min(820, screen.width - 80), Math.min(462, screen.height - 180)));
        playback.setEnabled(false);
        playback.addActionListener(e -> Platform.runLater(this::togglePlayback));
        position.setValue(0);
        position.setEnabled(false);
        position.getAccessibleContext().setAccessibleName("Vị trí phát video");
        position.addChangeListener(e -> {
            if (!position.isEnabled() || updatingPosition || position.getValueIsAdjusting()) return;
            double fraction = (double) position.getValue() / SEEK_STEPS;
            Platform.runLater(() -> {
                if (closed || player == null) return;
                ended = false;
                player.seek(player.getTotalDuration().multiply(fraction));
            });
        });
        JPanel controls = new JPanel(new BorderLayout(10, 8));
        controls.setBackground(ForumTheme.CANVAS);
        controls.setBorder(new EmptyBorder(10, 12, 10, 12));
        controls.add(playback, BorderLayout.WEST);
        controls.add(position, BorderLayout.CENTER);
        controls.add(status, BorderLayout.SOUTH);
        add(surface, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private void load(Path file) {
        if (closed) return;
        try {
            Media media = new Media(file.toUri().toString());
            media.setOnError(this::showMediaError);
            player = new MediaPlayer(media);
            player.setOnError(this::showMediaError);
            MediaView view = new MediaView(player);
            view.setPreserveRatio(true);
            StackPane stage = new StackPane(view);
            stage.setStyle("-fx-background-color: #081529;");
            view.fitWidthProperty().bind(stage.widthProperty());
            view.fitHeightProperty().bind(stage.heightProperty());
            surface.setScene(new Scene(stage));
            player.setOnReady(() -> {
                updateProgress();
                onSwing(() -> playback.setEnabled(true));
                player.play();
            });
            player.setOnPlaying(() -> onSwing(() -> playback.setText("Tạm dừng")));
            player.setOnPaused(() -> onSwing(() -> playback.setText("Phát")));
            player.setOnEndOfMedia(() -> {
                ended = true;
                onSwing(() -> playback.setText("Phát lại"));
            });
            player.currentTimeProperty().addListener((observable, oldTime, newTime) -> updateProgress());
        } catch (RuntimeException | LinkageError error) {
            showMediaError();
        }
    }

    private void togglePlayback() {
        if (closed || player == null) return;
        if (ended) {
            ended = false;
            player.seek(Duration.ZERO);
            player.play();
            onSwing(() -> playback.setText("Tạm dừng"));
        } else if (player.getStatus() == MediaPlayer.Status.PLAYING) {
            player.pause();
        } else {
            player.play();
        }
    }

    private void updateProgress() {
        double total = player.getTotalDuration().toSeconds();
        double elapsed = player.getCurrentTime().toSeconds();
        if (!Double.isFinite(total) || total <= 0 || !Double.isFinite(elapsed)) return;
        onSwing(() -> {
            status.setText(formatTime(elapsed) + " / " + formatTime(total));
            if (position.getValueIsAdjusting()) return;
            updatingPosition = true;
            position.setValue((int) Math.round(elapsed / total * SEEK_STEPS));
            position.setEnabled(true);
            updatingPosition = false;
        });
    }

    private void showMediaError() {
        onSwing(() -> {
            playback.setEnabled(false);
            position.setEnabled(false);
            status.setForeground(ForumTheme.ERROR);
            status.setText("Không phát được video. Hãy dùng MP4 mã hóa H.264, âm thanh AAC nếu có.");
        });
    }

    private void onSwing(Runnable update) {
        SwingUtilities.invokeLater(() -> {
            if (!closed) update.run();
        });
    }

    private static String formatTime(double seconds) {
        long value = (long) seconds;
        return String.format(Locale.ROOT, "%d:%02d", value / 60, value % 60);
    }

    static void deleteTemporary(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            file.toFile().deleteOnExit();
        }
    }

    static void exitIfLastWindowClosed() {
        if (toolkitStarted && Arrays.stream(Window.getWindows()).noneMatch(Window::isDisplayable)) Platform.exit();
    }
}
