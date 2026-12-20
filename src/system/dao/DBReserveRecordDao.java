package system.dao;

import system.common.BusinessException;
import system.common.util.ConfigUtil;
import system.entity.ReserveRecord;
import system.enums.ReserveStatus;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据库版预约记录 DAO 实现（JDBC）
 */
public class DBReserveRecordDao implements ReserveRecordDao {
    private static final DBReserveRecordDao INSTANCE = new DBReserveRecordDao();
    private DBReserveRecordDao() {}
    public static DBReserveRecordDao getInstance() {
        return INSTANCE;
    }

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
    public List<ReserveRecord> findAllReserves() {
        List<ReserveRecord> list = new ArrayList<>();
        String sql = "SELECT record_id, resource_id, applicant_username, apply_time, " +
                "reserve_start_time, reserve_end_time, status, remark, " +
                "reject_reason, audit_time FROM reserve_record";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ReserveRecord r = new ReserveRecord(
                        rs.getString("record_id"),
                        rs.getString("resource_id"),
                        rs.getString("applicant_username"),
                        rs.getTimestamp("apply_time").toLocalDateTime(),
                        rs.getTimestamp("reserve_start_time").toLocalDateTime(),
                        rs.getTimestamp("reserve_end_time").toLocalDateTime(),
                        ReserveStatus.valueOf(rs.getString("status")),
                        rs.getString("remark")
                );
                r.setRejectReason(rs.getString("reject_reason"));
                Timestamp at = rs.getTimestamp("audit_time");
                if (at != null) r.setAuditTime(at.toLocalDateTime());
                list.add(r);
            }
        } catch (SQLException e) {
            throw new BusinessException("查询预约记录失败：" + e.getMessage());
        }
        return list;
    }

    @Override
    public void saveAllReserves(List<ReserveRecord> list) {
        String deleteSql = "DELETE FROM reserve_record";
        String insertSql = "INSERT INTO reserve_record(record_id, resource_id, " +
                "applicant_username, apply_time, reserve_start_time, reserve_end_time, " +
                "status, remark, reject_reason, audit_time) VALUES(?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                for (ReserveRecord r : list) {
                    ins.setString(1, r.getRecordId());
                    ins.setString(2, r.getResourceId());
                    ins.setString(3, r.getApplicantUsername());
                    ins.setTimestamp(4, Timestamp.valueOf(r.getApplyTime()));
                    ins.setTimestamp(5, Timestamp.valueOf(r.getReserveStartTime()));
                    ins.setTimestamp(6, Timestamp.valueOf(r.getReserveEndTime()));
                    ins.setString(7, r.getStatus().name());
                    ins.setString(8, r.getRemark());
                    ins.setString(9, r.getRejectReason());
                    ins.setTimestamp(10, r.getAuditTime() == null ? null :
                            Timestamp.valueOf(r.getAuditTime()));
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            conn.commit();
        } catch (SQLException e) {
            throw new BusinessException("保存预约记录失败：" + e.getMessage());
        }
    }
}