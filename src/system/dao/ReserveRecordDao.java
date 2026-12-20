package system.dao;

import system.entity.ReserveRecord;
import java.util.List;

public interface ReserveRecordDao {
    List<ReserveRecord> findAllReserves();
    void saveAllReserves(List<ReserveRecord> list);
}