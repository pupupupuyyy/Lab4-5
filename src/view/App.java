package view;

import model.InternetOperator;

import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MusicPlayer player = new MusicPlayer();
            player.playLoop(); // запустить музыку

            InternetOperator operator = InternetOperator.getInstance();
            MainWindow mainWindow = new MainWindow(operator);
            mainWindow.setVisible(true);
        });
    }
}
