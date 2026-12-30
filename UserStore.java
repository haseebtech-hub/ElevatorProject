import java.io.*;

/** Users kept in arrays and saved in users.txt (plain text, for learning only). */
public class UserStore {
    private static final String FILE = "users.txt";
    String[] names = new String[100];
    private String[] passwords = new String[100];
    int count = 0;

    public UserStore() {
        File f = new File(FILE);
        if (!f.exists()) return;
        try (BufferedReader in = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = in.readLine()) != null && count < names.length) {
                String[] p = line.split(",", 2);
                if (p.length == 2) { names[count] = p[0]; passwords[count] = p[1]; count++; }
            }
        } catch (IOException e) {
            System.out.println("Could not read users: " + e.getMessage());
        }
    }

    private int find(String name) {
        for (int i = 0; i < count; i++)
            if (names[i].equalsIgnoreCase(name)) return i;
        return -1;
    }

    /** Returns null on success, otherwise the error message. */
    public String register(String name, String pass) {
        if (name.isEmpty() || name.contains(",")) return "Enter a username without commas.";
        if (pass.length() < 4) return "Password needs at least 4 characters.";
        if (name.equalsIgnoreCase("admin") || find(name) >= 0) return "Username already taken.";
        if (count == names.length) return "User list is full.";
        names[count] = name;
        passwords[count] = pass;
        count++;
        save();
        return null;
    }

    public boolean login(String name, String pass) {
        int i = find(name);
        return i >= 0 && passwords[i].equals(pass);
    }

    public void delete(int index) {
        for (int i = index; i < count - 1; i++) {
            names[i] = names[i + 1];
            passwords[i] = passwords[i + 1];
        }
        count--;
        save();
    }

    private void save() {
        try (PrintWriter out = new PrintWriter(new FileWriter(FILE))) {
            for (int i = 0; i < count; i++) out.println(names[i] + "," + passwords[i]);
        } catch (IOException e) {
            System.out.println("Could not save users: " + e.getMessage());
        }
    }
}
