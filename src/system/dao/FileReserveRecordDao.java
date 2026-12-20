package system.dao;

import system.entity.ReserveRecord;
import system.utils.ReserveFileUtil;
import java.util.List;

public class FileReserveRecordDao implements ReserveRecordDao {
    private static final FileReserveRecordDao INSTANCE = new FileReserveRecordDao();
    private FileReserveRecordDao() {}
    public static FileReserveRecordDao getInstance() { return INSTANCE; }

    @Override
    public List<ReserveRecord> findAllReserves() { return ReserveFileUtil.loadReserves(); }

    @Override
    public void saveAllReserves(List<ReserveRecord> list) { ReserveFileUtil.saveReserves(list); }
}