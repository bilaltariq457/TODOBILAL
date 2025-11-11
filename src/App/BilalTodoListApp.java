import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Bilal To Do List - Final Enhanced Version
 * Features:
 * - Add / Update / Delete tasks
 * - Mark Completed
 * - Priority & Category
 * - Date dropdowns (day / month / year)
 * - Colorful GUI
 * - File save/load
 */
public class BilalTodoListApp extends JFrame {

    // ==== ENUMS & MODELS ====
    enum Priority { LOW, MEDIUM, HIGH }

    static class Category {
        private final String name;
        public Category(String name) { this.name = name; }
        public String getName() { return name; }
        @Override public String toString() { return name; }
    }

    static class Task {
        private String title;
        private String description;
        private LocalDate dueDate;
        private Priority priority;
        private Category category;
        private boolean completed;

        public Task(String title, String desc, LocalDate date, Priority p, Category c) {
            this.title = title;
            this.description = desc;
            this.dueDate = date;
            this.priority = p;
            this.category = c;
            this.completed = false;
        }

        public String getTitle() { return title; }
        public void setTitle(String t) { title = t; }
        public String getDescription() { return description; }
        public void setDescription(String d) { description = d; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate d) { dueDate = d; }
        public Priority getPriority() { return priority; }
        public void setPriority(Priority p) { priority = p; }
        public Category getCategory() { return category; }
        public void setCategory(Category c) { category = c; }
        public boolean isCompleted() { return completed; }
        public void markCompleted() { completed = true; }

        @Override
        public String toString() {
            return (completed ? "[✔] " : "[ ] ") +
                    title + " (" + priority + ") - " +
                    (dueDate == null ? "No Date" : dueDate);
        }

        public String toCSV() {
            return title + "|" + description + "|" +
                    (dueDate == null ? "null" : dueDate.toString()) + "|" +
                    priority + "|" + category.getName() + "|" + completed;
        }

        public static Task fromCSV(String line) {
            String[] p = line.split("\\|");
            if (p.length < 6) return null;
            Task t = new Task(
                    p[0], p[1],
                    "null".equals(p[2]) ? null : LocalDate.parse(p[2]),
                    Priority.valueOf(p[3]),
                    new Category(p[4])
            );
            if (Boolean.parseBoolean(p[5])) t.markCompleted();
            return t;
        }
    }

    static class TaskManager {
        private final ArrayList<Task> tasks = new ArrayList<>();
        private final File file = new File("tasks.txt");

        public ArrayList<Task> getTasks() { return tasks; }
        public void add(Task t) { tasks.add(t); }
        public void remove(Task t) { tasks.remove(t); }
        public void sortByPriority() {
            tasks.sort(Comparator.comparing(Task::getPriority).reversed());
        }

        public void save() {
            try (PrintWriter pw = new PrintWriter(file)) {
                for (Task t : tasks) pw.println(t.toCSV());
            } catch (IOException e) { e.printStackTrace(); }
        }

        public void load() {
            tasks.clear();
            if (!file.exists()) return;
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String l;
                while ((l = br.readLine()) != null) {
                    Task t = Task.fromCSV(l);
                    if (t != null) tasks.add(t);
                }
            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    // ==== COMPONENTS ====
    private final TaskManager manager = new TaskManager();
    private final DefaultListModel<Task> listModel = new DefaultListModel<>();
    private final JList<Task> list = new JList<>(listModel);
    private final JTextField titleField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JComboBox<Integer> dayBox;
    private final JComboBox<String> monthBox;
    private final JComboBox<Integer> yearBox;

    private final JButton addBtn = new JButton("Add Task");
    private final JButton updateBtn = new JButton("Update Task");
    private final JButton deleteBtn = new JButton("Delete Task");
    private final JButton doneBtn = new JButton("Mark Completed");
    private final JButton sortBtn = new JButton("Sort by Priority");
    private final JButton saveBtn = new JButton("Save Tasks");

    public BilalTodoListApp() {
        setTitle("Bilal To Do List");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 550);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // ==== COLORS ====
        Color bg = new Color(240, 250, 250);
        Color panelColor = new Color(220, 245, 245);
        Color accent = new Color(0, 128, 128);
        Color accentDark = new Color(0, 90, 90);

        getContentPane().setBackground(bg);

        // ==== HEADING ====
        JLabel heading = new JLabel("Bilal To Do List", SwingConstants.CENTER);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 28));
        heading.setForeground(accentDark);
        heading.setBorder(new EmptyBorder(12, 0, 12, 0));
        add(heading, BorderLayout.NORTH);

        // ==== LEFT PANEL (List) ====
        manager.load();
        for (Task t : manager.getTasks()) listModel.addElement(t);

        list.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        list.setSelectionBackground(accent);
        list.setSelectionForeground(Color.WHITE);

        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Task t) {
                    if (t.isCompleted()) setForeground(Color.GRAY);
                    else setForeground(Color.BLACK);
                }
                return c;
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createTitledBorder("Your Tasks"));
        add(scroll, BorderLayout.CENTER);

        // ==== RIGHT PANEL (Form + Buttons) ====
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(panelColor);
        right.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Date dropdowns
        Integer[] days = new Integer[31];
        for (int i = 1; i <= 31; i++) days[i - 1] = i;
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul",
                           "Aug", "Sep", "Oct", "Nov", "Dec"};
        Integer[] years = new Integer[10];
        int currY = LocalDate.now().getYear();
        for (int i = 0; i < 10; i++) years[i] = currY + i;
        dayBox = new JComboBox<>(days);
        monthBox = new JComboBox<>(months);
        yearBox = new JComboBox<>(years);

        // Categories
        categoryBox.addItem(new Category("Work"));
        categoryBox.addItem(new Category("Personal"));
        categoryBox.addItem(new Category("Study"));
        categoryBox.addItem(new Category("Health"));
        categoryBox.setEditable(true);

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.setOpaque(false);

        form.add(new JLabel("Title:")); form.add(titleField);
        form.add(new JLabel("Description:")); form.add(descField);
        form.add(new JLabel("Due Date:"));
        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        datePanel.setOpaque(false);
        datePanel.add(dayBox);
        datePanel.add(monthBox);
        datePanel.add(yearBox);
        form.add(datePanel);
        form.add(new JLabel("Priority:")); form.add(priorityBox);
        form.add(new JLabel("Category:")); form.add(categoryBox);

        right.add(form, BorderLayout.NORTH);

        // ==== BUTTONS ====
        JPanel buttons = new JPanel(new GridLayout(0, 1, 6, 6));
        buttons.setOpaque(false);
        styleButton(addBtn, new Color(0, 180, 100), Color.WHITE);
        styleButton(updateBtn, new Color(0, 120, 255), Color.WHITE);
        styleButton(deleteBtn, new Color(200, 60, 60), Color.WHITE);
        styleButton(doneBtn, new Color(255, 170, 0), Color.BLACK);
        styleButton(sortBtn, new Color(90, 90, 90), Color.WHITE);
        styleButton(saveBtn, accent, Color.WHITE);

        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(doneBtn);
        buttons.add(sortBtn);
        buttons.add(saveBtn);
        right.add(buttons, BorderLayout.CENTER);

        add(right, BorderLayout.EAST);

        // ==== EVENT HANDLERS ====
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) populateFields(list.getSelectedValue());
        });

        addBtn.addActionListener(e -> addTask());
        updateBtn.addActionListener(e -> updateTask());
        deleteBtn.addActionListener(e -> deleteTask());
        doneBtn.addActionListener(e -> completeTask());
        sortBtn.addActionListener(e -> sortTasks());
        saveBtn.addActionListener(e -> saveTasks());
    }

    // ==== METHODS ====
    private void styleButton(JButton b, Color bg, Color fg) {
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(MouseEvent evt) { b.setBackground(bg.darker()); }
            public void mouseExited(MouseEvent evt) { b.setBackground(bg); }
        });
    }

    private void populateFields(Task t) {
        if (t == null) return;
        titleField.setText(t.getTitle());
        descField.setText(t.getDescription());
        if (t.getDueDate() != null) {
            LocalDate d = t.getDueDate();
            dayBox.setSelectedItem(d.getDayOfMonth());
            monthBox.setSelectedIndex(d.getMonthValue() - 1);
            yearBox.setSelectedItem(d.getYear());
        }
        priorityBox.setSelectedItem(t.getPriority());
        categoryBox.setSelectedItem(t.getCategory());
    }

    private void addTask() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a title!");
            return;
        }

        LocalDate date = LocalDate.of(
                (int) yearBox.getSelectedItem(),
                monthBox.getSelectedIndex() + 1,
                (int) dayBox.getSelectedItem()
        );
        Category cat = new Category(categoryBox.getSelectedItem().toString());
        Task t = new Task(title, descField.getText(), date,
                (Priority) priorityBox.getSelectedItem(), cat);
        manager.add(t);
        listModel.addElement(t);
        clearFields();
    }

    private void updateTask() {
        int index = list.getSelectedIndex();
        if (index == -1) {
            JOptionPane.showMessageDialog(this, "Please select a task to update!");
            return;
        }

        Task t = listModel.getElementAt(index);
        String newTitle = titleField.getText().trim();
        if (newTitle.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title cannot be empty!");
            return;
        }

        LocalDate newDate = LocalDate.of(
                (int) yearBox.getSelectedItem(),
                monthBox.getSelectedIndex() + 1,
                (int) dayBox.getSelectedItem()
        );

        t.setTitle(newTitle);
        t.setDescription(descField.getText());
        t.setDueDate(newDate);
        t.setPriority((Priority) priorityBox.getSelectedItem());
        t.setCategory(new Category(categoryBox.getSelectedItem().toString()));

        listModel.setElementAt(t, index); // refresh the list visually
        list.repaint();

        JOptionPane.showMessageDialog(this, "Task updated successfully!");
    }

    private void deleteTask() {
        Task t = list.getSelectedValue();
        if (t == null) return;
        manager.remove(t);
        listModel.removeElement(t);
    }

    private void completeTask() {
        Task t = list.getSelectedValue();
        if (t == null) return;
        t.markCompleted();
        list.repaint();
    }

    private void sortTasks() {
        manager.sortByPriority();
        listModel.clear();
        manager.getTasks().forEach(listModel::addElement);
    }

    private void saveTasks() {
        manager.save();
        JOptionPane.showMessageDialog(this, "Tasks saved successfully!");
    }

    private void clearFields() {
        titleField.setText("");
        descField.setText("");
              JOptionPane.showMessageDialog(this, "Tasks saved successfully!");
        
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BilalTodoListApp().setVisible(true));
    }
}
