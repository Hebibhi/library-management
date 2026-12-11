package com.example;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.util.*;

@WebServlet("/library")
public class LibraryServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        String q = req.getParameter("q");
        try (PrintWriter out = resp.getWriter()) {
            pageStart(out, "Library Management System");
            out.println("<section class='panel'><h2>Book Catalogue</h2>");
            out.println("<form class='search' method='get' action='library'><input name='q' placeholder='Search title, author or ISBN' value='" + esc(q == null ? "" : q) + "'><button>Search</button><a class='button secondary' href='library'>Clear</a></form>");
            out.println("<div class='table-wrap'><table><thead><tr><th>ID</th><th>Title</th><th>Author</th><th>ISBN</th><th>Total</th><th>Available</th><th>Action</th></tr></thead><tbody>");
            String sql = "SELECT * FROM books WHERE (? IS NULL OR title LIKE ? OR author LIKE ? OR isbn LIKE ?) ORDER BY id DESC";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                String term = (q == null || q.isBlank()) ? null : "%" + q.trim() + "%";
                ps.setString(1, term); ps.setString(2, term); ps.setString(3, term); ps.setString(4, term);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        out.println("<tr><td>" + id + "</td><td>" + esc(rs.getString("title")) + "</td><td>" + esc(rs.getString("author")) + "</td><td>" + esc(rs.getString("isbn")) + "</td><td>" + rs.getInt("total_copies") + "</td><td>" + rs.getInt("available_copies") + "</td><td><form method='post' action='library' onsubmit=\"return confirm('Delete this book?')\"><input type='hidden' name='action' value='delete'><input type='hidden' name='id' value='" + id + "'><button class='danger small'>Delete</button></form></td></tr>");
                    }
                }
            } catch (SQLException e) {
                out.println("<tr><td colspan='7'>Database error: " + esc(e.getMessage()) + "</td></tr>");
            }
            out.println("</tbody></table></div></section>");

            out.println("<section class='grid'>");
            out.println("<div class='panel'><h2>Add a Book</h2><form method='post' action='library'><input type='hidden' name='action' value='add'>");
            out.println("<label>Book title</label><input name='title' required maxlength='150'><label>Author</label><input name='author' required maxlength='120'><label>ISBN</label><input name='isbn' required maxlength='30'><label>Total copies</label><input type='number' name='copies' min='1' value='1' required><button>Add Book</button></form></div>");
            out.println("<div class='panel'><h2>Issue a Book</h2><form method='post' action='library'><input type='hidden' name='action' value='issue'>");
            out.println("<label>Book ID</label><input type='number' name='bookId' min='1' required><label>Member name</label><input name='memberName' required maxlength='120'><label>Member email</label><input type='email' name='memberEmail' required maxlength='150'><button>Issue Book</button></form><p class='hint'>Use the Book ID shown in the catalogue.</p></div>");
            out.println("</section>");

            out.println("<section class='panel'><h2>Issued Books</h2><div class='table-wrap'><table><thead><tr><th>Issue ID</th><th>Book</th><th>Member</th><th>Email</th><th>Issued on</th><th>Status</th><th>Action</th></tr></thead><tbody>");
            String issueSql = "SELECT i.id, b.title, i.member_name, i.member_email, i.issue_date, i.return_date FROM book_issues i JOIN books b ON b.id=i.book_id ORDER BY i.id DESC";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(issueSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean returned = rs.getDate("return_date") != null;
                    out.println("<tr><td>" + rs.getInt("id") + "</td><td>" + esc(rs.getString("title")) + "</td><td>" + esc(rs.getString("member_name")) + "</td><td>" + esc(rs.getString("member_email")) + "</td><td>" + rs.getDate("issue_date") + "</td><td>" + (returned ? "Returned" : "Issued") + "</td><td>");
                    if (!returned) out.println("<form method='post' action='library'><input type='hidden' name='action' value='return'><input type='hidden' name='issueId' value='" + rs.getInt("id") + "'><button class='secondary small'>Return</button></form>");
                    else out.println("—");
                    out.println("</td></tr>");
                }
            } catch (SQLException e) {
                out.println("<tr><td colspan='7'>Database error: " + esc(e.getMessage()) + "</td></tr>");
            }
            out.println("</tbody></table></div></section>");
            pageEnd(out);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        String message;
        try (Connection con = DBConnection.getConnection()) {
            if ("add".equals(action)) {
                String sql = "INSERT INTO books(title,author,isbn,total_copies,available_copies) VALUES(?,?,?,?,?)";
                int copies = Integer.parseInt(req.getParameter("copies"));
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, req.getParameter("title").trim());
                    ps.setString(2, req.getParameter("author").trim());
                    ps.setString(3, req.getParameter("isbn").trim());
                    ps.setInt(4, copies); ps.setInt(5, copies);
                    ps.executeUpdate();
                }
                message = "Book added successfully.";
            } else if ("delete".equals(action)) {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM books WHERE id=? AND available_copies=total_copies")) {
                    ps.setInt(1, Integer.parseInt(req.getParameter("id")));
                    int n = ps.executeUpdate();
                    message = n == 1 ? "Book deleted." : "Cannot delete a book while copies are issued.";
                }
            } else if ("issue".equals(action)) {
                con.setAutoCommit(false);
                int bookId = Integer.parseInt(req.getParameter("bookId"));
                try (PreparedStatement check = con.prepareStatement("SELECT available_copies FROM books WHERE id=? FOR UPDATE")) {
                    check.setInt(1, bookId);
                    try (ResultSet rs = check.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) < 1) throw new SQLException("Book not found or no copies available.");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO book_issues(book_id,member_name,member_email) VALUES(?,?,?)")) {
                    ps.setInt(1, bookId); ps.setString(2, req.getParameter("memberName").trim()); ps.setString(3, req.getParameter("memberEmail").trim()); ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("UPDATE books SET available_copies=available_copies-1 WHERE id=?")) {
                    ps.setInt(1, bookId); ps.executeUpdate();
                }
                con.commit(); con.setAutoCommit(true);
                message = "Book issued successfully.";
            } else if ("return".equals(action)) {
                con.setAutoCommit(false);
                int issueId = Integer.parseInt(req.getParameter("issueId"));
                Integer bookId = null;
                try (PreparedStatement ps = con.prepareStatement("SELECT book_id FROM book_issues WHERE id=? AND return_date IS NULL FOR UPDATE")) {
                    ps.setInt(1, issueId);
                    try (ResultSet rs = ps.executeQuery()) { if (rs.next()) bookId = rs.getInt(1); }
                }
                if (bookId == null) throw new SQLException("Issue record not found or already returned.");
                try (PreparedStatement ps = con.prepareStatement("UPDATE book_issues SET return_date=CURRENT_DATE WHERE id=?")) { ps.setInt(1, issueId); ps.executeUpdate(); }
                try (PreparedStatement ps = con.prepareStatement("UPDATE books SET available_copies=available_copies+1 WHERE id=?")) { ps.setInt(1, bookId); ps.executeUpdate(); }
                con.commit(); con.setAutoCommit(true);
                message = "Book returned successfully.";
            } else {
                message = "Unknown action.";
            }
        } catch (Exception e) {
            message = "Operation failed: " + e.getMessage();
        }
        resp.sendRedirect("library?msg=" + java.net.URLEncoder.encode(message, java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
    private static void pageStart(PrintWriter out, String title) {
        out.println("<!doctype html><html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>" + title + "</title><link rel='stylesheet' href='assets/style.css'></head><body><header><div><h1>📚 Library Management</h1><p>Manage books, issue records and returns</p></div><a href='index.html'>Home</a></header><main>");
        String msg = null; // status message is shown by the browser query string below
        out.println("<script>const p=new URLSearchParams(location.search);if(p.get('msg')){const d=document.createElement('div');d.className='notice';d.textContent=p.get('msg');document.querySelector('main').prepend(d);}</script>");
    }
    private static void pageEnd(PrintWriter out) {
        out.println("</main><footer>Library Management System · Java Servlet + Maven + MySQL</footer></body></html>");
    }
}
