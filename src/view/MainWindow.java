package view;

import model.InternetOperator;
import model.ServiceType;
import model.Subscriber;
import model.Tariff;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.List;

public class MainWindow extends JFrame {

    private final InternetOperator operator;
    private final JTable table;
    private final DefaultTableModel tableModel;

    public MainWindow(InternetOperator operator) {
        System.out.println("MainWindow ctor start");
        this.operator = operator;

        // Если БД и списки пустые, добавим пару тарифов для примера
        if (operator.getTariffs().isEmpty()) {
            operator.addTariff(new Tariff("Интернет базовый", 100, ServiceType.INTERNET));
            operator.addTariff(new Tariff("ТВ стандарт", 50, ServiceType.TV));
        }

        setTitle("Интернет-оператор (PostgreSQL Edition)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // --- Меню Файл ---
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("Файл");
        JMenuItem openItem = new JMenuItem("Открыть (Импорт в БД)...");
        JMenuItem saveItem = new JMenuItem("Сохранить (Экспорт из БД)...");

        fileMenu.add(openItem);
        fileMenu.add(saveItem);
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);

        // --- Таблица ---
        tableModel = new DefaultTableModel(
                new Object[]{"ФИО", "Договор", "Тариф", "Сумма, руб."},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setAutoCreateRowSorter(true);
        // Делаем таблицу прозрачной для фона
        table.setOpaque(false);
        ((JComponent) table.getDefaultRenderer(Object.class)).setOpaque(false);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);

        // --- Кнопки ---
        JButton addButton = new JButton("Добавить");
        JButton editButton = new JButton("Изменить");
        JButton deleteButton = new JButton("Удалить");
        JButton trafficButton = new JButton("Трафик...");
        JButton totalButton = new JButton("Общая стоимость");
        JButton maxButton = new JButton("Макс. клиент");

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonsPanel.setOpaque(false); // прозрачность для фона
        buttonsPanel.add(addButton);
        buttonsPanel.add(editButton);
        buttonsPanel.add(deleteButton);
        buttonsPanel.add(trafficButton);
        buttonsPanel.add(totalButton);
        buttonsPanel.add(maxButton);

        // --- ФОН ---
        Image bgImage = null;
        try {
            // Убедись, что путь правильный!
            File f = new File("/Users/artemkiriluk/Desktop/background.jpg");
            if (f.exists()) {
                bgImage = javax.imageio.ImageIO.read(f);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        BackgroundPanel root = new BackgroundPanel(bgImage);
        root.setPreferredSize(new Dimension(900, 500));
        root.add(scrollPane, BorderLayout.CENTER);
        root.add(buttonsPanel, BorderLayout.SOUTH);

        setContentPane(root);

        // --- Обработчики событий ---

        // 1. Добавить
        addButton.addActionListener(e -> {
            if (operator.getTariffs().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Нет тарифов! Добавьте их в коде или импортируйте файл.", "Ошибка", JOptionPane.WARNING_MESSAGE);
                return;
            }
            SubscriberDialog dialog = new SubscriberDialog(this, operator.getTariffs());
            dialog.setVisible(true);

            Subscriber created = dialog.getResultSubscriber();
            if (created != null) {
                operator.addSubscriber(created); // Добавит в память и в БД
                refreshTable();
            }
        });

        // 2. Изменить (Update)
        editButton.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Выберите абонента", "Инфо", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            Subscriber selected = operator.getSubscribers().get(modelRow);

            SubscriberDialog dialog = new SubscriberDialog(this, operator.getTariffs(), selected);
            dialog.setVisible(true);

            // ВАЖНО: После закрытия диалога обновляем запись в БД
            operator.updateSubscriberInDb(selected);
            refreshTable();
        });

        // 3. Удалить
        deleteButton.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Выберите абонента", "Инфо", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this, "Удалить абонента?", "Подтверждение", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                int modelRow = table.convertRowIndexToModel(viewRow);
                Subscriber selected = operator.getSubscribers().get(modelRow);
                operator.removeSubscriber(selected); // Удалит из памяти и из БД
                refreshTable();
            }
        });

        // 4. Трафик
        trafficButton.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Выберите абонента", "Инфо", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            Subscriber selected = operator.getSubscribers().get(modelRow);

            TrafficDialog dialog = new TrafficDialog(this);
            dialog.setVisible(true);

            Double gb = dialog.getGbResult();
            String date = dialog.getDateResult();
            if (gb != null && date != null) {
                // ВАЖНО: Вызываем метод оператора, чтобы записать в БД
                operator.addTrafficToSubscriber(selected, gb, date);
                refreshTable();
            }
        });

        // 5. Общая стоимость
        totalButton.addActionListener(e -> {
            double total = operator.getTotalTrafficCost();
            JOptionPane.showMessageDialog(this, "Общая стоимость трафика: " + total + " руб.", "Итог", JOptionPane.INFORMATION_MESSAGE);
        });

        // 6. Макс. клиент
        maxButton.addActionListener(e -> {
            Subscriber max = operator.findMaxCostSubscriber();
            if (max == null) {
                JOptionPane.showMessageDialog(this, "Нет данных", "Инфо", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Клиент: ").append(max.getFullName())
                    .append("\nДоговор: ").append(max.getContractNo())
                    .append("\nСумма: ").append(max.getTotalCost()).append(" руб.\n");

            JOptionPane.showMessageDialog(this, sb.toString(), "Максимальный клиент", JOptionPane.INFORMATION_MESSAGE);
        });

        // 7. Открыть (Импорт: Файл -> БД)
        openItem.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            int res = chooser.showOpenDialog(this);
            if (res == JFileChooser.APPROVE_OPTION) {
                try {
                    operator.loadFromFileToDb(chooser.getSelectedFile());
                    refreshTable();
                    JOptionPane.showMessageDialog(this, "Данные загружены из файла в БД Postgres!");
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        // 8. Сохранить (Экспорт: БД -> Файл)
        saveItem.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            int res = chooser.showSaveDialog(this);
            if (res == JFileChooser.APPROVE_OPTION) {
                try {
                    operator.saveFromDbToFile(chooser.getSelectedFile());
                    JOptionPane.showMessageDialog(this, "Данные сохранены в файл!");
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        // Финальная настройка
        pack();
        setLocationRelativeTo(null);
        refreshTable(); // Загрузит данные, которые считались из БД при старте
    }

    public void refreshTable() {
        tableModel.setRowCount(0);
        List<Subscriber> subs = operator.getSubscribers();
        for (Subscriber s : subs) {
            tableModel.addRow(new Object[]{
                    s.getFullName(),
                    s.getContractNo(),
                    s.getTariff() != null ? s.getTariff().getName() : "",
                    s.getTotalCost()
            });
        }
    }
}
