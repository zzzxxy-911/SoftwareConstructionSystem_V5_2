package system.dao;

import system.entity.CampusResource;
import java.util.List;

public interface ResourceDao {
    List<CampusResource> findAllResources();
    void saveAllResources(List<CampusResource> list);
}