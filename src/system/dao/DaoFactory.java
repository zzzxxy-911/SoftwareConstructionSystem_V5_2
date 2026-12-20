package system.dao;

import system.common.util.ConfigUtil;

/**
 * DAO 工厂（V5.2）
 * 根据配置的 storageType 返回对应 DAO 实例
 */
public class DaoFactory {

    private static final boolean USE_DB = "db".equals(ConfigUtil.getStorageType());

    public static UserDao getUserDao() {
        return USE_DB ? DBUserDao.getInstance() : FileUserDao.getInstance();
    }

    public static ResourceDao getResourceDao() {
        return USE_DB ? DBResourceDao.getInstance() : FileResourceDao.getInstance();
    }

    public static ReserveRecordDao getReserveRecordDao() {
        return USE_DB ? DBReserveRecordDao.getInstance() : FileReserveRecordDao.getInstance();
    }

    public static OperationLogDao getOperationLogDao() {
        return OperationLogDao.getInstance();
    }
}