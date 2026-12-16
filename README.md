# ShareRide（GreenCampus）

面向 DGUT / DGUT-CNAM Institute 的校园拼车 Android 应用：学生可以发布行程、浏览和筛选拼车邀请、加入或退出行程，并在云端同步数据。

## 功能

- 注册与登录：本地 SQLite 缓存账号，同时支持云端账号同步与校验（PBKDF2 加盐存储密码）
- 发布行程：选择校区与校门、目的地（内置站点搜索或自定义地址）、日期、时间、座位数和备注
- 浏览与筛选：按出发校区、校门、目的地、日期筛选行程
- 行程管理：加入 / 退出行程、取消行程、标记完成、查看我发布的行程和我的行程记录
- 云端同步：通过 Bmob REST API 同步行程与账号，首页展示最新云端邀请（Live invites）
- 离线可用：断网时先保存到本机，恢复网络后自动补传

## 技术栈

- Android（Java），Gradle 9.4.1，Android Gradle Plugin 9.2.1
- compileSdk 36，minSdk 24，targetSdk 36
- 依赖：AppCompat、Material、ConstraintLayout、RecyclerView
- 本地存储：SQLite
- 云端：Bmob REST API（可在应用内 Profile → Cloud settings 修改配置）

## 目录结构

```
app/                      Android 应用模块
  src/main/java/          Activity、数据仓库、网络、工具类
  src/main/res/           布局、图标、字符串资源
server/                   本地模拟云端服务（Python 3）
gradle/                   Gradle Wrapper 与版本目录
```

## 构建与运行

1. 用 Android Studio 打开项目根目录，等待 Gradle 同步完成。
2. 连接设备或启动模拟器，运行 `app` 配置；或命令行执行：

```bash
./gradlew assembleDebug
```

3. 本地云端服务（可选）：

```bash
cd server
python shareride_server.py 8080
```

然后在应用的 Profile → Cloud settings 中把 API domain 改为终端打印的地址。

## 说明

- 发布版签名密钥库（`app/shareride-release.jks`）和本机网络地址文件（`server/address.txt`）未纳入仓库，release 构建需自行提供签名文件并配置签名信息。
- 应用内默认的云端配置位于 `app/src/main/java/com/example/shareride/net/CloudConfig.java`，也可以直接在应用内修改。
