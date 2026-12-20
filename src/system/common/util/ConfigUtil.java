package system.common.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

public class ConfigUtil {

    private static final Properties PROPS = new Properties();

    static {
        File file = new File("application.properties");
        System.out.println("配置文件路径: " + file.getAbsolutePath() + " | 存在: " + file.exists());
        try (InputStream in = new FileInputStream(file)) {
            PROPS.load(in);
            System.out.println("已读取到的 storageType = " + PROPS.getProperty("storageType"));
        } catch (Exception e) {
            System.out.println("读取配置失败，默认降级文件存储：" + e.getMessage());
        }
    }

    private ConfigUtil() {}

    public static String getStorageType() {
        String type = PROPS.getProperty("storageType", "file").trim().toLowerCase();
        if (!"file".equals(type) && !"db".equals(type)) {
            System.out.println("storageType 配置非法，已自动降级使用文件存储");
            return "file";
        }
        return type;
    }

    public static String getDbDriver() {
        return PROPS.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
    }

    public static String getDbUrl() {
        return PROPS.getProperty("db.url", "jdbc:mysql://localhost:3306/campus_reserve");
    }

    public static String getDbUser() {
        return PROPS.getProperty("db.user", "root");
    }

    public static String getDbPassword() {
        return PROPS.getProperty("db.password", "exo2006Cherry$");
    }
}