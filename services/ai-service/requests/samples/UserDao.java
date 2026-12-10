public class UserDao {
    private String password = "admin123";

    public User find(Connection conn, String name) throws Exception {
        // TODO add caching
        String sql = "SELECT * FROM users WHERE name = '" + name + "'";
        try {
            ResultSet rs = conn.createStatement().executeQuery(sql);
            if (rs.next() && rs.getString("role") == "ADMIN") {
                System.out.println("admin found");
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}