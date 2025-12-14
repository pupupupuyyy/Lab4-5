package view;

import model.*;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.regex.Pattern;

public class SubscriberDialog extends JDialog {

    private final JTextField fullNameField = new JTextField(20);
    private final JTextField contractField = new JTextField(15);
    private final JComboBox<Tariff> tariffCombo = new JComboBox<>();
    private final JComboBox<String> clientTypeCombo =
            new JComboBox<>(new String[]{"Обычный", "Скидка 20%"});

    private Subscriber resultSubscriber; // что вернём наружу
    private final List<Tariff> tariffs;
    private Subscriber existing; // если редактирование

    // Конструктор для ДОБАВЛЕНИЯ
    public SubscriberDialog(Frame owner, List<Tariff> tariffs) {
        this(owner, tariffs, null);
        setTitle("Добавить абонента");
    }

    // Конструктор для РЕДАКТИРОВАНИЯ (перегрузка)
    public SubscriberDialog(Frame owner, List<Tariff> tariffs, Subscriber existing) {
        super(owner, true);
        this.tariffs = tariffs;
        this.existing = existing;

        setTitle(existing == null ? "Добавить абонента" : "Изменить абонента");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // заполнение комбобокса тарифов
        for (Tariff t : tariffs) {
            tariffCombo.addItem(t);
        }

        if (existing != null) {
            fullNameField.setText(existing.getFullName());
            contractField.setText(existing.getContractNo());
            tariffCombo.setSelectedItem(existing.getTariff());
            if (existing.getCostStrategy() instanceof DiscountCostStrategy) {
                clientTypeCombo.setSelectedIndex(1);
            } else {
                clientTypeCombo.setSelectedIndex(0);
            }
        }

        JPanel fields = new JPanel(new GridLayout(4, 2, 5, 5));
        fields.add(new JLabel("ФИО:"));
        fields.add(fullNameField);
        fields.add(new JLabel("Договор:"));
        fields.add(contractField);
        fields.add(new JLabel("Тариф:"));
        fields.add(tariffCombo);
        fields.add(new JLabel("Тип клиента:"));
        fields.add(clientTypeCombo);

        JButton okButton = new JButton("ОК");
        JButton cancelButton = new JButton("Отмена");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(okButton);
        buttons.add(cancelButton);

        okButton.addActionListener(e -> onOk());
        cancelButton.addActionListener(e -> {
            resultSubscriber = null;
            dispose();
        });

        getContentPane().setLayout(new BorderLayout(10, 10));
        getContentPane().add(fields, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }

    private void onOk() {
        String fio = fullNameField.getText().trim();
        String contract = contractField.getText().trim();
        Tariff tariff = (Tariff) tariffCombo.getSelectedItem();

        if (!Pattern.matches("^[А-Яа-яA-Za-zЁё\\s-]{3,}$", fio)) {
            JOptionPane.showMessageDialog(this, "Некорректное ФИО.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!Pattern.matches("^\\d{6,10}$", contract)) {
            JOptionPane.showMessageDialog(this, "Номер договора — 6-10 цифр.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (tariff == null) {
            JOptionPane.showMessageDialog(this, "Выберите тариф.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        CostStrategy strategy =
                clientTypeCombo.getSelectedIndex() == 1
                        ? new DiscountCostStrategy()
                        : new NormalCostStrategy();

        if (existing == null) {
            // создаём нового
            resultSubscriber = new Subscriber(fio, contract, tariff, strategy);
        } else {
            // редактируем существующего
            existing.setTariff(tariff);
            existing.setCostStrategy(strategy);
            // ФИО и договор можно тоже обновить, если хочешь:
            // (понадобятся сеттеры в Subscriber)
            resultSubscriber = existing;
        }

        dispose();
    }

    public Subscriber getResultSubscriber() {
        return resultSubscriber;
    }
}
