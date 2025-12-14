package view;

import javax.swing.*;
import java.awt.*;

public class BackgroundPanel extends JPanel {

    private final Image image;

    public BackgroundPanel(Image image) {
        this.image = image;
        setLayout(new BorderLayout());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // ВРЕМЕННО: красный фон, чтобы точно увидеть, что метод вызывается
        g.setColor(Color.RED);
        g.fillRect(0, 0, getWidth(), getHeight());

        if (image != null) {
            g.drawImage(image, 0, 0, getWidth(), getHeight(), this);
        }
    }
}
