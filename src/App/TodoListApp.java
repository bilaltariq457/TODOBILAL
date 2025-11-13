import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.*;
import java.io.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/**
 * TodoListApp - Swing single-file application
 * - Add / Update / Delete tasks
 * - Mark as Completed
 * - Separate Day/Month/Year dropdowns for due date
 * - Saves/loads tasks to tasks.txt
 * - Top label: "Bilal To Do List"
 *
 * Paste into NetBeans as TodoListApp.java and run.
 */
public class TodoListApp extends JFrame {

    // ----- Models -----
    enum Priority {
        LOW, MEDIUM, HIGH
    }

    static class Category {
        private String name;
        public Category(String name) { this.name = name == null || name.isEmpty() ? "General" : name; }
        public String getName() { return name; }
        @Override public String toString() { return name; }
    }

    static class Task {
        private String title;
        private String description;
        private LocalDate dueDate; // nullable
        private Priority priority;
        private Category category;
        private boolean completed;

        public Task(String title, String description, LocalDate dueDate, Priority priority, Category category) {
            this.title = title;
            this.description = description;
            this.dueDate = dueDate;
            this.priority = (priority == null ? Priority.MEDIUM : priority);
            this.category = (category == null ? new Category("General") : category);
            this.completed = false;
        }

        // getters / setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }
        public Category getCategory() { return category; }
        public void setCategory(Category category) { this.category = category; }
        public boolean isCompleted() { return completed; }
        public void markCompleted() { this.completed = true; }

        @Override
        public String toString() {
            String due = (dueDate == null ? "(no due)" : dueDate.toString());
            return (completed ? "[✔] " : "[ ] ") + title + " - " + category + " - " + priority + " - " + due;
        }

        // CSV: title|description|dueDate-or-null|priority|category|completed
        public String toCSV() {
            String due = (dueDate == null ? "null" : dueDate.toString());
            String safeTitle = title.replace("|", "/");
            String safeDesc = description.replace("|", "/");
            String safeCat = category.getName().replace("|", "/");
            return String.join("|", safeTitle, safeDesc, due, priority.name(), safeCat, String.valueOf(completed));
        }

        public static Task fromCSV(String line) {
            try {
                String[] parts = line.split("\\|", -1);
                String title = parts.length > 0 ? parts[0] : "Untitled";
                String desc = parts.length > 1 ? parts[1] : "";
                String dueS = parts.length > 2 ? parts[2] : "null";
                LocalDate due = "null".equals(dueS) || dueS.isEmpty() ? null : LocalDate.parse(dueS);
                Priority p = parts.length > 3 ? Priority.valueOf(parts[3]) : Priority.MEDIUM;
                Category c = parts.length > 4 ? new Category(parts[4]) : new Category("General");
                boolean completed = parts.length > 5 && Boolean.parseBoolean(parts[5]);
                Task t = new Task(title, desc, due, p, c);
                if (completed) t.markCompleted();
                return t;
            } catch (Exception ex) {
                // if parsing fails, ignore line
                return null;
            }
        }
    }

    static class TaskManager {
        private final ArrayList<Task> tasks = new ArrayList<>();
        private final File file = new File("tasks.txt");

        public void addTask(Task t) { tasks.add(t); }
        public void removeTask(Task t) { tasks.remove(t); }
        public ArrayList<Task> getTasks() { return tasks; }

        public void saveToFile() {
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                for (Task t : tasks) pw.println(t.toCSV());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public void loadFromFile() {
            tasks.clear();
            if (!file.exists()) return;
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    Task t = Task.fromCSV(line);
                    if (t != null) tasks.add(t);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public void sortByPriority() {
            Collections.sort(tasks, Comparator.comparing(Task::getPriority).reversed());
        }
    }

    // ----- GUI components -----
    private final TaskManager manager = new TaskManager();
    private final DefaultListModel<Task> listModel = new DefaultListModel<>();
    private final JList<Task> taskJList = new JList<>(listModel);

    private final JTextField titleField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JComboBox<Integer> dayBox;
    private final JComboBox<String> monthBox;
    private final JComboBox<Integer> yearBox;
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JComboBox<Category> categoryBox = new JComboBox<>();

    // Buttons
    private final JButton addBtn = new JButton("Add Task");
    private final JButton updateBtn = new JButton("Update Task");
    private final JButton deleteBtn = new JButton("Delete Task");
    private final JButton completeBtn = new JButton("Mark as Completed");
    private final JButton sortBtn = new JButton("Sort by Priority");
    private final JButton saveBtn = new JButton("Save to File");

    public TodoListApp() {
        // init date dropdowns (day, month, year)
        Integer[] days = new Integer[31];
        for (int i = 1; i <= 31; i++) days[i - 1] = i;
        String[] months = {"January","February","March","April","May","June","July","August","September","October","November","December"};
        int startYear = LocalDate.now().getYear();
        Integer[] years = new Integer[10];
        for (int i = 0; i < 10; i++) years[i] = startYear + i;

        dayBox = new JComboBox<>(days);
        monthBox = new JComboBox<>(months);
        yearBox = new JComboBox<>(years);

        // fill some default categories
        categoryBox.addItem(new Category("Work"));
        categoryBox.addItem(new Category("Personal"));
        categoryBox.addItem(new Category("Study"));
        categoryBox.addItem(new Category("Health"));
        categoryBox.setEditable(true); // allow typing new category

        manager.loadFromFile();
        for (Task t : manager.getTasks()) listModel.addElement(t);

        initUI();
        attachListeners();
    }

    private void initUI() {
        setTitle("Bilal To Do List");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(820, 520);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8,8));

        // Top label
        JLabel titleLabel = new JLabel("Bilal To Do List", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        add(titleLabel, BorderLayout.NORTH);

        // Center: list
        taskJList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane listScroll = new JScrollPane(taskJList);
        listScroll.setPreferredSize(new Dimension(480, 400));
        add(listScroll, BorderLayout.CENTER);

        // Right: form & buttons
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BorderLayout(6,6));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));

        JPanel form = new JPanel(new GridLayout(0,1,6,6));
        form.add(new JLabel("Title:"));
        form.add(titleField);
        form.add(new JLabel("Description:"));
        form.add(descField);

        form.add(new JLabel("Due Date:"));
        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        datePanel.add(dayBox);
        datePanel.add(monthBox);
        datePanel.add(yearBox);
        form.add(datePanel);

        form.add(new JLabel("Priority:"));
        form.add(priorityBox);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);

        rightPanel.add(form, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new GridLayout(0,1,6,6));
        btnPanel.setBorder(BorderFactory.createEmptyBorder(10,0,0,0));
        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(completeBtn);
        btnPanel.add(sortBtn);
        btnPanel.add(saveBtn);

        rightPanel.add(btnPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }

    private void attachListeners() {
        // Populate fields when selection changes
        taskJList.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    Task selected = taskJList.getSelectedValue();
                    populateFields(selected);
                }
            }
        });

        addBtn.addActionListener(e -> {
            addTaskFromFields();
        });

        updateBtn.addActionListener(e -> {
            Task selected = taskJList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Select a task to update.");
                return;
            }
            updateSelectedTask(selected);
        });

        deleteBtn.addActionListener(e -> {
            Task selected = taskJList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Select a task to delete.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this, "Delete selected task?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                manager.removeTask(selected);
                listModel.removeElement(selected);
                clearFields();
            }
        });

        completeBtn.addActionListener(e -> {
            Task selected = taskJList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Select a task to mark as completed.");
                return;
            }
            selected.markCompleted();
            taskJList.repaint();
        });

        sortBtn.addActionListener(e -> {
            manager.sortByPriority();
            refreshListModel();
        });

        saveBtn.addActionListener(e -> {
            manager.saveToFile();
            JOptionPane.showMessageDialog(this, "Tasks saved to tasks.txt");
        });
    }

    private void addTaskFromFields() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title is required.");
            return;
        }
        String desc = descField.getText().trim();
        LocalDate date = getSelectedDateSafely();
        Priority pr = (Priority) priorityBox.getSelectedItem();
        Category cat = (Category) categoryBox.getSelectedItem();
        if (cat == null) cat = new Category("General");
        // if categoryBox is editable and user typed a string, ensure Category object created
        if (categoryBox.isEditable()) {
            Object editor = categoryBox.getEditor().getItem();
            if (editor != null && editor instanceof String) {
                String txt = ((String) editor).trim();
                if (!txt.isEmpty()) cat = new Category(txt);
            }
        }

        Task t = new Task(title, desc, date, pr, cat);
        manager.addTask(t);
        listModel.addElement(t);
        // if new category typed, ensure it's shown in combobox
        ensureCategoryPresent(cat);
        clearFields();
    }

    private void updateSelectedTask(Task selected) {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title is required.");
            return;
        }
        String desc = descField.getText().trim();
        LocalDate date = getSelectedDateSafely();
        Priority pr = (Priority) priorityBox.getSelectedItem();
        Category cat = (Category) categoryBox.getSelectedItem();
        if (categoryBox.isEditable()) {
            Object editor = categoryBox.getEditor().getItem();
            if (editor != null && editor instanceof String) {
                String txt = ((String) editor).trim();
                if (!txt.isEmpty()) cat = new Category(txt);
            }
        }
        selected.setTitle(title);
        selected.setDescription(desc);
        selected.setDueDate(date);
        selected.setPriority(pr);
        selected.setCategory(cat);
        ensureCategoryPresent(cat);
        // refresh JList display
        taskJList.repaint();
        JOptionPane.showMessageDialog(this, "Task updated.");
    }

    private LocalDate getSelectedDateSafely() {
        // Ensure day is valid for the chosen month/year (e.g., Feb 30 -> normalize)
        int day = (Integer) dayBox.getSelectedItem();
        int monthIndex = monthBox.getSelectedIndex() + 1; // 1-12
        int year = (Integer) yearBox.getSelectedItem();
        // clamp day to max for that month-year
        int maxDay = LocalDate.of(year, monthIndex, 1).lengthOfMonth();
        if (day > maxDay) day = maxDay;
        return LocalDate.of(year, monthIndex, day);
    }

    private void populateFields(Task t) {
        if (t == null) {
            clearFields();
            return;
        }
        titleField.setText(t.getTitle());
        descField.setText(t.getDescription());
        LocalDate d = t.getDueDate();
        if (d != null) {
            dayBox.setSelectedItem(d.getDayOfMonth());
            monthBox.setSelectedIndex(d.getMonthValue() - 1);
            // if year not present in combobox range, add it
            boolean yearExists = false;
            for (int i = 0; i < yearBox.getItemCount(); i++) {
                if (yearBox.getItemAt(i) == d.getYear()) { yearExists = true; break; }
            }
            if (!yearExists) yearBox.addItem(d.getYear());
            yearBox.setSelectedItem(d.getYear());
        } else {
            // default to today
            LocalDate now = LocalDate.now();
            dayBox.setSelectedItem(now.getDayOfMonth());
            monthBox.setSelectedIndex(now.getMonthValue() - 1);
            yearBox.setSelectedItem(now.getYear());
        }
        priorityBox.setSelectedItem(t.getPriority());
        // set category selection; if not present add it
        boolean found = false;
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            Category c = categoryBox.getItemAt(i);
            if (c.getName().equals(t.getCategory().getName())) {
                categoryBox.setSelectedIndex(i);
                found = true;
                break;
            }
        }
        if (!found) {
            categoryBox.addItem(t.getCategory());
            categoryBox.setSelectedItem(t.getCategory());
        }
    }

    private void ensureCategoryPresent(Category cat) {
        boolean present = false;
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            if (categoryBox.getItemAt(i).getName().equals(cat.getName())) { present = true; break; }
        }
        if (!present) categoryBox.addItem(cat);
    }

    private void refreshListModel() {
        listModel.clear();
        for (Task t : manager.getTasks()) listModel.addElement(t);
    }

    private void clearFields() {
        titleField.setText("");
        descField.setText("");
        LocalDate now = LocalDate.now();
        dayBox.setSelectedItem(now.getDayOfMonth());
        monthBox.setSelectedIndex(now.getMonthValue() - 1);
        yearBox.setSelectedItem(now.getYear());
        priorityBox.setSelectedItem(Priority.MEDIUM);
        // keep category as-is
        taskJList.clearSelection();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TodoListApp app = new TodoListApp();
            app.setVisible(true);
        });
    }
}
