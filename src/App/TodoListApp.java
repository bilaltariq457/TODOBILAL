/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package App;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * TODO List Application - Swing Version
 * Features: CRUD, Priority, Categories, Save/Load to File
 * CLO2: OOP Design
 * CLO4: GUI & Implementation
 */
public class TodoListApp extends JFrame {

    // ====== Model Classes ======
    enum Priority {
        LOW, MEDIUM, HIGH
    }

    static class Category {
        private String name;

        public Category(String name) {
            this.name = name == null || name.isEmpty() ? "General" : name;
        }

        public String getName() { return name; }
        public String toString() { return name; }
    }

    static class Task {
        private String title;
        private String description;
        private LocalDate dueDate;
        private Priority priority;
        private Category category;

        private static final DateTimeFormatter F = DateTimeFormatter.ISO_LOCAL_DATE;

        public Task(String title, String desc, LocalDate dueDate, Priority priority, Category category) {
            this.title = title;
            this.description = desc;
            this.dueDate = dueDate;
            this.priority = priority;
            this.category = category;
        }

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public LocalDate getDueDate() { return dueDate; }
        public Priority getPriority() { return priority; }
        public Category getCategory() { return category; }

        public void setTitle(String title) { this.title = title; }
        public void setDescription(String desc) { this.description = desc; }
        public void setDueDate(LocalDate due) { this.dueDate = due; }
        public void setPriority(Priority pr) { this.priority = pr; }
        public void setCategory(Category cat) { this.category = cat; }

        public String toCSV() {
            String due = (dueDate == null ? "" : dueDate.format(F));
            return String.join("|", title, description.replace("|", "/"), due, priority.name(), category.getName());
        }

        public static Task fromCSV(String line) {
            try {
                String[] p = line.split("\\|");
                String title = p[0];
                String desc = p[1];
                LocalDate due = p[2].isEmpty() ? null : LocalDate.parse(p[2], F);
                Priority pr = Priority.valueOf(p[3]);
                Category cat = new Category(p[4]);
                return new Task(title, desc, due, pr, cat);
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        public String toString() {
            return "[" + priority + "] " + title + " (" + category + ")";
        }
    }

    // ====== Task Manager ======
    static class TaskManager {
        private java.util.List<Task> tasks = new ArrayList<>();
        private File file = new File("tasks.txt");

        public List<Task> getTasks() { return tasks; }

        public void addTask(Task t) { tasks.add(t); }

        public void removeTask(Task t) { tasks.remove(t); }

        public void updateTask(int index, Task t) { tasks.set(index, t); }

        public void sortByPriority() {
            tasks.sort(Comparator.comparing(Task::getPriority).reversed());
        }

        public void save() throws IOException {
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                for (Task t : tasks) pw.println(t.toCSV());
            }
        }

        public void load() {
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
    }

    // ====== GUI ======
    private TaskManager manager = new TaskManager();
    private DefaultListModel<Task> listModel = new DefaultListModel<>();
    private JList<Task> taskList = new JList<>(listModel);

    private JTextField titleField = new JTextField();
    private JTextArea descArea = new JTextArea(3, 20);
    private JTextField dueField = new JTextField("YYYY-MM-DD");
    private JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private JTextField categoryField = new JTextField();

    public TodoListApp() {
        super("TODO List Application (Swing)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 500);
        setLocationRelativeTo(null);

        manager.load();
        for (Task t : manager.getTasks()) listModel.addElement(t);

        JPanel formPanel = new JPanel(new GridLayout(6, 2, 5, 5));
        formPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        formPanel.add(new JLabel("Title:"));
        formPanel.add(titleField);
        formPanel.add(new JLabel("Description:"));
        formPanel.add(new JScrollPane(descArea));
        formPanel.add(new JLabel("Due Date (YYYY-MM-DD):"));
        formPanel.add(dueField);
        formPanel.add(new JLabel("Priority:"));
        formPanel.add(priorityBox);
        formPanel.add(new JLabel("Category:"));
        formPanel.add(categoryField);

        JButton addBtn = new JButton("Add Task");
        JButton editBtn = new JButton("Edit Task");
        JButton delBtn = new JButton("Delete Task");
        JButton saveBtn = new JButton("Save to File");
        JButton sortBtn = new JButton("Sort by Priority");

        JPanel btnPanel = new JPanel();
        btnPanel.add(addBtn);
        btnPanel.add(editBtn);
        btnPanel.add(delBtn);
        btnPanel.add(saveBtn);
        btnPanel.add(sortBtn);

        JScrollPane listScroll = new JScrollPane(taskList);
        listScroll.setPreferredSize(new Dimension(250, 400));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listScroll, formPanel);
        splitPane.setDividerLocation(250);

        add(splitPane, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);

        // ========== EVENT HANDLERS ==========
        addBtn.addActionListener(e -> addTask());
        delBtn.addActionListener(e -> deleteTask());
        editBtn.addActionListener(e -> editTask());
        saveBtn.addActionListener(e -> saveTasks());
        sortBtn.addActionListener(e -> sortTasks());
    }

    private void addTask() {
        try {
            String title = titleField.getText().trim();
            String desc = descArea.getText().trim();
            LocalDate due = dueField.getText().trim().isEmpty() ? null : LocalDate.parse(dueField.getText().trim());
            Priority pr = (Priority) priorityBox.getSelectedItem();
            Category cat = new Category(categoryField.getText().trim());
            Task t = new Task(title, desc, due, pr, cat);
            manager.addTask(t);
            listModel.addElement(t);
            clearFields();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error adding task: " + e.getMessage());
        }
    }

    private void editTask() {
        int idx = taskList.getSelectedIndex();
        if (idx < 0) {
            JOptionPane.showMessageDialog(this, "Select a task to edit");
            return;
        }
        Task t = manager.getTasks().get(idx);
        titleField.setText(t.getTitle());
        descArea.setText(t.getDescription());
        dueField.setText(t.getDueDate() == null ? "" : t.getDueDate().toString());
        priorityBox.setSelectedItem(t.getPriority());
        categoryField.setText(t.getCategory().getName());

        int option = JOptionPane.showConfirmDialog(this, "Edit fields and press OK to update", "Edit Task", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            addTask(); // adds new
            manager.removeTask(t); // remove old
            listModel.removeElement(t);
        }
    }

    private void deleteTask() {
        int idx = taskList.getSelectedIndex();
        if (idx < 0) {
            JOptionPane.showMessageDialog(this, "Select a task to delete");
            return;
        }
        Task t = manager.getTasks().get(idx);
        manager.removeTask(t);
        listModel.remove(idx);
    }

    private void sortTasks() {
        manager.sortByPriority();
        listModel.clear();
        for (Task t : manager.getTasks()) listModel.addElement(t);
    }

    private void saveTasks() {
        try {
            manager.save();
            JOptionPane.showMessageDialog(this, "Tasks saved successfully!");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error saving: " + e.getMessage());
        }
    }

    private void clearFields() {
        titleField.setText("");
        descArea.setText("");
        dueField.setText("");
        categoryField.setText("");
        priorityBox.setSelectedIndex(1);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TodoListApp().setVisible(true));
    }
}
