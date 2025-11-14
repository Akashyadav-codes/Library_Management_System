import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class LibrarySystem extends JFrame {
    private Connection conn;

    public LibrarySystem() {
        setTitle("📚 Library Management System");
        setSize(400, 300);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        connectDB();
        showLoginPage();
    }

    // ✅ CONNECT DATABASE (XAMPP VERSION)
    private void connectDB() {
        try {
            String url = "jdbc:mysql://localhost:3306/library_db";
            String user = "root";  
            String password = ""; // XAMPP default

            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(url, user, password);
            System.out.println("✅ Connected to XAMPP MySQL!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "❌ Database connection failed!\n" + e.getMessage());
            System.exit(0);
        }
    }

    // ✅ LOGIN PAGE
    private void showLoginPage() {
        JFrame loginFrame = new JFrame("Library Login");
        loginFrame.setSize(350, 200);
        loginFrame.setLayout(new GridLayout(3, 2, 10, 10));
        loginFrame.setLocationRelativeTo(null);

        JLabel userLabel = new JLabel("Username:");
        JTextField userField = new JTextField();
        JLabel passLabel = new JLabel("Password:");
        JPasswordField passField = new JPasswordField();
        JButton loginBtn = new JButton("Login");

        loginFrame.add(userLabel);
        loginFrame.add(userField);
        loginFrame.add(passLabel);
        loginFrame.add(passField);
        loginFrame.add(new JLabel(""));
        loginFrame.add(loginBtn);

        loginBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword()).trim();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(loginFrame, "⚠️ Please fill all fields!");
                return;
            }

            authenticateUser(username, password, loginFrame);
        });

        loginFrame.setVisible(true);
    }

    // ✅ AUTHENTICATION
    private void authenticateUser(String username, String password, JFrame frame) {
        String query = "SELECT role FROM users WHERE username=? AND password=?";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String role = rs.getString("role");
                frame.dispose();
                if ("admin".equalsIgnoreCase(role))
                    showAdminDashboard();
                else
                    showStudentDashboard(username);
            } else {
                JOptionPane.showMessageDialog(frame, "❌ Invalid credentials!");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(frame, "Database Error: " + e.getMessage());
        }
    }

    // ✅ ADMIN DASHBOARD
    private void showAdminDashboard() {
        JFrame adminFrame = new JFrame("👑 Admin Dashboard");
        adminFrame.setSize(700, 400);
        adminFrame.setLayout(new FlowLayout());
        adminFrame.setLocationRelativeTo(null);

        JButton addBookBtn = new JButton("➕ Add Book");
        JButton viewBooksBtn = new JButton("📖 View Books");
        JButton issueBookBtn = new JButton("📦 Issue Book");
        JButton returnBookBtn = new JButton("🔁 Return Book");
        JButton viewHistoryBtn = new JButton("🕒 View Issue History");

        adminFrame.add(addBookBtn);
        adminFrame.add(viewBooksBtn);
        adminFrame.add(issueBookBtn);
        adminFrame.add(returnBookBtn);
        adminFrame.add(viewHistoryBtn);

        addBookBtn.addActionListener(e -> addBookDialog());
        viewBooksBtn.addActionListener(e -> displayBooks());
        issueBookBtn.addActionListener(e -> issueBook());
        returnBookBtn.addActionListener(e -> returnBook());
        viewHistoryBtn.addActionListener(e -> viewIssueHistory());

        adminFrame.setVisible(true);
    }

    // ✅ STUDENT DASHBOARD
    private void showStudentDashboard(String username) {
        JFrame studentFrame = new JFrame("🎓 Student Dashboard - " + username);
        studentFrame.setSize(600, 300);
        studentFrame.setLayout(new FlowLayout());
        studentFrame.setLocationRelativeTo(null);

        JButton searchBookBtn = new JButton("🔍 Search Book");
        JButton viewBooksBtn = new JButton("📚 View All Books");
        JButton viewIssuedBtn = new JButton("📦 My Issued Books");

        studentFrame.add(searchBookBtn);
        studentFrame.add(viewBooksBtn);
        studentFrame.add(viewIssuedBtn);

        searchBookBtn.addActionListener(e -> searchBook());
        viewBooksBtn.addActionListener(e -> displayBooks());
        viewIssuedBtn.addActionListener(e -> viewStudentIssued(username));

        studentFrame.setVisible(true);
    }

    // ✅ ADD BOOK
    private void addBookDialog() {
        JTextField titleField = new JTextField();
        JTextField authorField = new JTextField();
        JTextField categoryField = new JTextField();
        JTextField quantityField = new JTextField();

        Object[] fields = {
            "Title:", titleField,
            "Author:", authorField,
            "Category:", categoryField,
            "Quantity:", quantityField
        };

        int option = JOptionPane.showConfirmDialog(null, fields, "Add Book", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String query = "INSERT INTO books (title, author, category, quantity) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, titleField.getText());
                ps.setString(2, authorField.getText());
                ps.setString(3, categoryField.getText());
                ps.setInt(4, Integer.parseInt(quantityField.getText()));
                ps.executeUpdate();
                JOptionPane.showMessageDialog(null, "✅ Book Added Successfully!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Error adding book: " + e.getMessage());
            }
        }
    }

    // ✅ ISSUE BOOK
    private void issueBook() {
        JTextField idField = new JTextField();
        JTextField userField = new JTextField();

        Object[] input = {
            "Book ID:", idField,
            "Student Username:", userField
        };

        int option = JOptionPane.showConfirmDialog(null, input, "Issue Book", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String query = "UPDATE books SET quantity=quantity-1, issued=TRUE, issued_to=?, due_date=? WHERE id=? AND quantity>0";
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, userField.getText());
                ps.setDate(2, Date.valueOf(LocalDate.now().plusDays(7)));
                ps.setInt(3, Integer.parseInt(idField.getText()));
                int rows = ps.executeUpdate();

                if (rows > 0) {
                    PreparedStatement hist = conn.prepareStatement(
                            "INSERT INTO issue_history (book_id, username, issue_date) VALUES (?, ?, ?)");
                    hist.setInt(1, Integer.parseInt(idField.getText()));
                    hist.setString(2, userField.getText());
                    hist.setDate(3, Date.valueOf(LocalDate.now()));
                    hist.executeUpdate();

                    JOptionPane.showMessageDialog(null, "📦 Book Issued Successfully!");
                } else {
                    JOptionPane.showMessageDialog(null, "⚠️ Book not available!");
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Error issuing book: " + e.getMessage());
            }
        }
    }

    // ✅ RETURN BOOK
    private void returnBook() {
        String id = JOptionPane.showInputDialog("Enter Book ID to return:");
        if (id == null || id.trim().isEmpty()) return;

        try {
            String updateBook = "UPDATE books SET quantity=quantity+1, issued=FALSE, issued_to=NULL, due_date=NULL WHERE id=?";
            try (PreparedStatement ps = conn.prepareStatement(updateBook)) {
                ps.setInt(1, Integer.parseInt(id));
                int rows = ps.executeUpdate();

                if (rows > 0) {
                    String updateHistory = "UPDATE issue_history SET return_date=? WHERE book_id=? AND return_date IS NULL";
                    try (PreparedStatement ps2 = conn.prepareStatement(updateHistory)) {
                        ps2.setDate(1, Date.valueOf(LocalDate.now()));
                        ps2.setInt(2, Integer.parseInt(id));
                        ps2.executeUpdate();
                    }

                    JOptionPane.showMessageDialog(null, "✅ Book Returned Successfully!");
                } else {
                    JOptionPane.showMessageDialog(null, "⚠️ Book not found or already returned!");
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error returning book: " + e.getMessage());
        }
    }

    // ✅ VIEW ISSUE HISTORY
    private void viewIssueHistory() {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM issue_history")) {

            StringBuilder sb = new StringBuilder("ID | Book ID | Username | Issue Date | Return Date\n");
            while (rs.next()) {
                sb.append(String.format("%d | %d | %s | %s | %s\n",
                        rs.getInt("id"), rs.getInt("book_id"),
                        rs.getString("username"),
                        rs.getDate("issue_date"),
                        rs.getDate("return_date")));
            }

            showTextDialog("🕒 Issue History", sb.toString());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error: " + e.getMessage());
        }
    }

    // ✅ STUDENT ISSUED BOOKS
    private void viewStudentIssued(String username) {
        String query = "SELECT * FROM books WHERE issued_to=?";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();

            StringBuilder sb = new StringBuilder("My Issued Books:\n");
            while (rs.next()) {
                sb.append(String.format("%d | %s | %s | Due: %s\n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getDate("due_date")));
            }

            showTextDialog("📦 My Issued Books", sb.toString());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error: " + e.getMessage());
        }
    }

    // ✅ SEARCH BOOK
    private void searchBook() {
        String keyword = JOptionPane.showInputDialog("Enter keyword (title/author/category):");
        if (keyword == null || keyword.trim().isEmpty()) return;

        String query = "SELECT * FROM books WHERE title LIKE ? OR author LIKE ? OR category LIKE ?";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            String like = "%" + keyword + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);

            ResultSet rs = ps.executeQuery();

            StringBuilder sb = new StringBuilder("Search Results:\n");
            while (rs.next()) {
                sb.append(String.format("%d | %s | %s | %s | Qty: %d\n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getString("category"),
                        rs.getInt("quantity")));
            }

            showTextDialog("🔍 Search Result", sb.toString());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error searching book: " + e.getMessage());
        }
    }

    // SHOW TEXT
    private void showTextDialog(String title, String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JOptionPane.showMessageDialog(null, new JScrollPane(area), title, JOptionPane.INFORMATION_MESSAGE);
    }

    // ✅ DISPLAY ALL BOOKS
    private void displayBooks() {
        String query = "SELECT * FROM books";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            StringBuilder sb = new StringBuilder("📚 All Books:\n");
            sb.append("ID | Title | Author | Category | Quantity | Issued | Issued To | Due Date\n");
            sb.append("--------------------------------------------------------------------------\n");

            while (rs.next()) {
                sb.append(String.format("%d | %s | %s | %s | %d | %s | %s | %s\n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getString("category"),
                        rs.getInt("quantity"),
                        rs.getBoolean("issued") ? "Yes" : "No",
                        rs.getString("issued_to") == null ? "-" : rs.getString("issued_to"),
                        rs.getDate("due_date") == null ? "-" : rs.getDate("due_date").toString()
                ));
            }

            showTextDialog("📖 All Books", sb.toString());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error displaying books: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LibrarySystem::new);
    }
}
