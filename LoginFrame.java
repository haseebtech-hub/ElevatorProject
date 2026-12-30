import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class LoginFrame extends JFrame {
    private final UserStore users = new UserStore();
    private final JTextField name = new JTextField();
    private final JPasswordField pass = new JPasswordField();

    public LoginFrame() {
        super("Elevator Scheduling System - Login");

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(ElevatorFrame.NAVY);
        left.setBorder(BorderFactory.createEmptyBorder(40, 32, 40, 32));
        left.setPreferredSize(new Dimension(300, 400));
        left.add(Box.createVerticalGlue());
        left.add(text("ELEVATOR", 32, Font.BOLD, Color.WHITE));
        left.add(text("Scheduling System", 18, Font.PLAIN, new Color(110, 200, 240)));
        left.add(Box.createVerticalStrut(26));
        Color soft = new Color(170, 185, 210);
        left.add(text("FCFS and SCAN algorithms", 13, Font.PLAIN, soft));
        left.add(Box.createVerticalStrut(6));
        left.add(text("Doubly linked list request queue", 13, Font.PLAIN, soft));
        left.add(Box.createVerticalStrut(6));
        left.add(text("Stack based undo", 13, Font.PLAIN, soft));
        left.add(Box.createVerticalGlue());

        style(name);
        style(pass);
        ElevatorFrame.Btn login = new ElevatorFrame.Btn("Login", ElevatorFrame.ACCENT).size(240, 42);
        ElevatorFrame.Btn register = new ElevatorFrame.Btn("Register new user", ElevatorFrame.KEY).size(240, 42);
        for (JComponent c : new JComponent[]{login, register}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        }

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setBackground(Color.WHITE);
        right.setBorder(BorderFactory.createEmptyBorder(40, 44, 40, 44));
        right.add(text("Welcome", 26, Font.BOLD, ElevatorFrame.TEXT));
        right.add(text("Login to continue", 13, Font.PLAIN, ElevatorFrame.MUTED));
        right.add(Box.createVerticalStrut(22));
        right.add(text("Username", 12, Font.BOLD, ElevatorFrame.TEXT));
        right.add(Box.createVerticalStrut(4));
        right.add(name);
        right.add(Box.createVerticalStrut(14));
        right.add(text("Password", 12, Font.BOLD, ElevatorFrame.TEXT));
        right.add(Box.createVerticalStrut(4));
        right.add(pass);
        right.add(Box.createVerticalStrut(22));
        right.add(login);
        right.add(Box.createVerticalStrut(10));
        right.add(register);
        right.add(Box.createVerticalStrut(10));
        right.add(text("New user? Register first, then login.", 11, Font.PLAIN, ElevatorFrame.MUTED));

        login.addActionListener(e -> login());
        register.addActionListener(e -> {
            String error = users.register(name.getText().trim(), password());
            message(error == null ? "Registered! Now press Login." : error);
        });

        add(left, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        getRootPane().setDefaultButton(login);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    private static JLabel text(String s, int size, int style, Color c) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("Segoe UI", style, size));
        l.setForeground(c);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static void style(JTextField f) {
        f.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 208, 222)),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        f.setPreferredSize(new Dimension(240, 38));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private String password() { return new String(pass.getPassword()); }

    private void message(String text) { JOptionPane.showMessageDialog(this, text); }

    private void login() {
        String user = name.getText().trim();
        if (user.equals("admin") && password().equals("admin123")) {
            pass.setText("");
            showAdmin();
        } else if (users.login(user, password())) {
            dispose();
            new ElevatorFrame(user).setVisible(true);
        } else {
            message("Wrong username or password. New users must register first.");
        }
    }

    private void showAdmin() {
        while (true) {
            JList<String> list = new JList<>(Arrays.copyOf(users.names, users.count));
            Object[] options = {"Delete selected", "Close"};
            int choice = JOptionPane.showOptionDialog(this, new JScrollPane(list),
                    "Admin - Registered users (" + users.count + ")", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
            if (choice != 0) return;
            if (list.getSelectedIndex() >= 0) users.delete(list.getSelectedIndex());
        }
    }
}
