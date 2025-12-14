package view;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class TrafficDialog extends JDialog {

    private final JTextField gbField = new JTextField(10);
    private final JTextField dateField = new JTextField(10);

    private Double gbResult;
    private String dateResult;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd.MM.uuuu");

    public TrafficDialog(Frame owner) {
        super(owner, true);
        setTitle("Добавить трафик");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel fields = new JPanel(new GridLayout(2, 2, 5, 5));
        fields.add(new JLabel("Объем (ГБ):"));
        fields.add(gbField);
        fields.add(new JLabel("Дата (дд.мм.гггг):"));
        fields.add(dateField);

        JButton okButton = new JButton("ОК");
        JButton cancelButton = new JButton("Отмена");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(okButton);
        buttons.add(cancelButton);

        okButton.addActionListener(e -> onOk());
        cancelButton.addActionListener(e -> {
            gbResult = null;
            dateResult = null;
            dispose();
        });

        getContentPane().setLayout(new BorderLayout(10, 10));
        getContentPane().add(fields, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }

    private void onOk() {
        String gbText = gbField.getText().trim().replace(',', '.');
        String dateText = dateField.getText().trim();

        double gb;
        try {
            gb = Double.parseDouble(gbText);
            if (gb <= 0 || gb > 1000) {
                throw new IllegalArgumentException();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Объем должен быть числом > 0 и ≤ 1000.",
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        try {
            LocalDate.parse(dateText, formatter);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Некорректная дата. Используйте формат дд.мм.гггг и существующую дату.",
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        gbResult = gb;
        dateResult = dateText;
        dispose();
    }

    public Double getGbResult() {
        return gbResult;
    }

    public String getDateResult() {
        return dateResult;
    }
}
