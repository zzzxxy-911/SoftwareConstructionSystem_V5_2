package system.dao;

import system.entity.User;
import java.util.List;

public interface UserDao {
    List<User> findAllUsers();
    void saveUser(User user);
}