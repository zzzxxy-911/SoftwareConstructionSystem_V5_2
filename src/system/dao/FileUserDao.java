package system.dao;

import system.entity.User;
import system.utils.FileUtil;
import java.util.List;

/**
 * 文件版用户 DAO（基础版）
 */
public class FileUserDao implements UserDao {
    private static final FileUserDao INSTANCE = new FileUserDao();
    private FileUserDao() {}
    public static FileUserDao getInstance() { return INSTANCE; }

    @Override
    public List<User> findAllUsers() { return FileUtil.loadUsers(); }

    @Override
    public void saveUser(User user) { FileUtil.saveUser(user); }
}