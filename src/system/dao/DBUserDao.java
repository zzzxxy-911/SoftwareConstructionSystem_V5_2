package system.dao;

import system.common.BusinessException;
import system.common.util.ConfigUtil;
import system.entity.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据库版用户 DAO 实现（JDBC）
 */
public class DBUserDao implements UserDao {
    private static final DBUserDao INSTANCE = new DBUserDao();
    private DBUserDao() {}
    public static DBUserDao getInstance() { return INSTANCE; }

    private Connection getConnection() {
        try {
            Class.forName(ConfigUtil.getDbDriver());
            return DriverManager.getConnection(
                    ConfigUtil.getDbUrl(), ConfigUtil.getDbUser(), ConfigUtil.getDbPassword());
        } catch (Exception e) {
            throw new BusinessException("数据库连接失败，请检查配置：" + e.getMessage());
        }
    }

    @Override
    public List<User> findAllUsers() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT username, password, role, register_time FROM users";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User u = new User();
                u.setUsername(rs.getString("username"));
                u.setPassword(rs.getString("password"));
                u.setRole(rs.getString("role"));
                u.setRegisterTime(rs.getString("register_time"));
                list.add(u);
            }
        } catch (SQLException e) {
            throw new BusinessException("查询用户失败：" + e.getMessage());
        }
        return list;
    }

    @Override
    public void saveUser(User user) {
        String sql = "INSERT INTO users(username, password, role, register_time) VALUES(?,?,?,?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getRole());
            ps.setString(4, user.getRegisterTime());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BusinessException("保存用户失败：" + e.getMessage());
        }
    }
}