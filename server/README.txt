ShareRide 云端同步说明
======================

本轮联网已改为「云端数据同步」，不再需要两台设备连同一个局域网服务器。
只要两台手机填写同一套云配置，任何网络下都能看到对方发布的行程。

一、Bmob 云端（已内置，装上就能用）
应用密钥已经写进 App 默认配置，无需手动填写：
  Application ID : 2a659d26054790bd5d05a6da655e4ecb
  REST API Key   : 68e95d051fc2d13a89018d91930ad97f
  API domain     : https://api.bmobcloud.com（备用镜像 https://api.codenow.cn）
  Table name     : ShareRideRide
安装后打开首页即可看到 Live invites，两台手机无需任何设置即可互通。
如需换成另一个应用，仍可在 Profile -> Cloud settings 里覆盖这四项；
弹窗里的「Use built-in Bmob」可一键恢复上面这套内置配置。

v2.5 起云端连接的改动：
  1. 旧版本可能把错误的 API domain 存进本机，导致之后一直连不上。
     本版会做一次配置迁移，把本机旧配置重置为上面的内置值。
  2. Profile -> Cloud settings 里的连接测试会真正读一次数据表，
     失败时弹窗给出具体原因（密钥错误 / 表不存在 / 域名不可达）。
  3. 发布时如果上传失败，行程会先存在本机，下次进入首页或在线列表
     时会自动补传到云端，不用重新发布。


二、本地云端（没有网络或不想注册时的备用方案）
1. 电脑装 Python 3，双击 server/start_server.bat。
2. 终端会打印 phone API domain，例如 http://10.60.247.226:8080。
3. App 的 Cloud settings 里把 API domain 改成该地址，
   Application ID 与 REST API Key 随便填（本地服务不校验）。
4. 该服务实现了与 Bmob 相同的 REST 契约，两台手机连它也能互通。

三、接口契约
GET  /1/timestamp                          连接测试
GET  /1/classes/{table}?limit=200&order=-createdAt
POST /1/classes/{table}                    新建行程
GET  /1/classes/{table}/{objectId}         读取单条
PUT  /1/classes/{table}/{objectId}         更新成员

请求头需要 X-Bmob-Application-Id 与 X-Bmob-REST-API-Key。

四、数据字段
fromPlace、toPlace、departDate、departTime、seats、owner、note、status、members、memberCount

五、邀请入口
首页 Live invites 区块直接列出最新的 5 条云端邀请，每条带 Join 按钮，点一下即加入；
View all invites 进入 Online board 看全部邀请，列表里同样带 Join 按钮。
按钮会自动变成 Joined 或 Full，避免重复加入。

六、删除邀请
自己发布的邀请，按钮显示红色 Delete，Open 与 Full 状态都可以删除。
点击后弹出确认框，确认即从云端移除，其他同学刷新后不再看到。
云端接口会校验 ownerAccount，非发布者无法删除。
发布时本地记录的 objectId 会一并保存，删除云端时同步清掉本机那条。

七、本地数据文件
server/rides.json，删除该文件即可恢复空白。

八、用户账号同步（v2.6 起）
用户不再只存在手机本地，注册时会写入 Bmob 的 ShareRideUser 表：
  username / password（PBKDF2 哈希）/ salt / name / studentId / phone
  1. 注册：先查云端是否已存在同名 username 或相同学号，没有才写入云端，
     成功后才落地到本机，两台手机账号统一。
  2. 登录：先验证本机缓存；本机没有或密码不符时，再从云端取账号校验密码，
     校验通过后缓存到本机并登录。所以 A 手机注册的账号可以在 B 手机直接登录。
  3. 断网注册不阻塞：账号先存本机，进入首页或点 Cloud settings 测试时会自动补传。
  4. 旧版本只在本机注册过的账号，升级后打开首页会自动补传到云端。

