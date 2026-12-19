# 校园快递驿站代取系统

> 课程设计：向宇阳（25人工智能二班，2025950244）
> 源码仓库：https://github.com/MiaoMiaoJun-love/campus-express

面向对象程序设计实训（Java）课程设计项目：驿站把包裹入库并生成取件码，学生查自己的包裹、
发布「代取委托」，其他同学接单跑腿赚酬金，驿站核销出库，全程状态可查、操作留痕。

- 语言 / 界面：Java 21 + Swing（Nimbus 外观，自绘圆角卡片、状态胶囊）
- 数据库：MySQL 8.0+（含 26.x），JDBC + PreparedStatement，连接池不需要，直接用 DriverManager
- 工程形式：标准 IDEA Java 工程（无 Maven / Gradle），依赖只有 `lib/mysql-connector-j-9.1.0.jar`
- 代码规模：约 3000 行，49 个类，分 model / repo / service / ui 四层

![登录页](shots/login.png)

## 一、功能一览

| 角色 | 能做什么 |
|---|---|
| 学生 | 看自己的包裹和取件码、发布代取委托（标准 / 加急 / 大件三种计费）、在代取大厅浏览所有待接单委托（含自己发布的）并接别人的单、确认送达、取消委托、查看信誉分 |
| 驿站工作人员 | 入库登记（自动生成 6 位取件码）、取件核销（取件码或运单号）、包裹综合查询、超时滞留标记（默认 48 小时）、数据统计 |
| 系统管理员 | 全局数据统计、全站包裹查询、用户管理（新增学生账号 / 重置密码）、操作日志 |

业务流程：

```
驿站入库 → 生成取件码 → 学生看到包裹 → 发布代取委托 → 同学接单（包裹变「代取中」）
        → 代取人送达确认（信誉分 +2）→ 驿站核销出库（状态「已取件」）
```

- 包裹状态机：`站内待取 → 代取中 / 已取件 / 超时滞留 / 已退回`
- 委托状态机：`待接单 → 已接单 → 已完成 / 已取消`
- 信誉分：完成代取 +2，取消委托 -3，区间 0~120（100 以上算优秀）

## 二、运行步骤

> 本机已经配好了：数据库 `campus_express` 已在 Navicat 里建好（4 张表 + 1 个视图），
> 程序专用账号 `campus_app` 也建好了，`db.properties` 已经填好，**直接第 3 步运行即可**。
> 下面 1、2 步是换电脑 / 换 MySQL 时才需要做的。

### 1. 建库（Navicat，换环境时做）

Navicat 连接本机 MySQL（127.0.0.1:3306）→ 新建查询 → 粘贴 `sql/schema.sql` 全部内容 → 运行。
脚本会自动建库 `campus_express`、4 张表和 1 个视图，可重复执行。

接着创建程序专用账号（可选，但推荐：只给这一个库的权限，不用把 root 密码写进代码）：

```sql
CREATE USER IF NOT EXISTS 'campus_app'@'localhost' IDENTIFIED BY 'Campus@2026';
CREATE USER IF NOT EXISTS 'campus_app'@'127.0.0.1' IDENTIFIED BY 'Campus@2026';
GRANT ALL PRIVILEGES ON campus_express.* TO 'campus_app'@'localhost';
GRANT ALL PRIVILEGES ON campus_express.* TO 'campus_app'@'127.0.0.1';
FLUSH PRIVILEGES;
```

> 也可以跳过建表这步：程序启动时会自动建库建表（需要账号有建库权限）。

### 2. 数据库连接（本机已配好）

`src/main/resources/db.properties` 当前配置：

```properties
db.host=127.0.0.1
db.port=3306
db.name=campus_express
db.user=campus_app
db.password=Campus@2026
```

换电脑时改成你本机的账号密码即可；连不上时程序会弹窗，点「填写数据库密码」会自动写回文件，
也支持 `java -Ddb.password=你的密码 ...` 或环境变量 `DB_PASSWORD`。

### 3. 运行

**用 IDEA：** `File → Open` 选择 `campus-express` 目录（不是选里面的子目录），等索引完成后
右上角运行配置里选「启动系统（App）」直接运行。JDK 选 21（17 也能跑）。

**用命令行：** 双击 `run.bat`（自动编译 + 启动），或先 `build.bat` 再 `run.bat`。

表是空的也没关系：首次启动会自动写入演示数据（11 个账号、86 个包裹、46 条委托、17 条日志），
控制台会打印提示。本机数据库里已经写好了，Navicat 里刷新一下连接就能看到。

## 三、演示账号（密码统一 `123456`）

| 角色 | 账号 | 姓名 | 说明 |
|---|---|---|---|
| 学生 | **2025950244** | **向宇阳** | 30 个包裹（含已取件）、10 条发布的委托、12 条接过的单 |
| 学生 | 2025010001 | 小王 | 7 个包裹，发布了一条待接单委托 |
| 学生 | 2025010002 | 小李 | 7 个包裹，发布了一条加急委托 |
| 学生 | 2025010003 | 小新 | 7 个包裹 |
| 学生 | 2025010004 | 小张 | 7 个包裹，其中一个已由向宇阳代取 |
| 学生 | 2025010005 | 小陈 | 7 个包裹 |
| 学生 | 2025010006 | 小刘 | 7 个包裹 |
| 学生 | 2025010007 | 小周 | 7 个包裹 |
| 学生 | 2025010008 | 小赵 | 7 个包裹 |
| 驿站 | W001 | 王站长 | 南苑菜鸟驿站 |
| 管理员 | admin | 系统管理员 | 教务处 |

## 四、目录结构

```
campus-express/
├── src/main/java/com/campus/express/
│   ├── App.java                 程序入口：连库 → 建表 → 登录页
│   ├── model/                   实体与枚举（User/Student/Worker/Admin/Parcel/PickupTask/OpLog/Stats）
│   ├── repo/                    仓储层：Repository<T> 接口 + JDBC 实现 + 内存实现
│   ├── service/                 业务层：AuthService、ExpressService、费策略 fee/
│   ├── db/                      连接配置、自动建表、演示数据
│   ├── util/                    密码哈希、编号生成、时间格式化
│   ├── ui/                      LoginFrame、MainFrame、UiTheme、面板 panel/
│   └── tools/                   SelfTest（业务自测）、Screenshot（批量截图）
├── src/main/resources/db.properties   数据库连接配置（只改这里）
├── sql/schema.sql               建库建表脚本（Navicat 里运行）
├── lib/mysql-connector-j-9.1.0.jar    MySQL 驱动
├── shots/                       界面截图（写报告直接引用）
├── docs/                        类图、答辩清单
├── build.bat / run.bat          命令行编译 / 运行
└── campus-express.iml + .idea/  IDEA 工程配置
```

## 五、数据库设计

| 表 | 说明 | 关键字段 |
|---|---|---|
| `sys_user` | 三种角色共用一张表 | `user_no` 主键、`role`、`password_hash`(SHA-256)、`credit`、`org` |
| `parcel` | 包裹 | `id`、`tracking_no` 唯一、`pickup_code`、`status`、`inbound_time`、`picked_time` |
| `pickup_task` | 代取委托 | `id`、`parcel_id` 外键、`publisher_no`、`taker_no`、`reward`、`status` |
| `op_log` | 操作日志 | `id` 自增、`op_time`、`actor`、`action`、`detail` |
| `v_task_detail` | 视图：委托 + 包裹 + 双方姓名 | Navicat 里直接查这张视图最直观 |

索引：运单号唯一索引、收件人学号、状态、取件码、发布人、接单人都有索引。

## 六、面向对象设计（答辩重点）

| 知识点 | 落在哪里 | 怎么讲 |
|---|---|---|
| 封装 | `model/User.java`、`Parcel.java` | 字段全 private，只暴露 getter/setter；`Parcel.transitionTo()` 里做状态校验 |
| 继承 | `User` → `Student` / `Worker` / `Admin` | 子类各自实现 `role()`，共用账号、信誉分逻辑 |
| 多态 | `User.roleLabel()`、`JdbcUserRepository.map()` | 查一行数据，按 role 还原成不同子类，调用同一方法得到不同结果 |
| 接口 + 泛型 | `repo/Repository<T>` | 业务只依赖接口；`JdbcUserRepository` 与 `MemoryRepository` 可替换 |
| 策略模式 | `service/fee/*` | 标准 / 加急 / 大件三种计费，新增一种只加一个类 + 注册一行 |
| 状态机 | `ParcelStatus`、`TaskStatus` | `canTransferTo()` 把流转规则写进枚举，Service 调 `transitionTo()` 抛业务异常 |
| 观察者模式 | `service/StationListener` | 入库、接单等动作发生后通知界面刷新表格和状态栏 |
| 自定义异常 | `exception/BusinessException` | 业务错误统一携带提示语，UI 直接弹窗 |
| 集合 | `HallPanel`、`stats` | `List` 承载查询结果，`stream().sorted()` 按酬金排序 |
| JDBC | `repo/Jdbc*` | 全用 `PreparedStatement` 防注入，`try-with-resources` 关连接 |

## 七、常见问题

| 现象 | 原因 / 解决 |
|---|---|
| 启动弹「连接数据库失败」 | `db.properties` 的密码没填或填错；MySQL 服务没启动；端口不是 3306 |
| `Access denied for user 'root'` | 密码错；或用 `-Ddb.password=` 传参 |
| `Unknown database 'campus_express'` | 账号没有建库权限：先在 Navicat 里跑 `sql/schema.sql` |
| IDEA 里 `com.mysql.cj.jdbc.Driver` 找不到 | 项目没识别 `lib` 里的 jar：File → Project Structure → Modules → Dependencies → + JARs |
| 中文显示成方块 | Windows 缺「微软雅黑」时换字体；IDEA 里 File Encodings 全部设 UTF-8 |
| 窗口被其他窗口挡住截图 | 本项目截图用 `printAll()` 画到图片，不依赖窗口可见性 |
| 双击 run.bat 闪退 | 先在 cmd 里手动执行看报错；确认 `java -version` 是 17+ |
| `Access denied for user 'campus_app'` | 专用账号没建：在 Navicat 里执行第 1 步的 `CREATE USER` 语句 |
| Navicat 里看不到 campus_express | 右键连接 → 刷新（F5），或重新打开连接 |

## 八、二次开发

- **加一种计费方式**：在 `service/fee/` 新建实现类，实现 `name()` 和 `calculate()`，然后在
  `FeeStrategies` 构造器里 `register(new XxxFeeStrategy())`，界面下拉框自动出现。
- **加一种包裹状态**：在 `ParcelStatus` 里加枚举值并在 `canTransferTo()` 补流转规则，
  再在 `UiTheme.PILL_COLORS` 补一个颜色即可。
- **换成 MySQL 连接池**：只改 `db/Db.getConnection()`，其余代码不动 —— 这就是面向接口的好处。

## 九、截图

| 登录 | 学生 - 我的包裹 |
|---|---|
| ![](shots/login.png) | ![](shots/student-1-我的包裹.png) |

| 学生 - 代取大厅 | 学生 - 我的委托 |
|---|---|
| ![](shots/student-2-代取大厅.png) | ![](shots/student-3-我的委托.png) |

| 驿站 - 入库登记 | 驿站 - 取件核销 |
|---|---|
| ![](shots/worker-1-入库登记.png) | ![](shots/worker-2-取件核销.png) |

| 驿站 - 数据统计 | 管理员 - 用户管理 |
|---|---|
| ![](shots/worker-4-数据统计.png) | ![](shots/admin-3-用户管理.png) |
