import java.sql.*;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
void main() {
    String url = "jdbc:mysql://localhost:3306/test";
    String user = "root";
    String password = "MaiSonViet2006";

    String senderId = "ACC01";
    String receiverId = "ACC02";
    double amount = 1000;

    Connection conn = null;
    try {
        conn = DriverManager.getConnection(url, user, password);
        conn.setAutoCommit(false);
        String checkSql = "SELECT Balance FROM Accounts WHERE AccountId = ?";
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setString(1, senderId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                throw new SQLException("Tài khoản người gửi không tồn tại!");
            }
            double balance = rs.getDouble("Balance");
            if (balance < amount) {
                throw new SQLException("Số dư không đủ để thực hiện giao dịch!");
            }
        }
        try (CallableStatement cs = conn.prepareCall("{CALL sp_UpdateBalance(?, ?)}")) {
            cs.setString(1, senderId);
            cs.setDouble(2, -amount);
            cs.executeUpdate();
        }
        try (CallableStatement cs = conn.prepareCall("{CALL sp_UpdateBalance(?, ?)}")) {
            cs.setString(1, receiverId);
            cs.setDouble(2, amount);
            cs.executeUpdate();
        }
        conn.commit();
        System.out.println("Chuyển khoản thành công!");

        // 5. Hiển thị kết quả cuối cùng
        String resultSql = "SELECT AccountId, FullName, Balance FROM Accounts WHERE AccountId IN (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(resultSql)) {
            ps.setString(1, senderId);
            ps.setString(2, receiverId);
            ResultSet rs = ps.executeQuery();
            System.out.println("Kết quả sau giao dịch:");
            System.out.println("-----------------------------------");
            System.out.printf("%-10s %-20s %-10s%n", "AccountId", "FullName", "Balance");
            while (rs.next()) {
                System.out.printf("%-10s %-20s %-10.2f%n",
                        rs.getString("AccountId"),
                        rs.getString("FullName"),
                        rs.getDouble("Balance"));
            }
        }

    } catch (SQLException e) {
        System.err.println("Lỗi giao dịch: " + e.getMessage());
        if (conn != null) {
            try {
                conn.rollback(); // rollback nếu có lỗi
                System.out.println("Đã rollback giao dịch.");
            } catch (SQLException ex) {
                System.err.println("Rollback thất bại: " + ex.getMessage());
            }
        }
    } finally {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("Không thể đóng kết nối: " + e.getMessage());
            }
        }
    }
}
