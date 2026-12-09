package pharmacy.ui;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/** Updates a label with the current time every second, on its own thread. */
public class ClockThread extends Thread {

    private final JLabel label;

    public ClockThread(JLabel label) {
        super("clock");
        this.label = label;
        setDaemon(true);
    }

    @Override
    public void run() {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("hh:mm:ss a");
        while (!isInterrupted()) {
            String time = LocalTime.now().format(format);
            // Swing components must only be changed on the Swing (event) thread.
            SwingUtilities.invokeLater(() -> label.setText(time));
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
