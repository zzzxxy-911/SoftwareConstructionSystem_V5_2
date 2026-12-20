package system;

import system.common.util.ConfigUtil;
import system.common.util.ThreadPoolUtil;
import system.view.MainView;
import java.util.Scanner;

/**
 * V5.2 启动类（注册关闭钩子 + 打印当前存储模式）
 */
public class SystemMain {
    public static void main(String[] args) {
        System.out.println("当前存储模式: " + ConfigUtil.getStorageType());

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("正在关闭线程池，等待异步任务完成...");
            ThreadPoolUtil.shutdown();
        }));

        Scanner scanner = new Scanner(System.in);
        MainView.getInstance().startView(scanner);
        scanner.close();
    }
}