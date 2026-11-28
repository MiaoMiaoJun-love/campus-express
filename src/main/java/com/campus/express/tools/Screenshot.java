package com.campus.express.tools;

import com.campus.express.db.DbInitializer;
import com.campus.express.model.User;
import com.campus.express.service.AuthService;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.LoginFrame;
import com.campus.express.ui.MainFrame;
import com.campus.express.ui.UiTheme;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;

/** 开发自用：把各个界面截图保存到 shots/ 下，用于课程报告和效果检查。 */
public final class Screenshot {

    private Screenshot() {
    }

    public static void main(String[] args) throws Exception {
        String only = args.length > 0 ? args[0].trim().toLowerCase() : "all";
        File dir = new File("shots");
        if (!dir.exists() && !dir.mkdirs()) {
            System.out.println("无法创建 shots 目录");
        }
        UiTheme.install();
        DbInitializer.prepare();
        AuthService auth = new AuthService();
        ExpressService service = new ExpressService();

        String[][] accounts = {
                {"2025950244", "student", "我的包裹,代取大厅,我的委托"},
                {"W001", "worker", "入库登记,取件核销,包裹查询,数据统计"},
                {"admin", "admin", "数据统计,包裹查询,用户管理,操作日志"},
        };
        for (String[] account : accounts) {
            if (!"all".equals(only) && !account[1].equals(only)) {
                continue;
            }
            User user = auth.login(account[0], "123456");
            MainFrame[] holder = new MainFrame[1];
            SwingUtilities.invokeAndWait(() -> {
                holder[0] = new MainFrame(user, service, auth);
                holder[0].setVisible(true);
            });
            Thread.sleep(900);
            String[] navs = account[2].split(",");
            for (int i = 0; i < navs.length; i++) {
                String nav = navs[i];
                final int index = i + 1;
                SwingUtilities.invokeAndWait(() -> holder[0].selectNav(nav));
                Thread.sleep(700);
                try {
                    capture(holder[0], "shots/" + account[1] + "-" + index + "-" + nav + ".png");
                } catch (RuntimeException e) {
                    System.out.println("截图失败：" + nav + " " + e.getMessage());
                }
            }
            SwingUtilities.invokeAndWait(() -> holder[0].dispose());
            Thread.sleep(300);
        }

        if ("all".equals(only) || "login".equals(only)) {
            LoginFrame[] login = new LoginFrame[1];
            SwingUtilities.invokeAndWait(() -> {
                login[0] = new LoginFrame();
                login[0].setVisible(true);
            });
            Thread.sleep(1000);
            capture(login[0], "shots/login.png");
            SwingUtilities.invokeAndWait(() -> login[0].dispose());
        }
        System.out.println("截图完成，目录：shots/");
        Runtime.getRuntime().halt(0);
    }

    private static void capture(Window window, String path) throws Exception {
        BufferedImage image = new BufferedImage(Math.max(1, window.getWidth()), Math.max(1, window.getHeight()),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        window.printAll(g);
        g.dispose();
        ImageIO.write(image, "png", new File(path));
        System.out.println("已保存 " + path);
    }
}
