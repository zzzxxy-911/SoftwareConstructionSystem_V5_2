package system.dao;

import system.common.BusinessException;
import system.common.util.ConfigUtil;
import system.entity.CampusResource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据库版资源 DAO 实现（JDBC）
 */
public class DBResourceDao implements ResourceDao {
    private static final DBResourceDao INSTANCE = new DBResourceDao();
    private DBResourceDao() {}
    public static DBResourceDao getInstance() { return INSTANCE; }

    private Connection getConnection() {
        try {
            Class.forName(ConfigUtil.getDbDriver());
            return DriverManager.getConnection(
                    ConfigUtil.getDbUrl(), ConfigUtil.getDbUser(), ConfigUtil.getDbPassword());
        } catch (Exception e) {
            throw new BusinessException("数据库连接失败：" + e.getMessage());
        }
    }

    @Override
    public List<CampusResource> findAllResources() {
        List<CampusResource> list = new ArrayList<>();
        String sql = "SELECT id, name, type, status, location, description FROM resources";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CampusResource(
                        rs.getString("id"), rs.getString("name"), rs.getString("type"),
                        rs.getString("status"), rs.getString("location"), rs.getString("description")
                ));
            }
        } catch (SQLException e) {
            throw new BusinessException("查询资源失败：" + e.getMessage());
        }
        return list;
    }

    @Override
    public void saveAllResources(List<CampusResource> list) {
        String deleteSql = "DELETE FROM resources";
        String insertSql = "INSERT INTO resources(id, name, type, status, location, description) VALUES(?,?,?,?,?,?)";
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                for (CampusResource r : list) {
                    ins.setString(1, r.getId());
                    ins.setString(2, r.getName());
                    ins.setString(3, r.getType());
                    ins.setString(4, r.getStatus());
                    ins.setString(5, r.getLocation());
                    ins.setString(6, r.getDescription());
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            conn.commit();
        } catch (SQLException e) {
            throw new BusinessException("保存资源失败：" + e.getMessage());
        }
    }
}