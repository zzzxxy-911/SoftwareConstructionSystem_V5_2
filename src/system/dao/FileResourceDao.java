package system.dao;

import system.entity.CampusResource;
import system.utils.ResourceFileUtil;
import java.util.List;

public class FileResourceDao implements ResourceDao {
    private static final FileResourceDao INSTANCE = new FileResourceDao();
    private FileResourceDao() {}
    public static FileResourceDao getInstance() { return INSTANCE; }

    @Override
    public List<CampusResource> findAllResources() { return ResourceFileUtil.loadResources(); }

    @Override
    public void saveAllResources(List<CampusResource> list) { ResourceFileUtil.saveResources(list); }
}