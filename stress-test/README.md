# Maket 电商平台 - 压测环境搭建与执行指南

---

## 一、架构概览

```
┌─────────────────────────────────────────────────────────────┐
│  JMeter 压测机                                               │
│  localhost:8080 (网关)  ← 所有请求统一入口                    │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────┴──────────────────────────────────────┐
│  maket-gateway :8080                                        │
│  ├─ /api/auth/**       → maket-auth    :8081               │
│  ├─ /api/product/**    → maket-product :8083               │
│  ├─ /api/order/**      → maket-order   :8086               │
│  └─ /api/pay/**        → maket-pay     :8087               │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────┴──────────────────────────────────────┐
│  Docker 基础设施 (docker-compose-infrastructure.yml)         │
│  ├─ MySQL:3307     (root/root)                              │
│  ├─ Redis:6379     (password: root)                         │
│  ├─ Elasticsearch:9200                                      │
│  ├─ Nacos:8848     (standalone)                             │
│  ├─ RocketMQ:9876  (namesrv)                                │
│  ├─ Sentinel:8858                                           │
│  └─ MinIO:9000     (admin/password)                         │
└─────────────────────────────────────────────────────────────┘
```

---

## 二、前置条件

| 软件 | 版本要求 | 说明 |
|------|---------|------|
| Docker Desktop | 20.10+ | 运行基础设施容器 |
| JDK | 17 | 编译和运行微服务 |
| Maven | 3.8+ | 构建项目 |
| JMeter | 5.6+ | 执行压测 |
| 内存 | 16GB+ | Docker 基础组件约需 6GB，IDE 编译 + 12 个微服务约需 4GB |

---

## 三、第一步：启动基础设施（Docker）

### 3.1 拉取镜像并启动

```powershell
# 在项目根目录执行
cd d:\Data\IdeaData\Maket\SpringcloudMaket

# 启动基础设施（MySQL/Redis/ES/Nacos/RocketMQ/Sentinel/MinIO）
docker-compose -f docker-compose-infrastructure.yml up -d
```

### 3.2 验证容器状态

```powershell
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
```

期望输出 8 个容器全部 `Up`：

| 容器名 | 端口 | 用途 |
|--------|------|------|
| maket-mysql | 3307 | MySQL 8.0 |
| maket-redis | 6379 | Redis 7 |
| maket-es | 9200 | Elasticsearch 8 |
| maket-nacos | 8848 | Nacos 注册中心 |
| maket-rocketmq-namesrv | 9876 | RocketMQ 名称服务器 |
| maket-rocketmq-broker | 10911 | RocketMQ Broker |
| maket-sentinel | 8858 | Sentinel 控制台 |
| maket-minio | 9000 | MinIO 对象存储 |

> **注意：** 使用的是 `docker-compose-infrastructure.yml`，MySQL 端口为 **3307**（与项目 application.yml 中的 `${MYSQL_PORT:3307}` 一致），Redis 有密码 `root`。

### 3.3 等待 MySQL 就绪

```powershell
# 等待 MySQL 完全启动（约 30-60 秒）
docker logs maket-mysql --tail 5
# 看到 "ready for connections" 表示就绪
```

---

## 四、第二步：导入数据库

### 4.1 导入主数据库 dump

```powershell
# master_dump.sql 包含全部 10 个数据库的建库建表 + 种子数据
docker exec -i maket-mysql mysql -uroot -proot < sql\master_dump.sql
```

此脚本会创建以下数据库并填充数据：

| 数据库 | 用途 | 包含表 |
|--------|------|--------|
| maket_admin | 运营后台 | t_sys_user, t_sys_role, t_sys_permission |
| maket_auth | 认证 | t_user（用户表） |
| maket_user | 用户信息 | t_user（扩展用户信息） |
| maket_product | 商品 | t_product_spu, t_product_sku |
| maket_order | 订单 | t_order, t_order_item |
| maket_pay | 支付 | t_pay_order |
| maket_marketing | 营销 | 优惠券、秒杀活动 |
| maket_store | 商家 | t_store, t_store_staff |
| maket_message | 消息 | 消息模板 |
| nacos_config | Nacos | Nacos 配置存储 |

### 4.2 执行补充初始化脚本

```powershell
# RBAC 权限体系（运营端角色和权限数据）
docker exec -i maket-mysql mysql -uroot -proot < sql\init_rbac.sql

# 商家子账号表
docker exec -i maket-mysql mysql -uroot -proot < sql\init_store_staff.sql

# 订单归档表
docker exec -i maket-mysql mysql -uroot -proot < sql\init_order_archive.sql

# 员工激活表
docker exec -i maket-mysql mysql -uroot -proot < sql\init_staff_activation.sql
```

### 4.3 验证数据库

```powershell
docker exec -it maket-mysql mysql -uroot -proot -e "SHOW DATABASES;"
```

应看到 10 个数据库：`maket_admin`, `maket_auth`, `maket_marketing`, `maket_message`, `maket_order`, `maket_pay`, `maket_product`, `maket_store`, `maket_user`, `nacos_config`

---

## 五、第三步：创建测试账号

`master_dump.sql` 中的用户密码是 BCrypt 加密的，无法直接还原。需要注册一个新用户或重置密码。

### 方案 A：注册新用户（推荐）

```powershell
# 1. 获取图形验证码
$captcha = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/captcha" -Method Get
$captchaKey = $captcha.data.key
Write-Host "Captcha Key: $captchaKey"

# 2. 注册
$body = @{
    username = "testuser"
    password = "123456"
    confirmPassword = "123456"
    captchaKey = $captchaKey
    captchaCode = "0000"   # 开发环境验证码输出到控制台，查看 auth 服务日志
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://localhost:8080/api/auth/register" `
    -Method Post -Body $body -ContentType "application/json"
```

> **注意：** 注册接口需要验证码。开发环境验证码会打印到 `maket-auth` 的日志中。如果你还没启动 auth 服务，可以先启动 auth 服务再注册。

### 方案 B：直接向数据库插入已知密码的用户

```sql
-- 连接到 MySQL
docker exec -it maket-mysql mysql -uroot -proot maket_auth

-- 插入测试用户（密码为 123456 的 BCrypt 哈希）
-- 注意：BCrypt 的 $ 符号在 Docker exec 中需要转义
INSERT INTO t_user (id, username, password, nickname, phone, status, user_type, level, points, gender, deleted)
VALUES (10, 'testuser', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E',
        '测试用户', '13800000001', 1, 1, 1, 0, 0, 0);
```

> 如果你使用上述 SQL 但密码不对，请使用方案 A 注册新用户。

### 方案 C：使用 Java 代码生成 BCrypt 密码

```java
// 在任意 Java 环境中运行
import cn.dev33.satoken.secure.BCrypt;
public class GenPwd {
    public static void main(String[] args) {
        System.out.println(BCrypt.hashpw("123456"));
    }
}
```

将输出的哈希值替换到 INSERT 语句中。

---

## 六、第四步：启动微服务

### 6.1 编译项目

```powershell
cd d:\Data\IdeaData\Maket\SpringcloudMaket

# 跳过测试编译（测试依赖刚添加，需要先下载）
mvn clean install -DskipTests -T 4
```

### 6.2 启动顺序（IDEA 中逐个启动）

按依赖顺序启动，每启动一个等 Nacos 注册成功后再启动下一个：

| 顺序 | 服务 | 端口 | 启动类 | 依赖 |
|:--:|------|:---:|------|------|
| 1 | maket-auth | 8081 | `AuthApplication` | MySQL, Redis |
| 2 | maket-user | 8082 | `UserApplication` | MySQL, Redis |
| 3 | maket-product | 8083 | `ProductApplication` | MySQL, Redis, ES |
| 4 | maket-order | 8086 | `OrderApplication` | MySQL, Redis, RocketMQ |
| 5 | maket-pay | 8087 | `PayApplication` | MySQL, Redis, RocketMQ |
| 6 | maket-cart | 8085 | `CartApplication` | Redis |
| 7 | maket-marketing | 8088 | `MarketingApplication` | MySQL, Redis, RocketMQ |
| 8 | maket-store | 8089 | `StoreApplication` | MySQL, Redis |
| 9 | maket-search | 8084 | `SearchApplication` | ES, Redis |
| 10 | maket-admin | 8090 | `AdminApplication` | MySQL, Redis |
| 11 | maket-message | 8091 | `MessageApplication` | MySQL, Redis, RocketMQ |
| 12 | maket-gateway | 8080 | `GatewayApplication` | Nacos, Redis |

> **压测最小启动集：** 只需要 **auth + product + order + pay + gateway** 5 个服务即可运行压测脚本。

### 6.3 在 IDEA 中设置启动参数

每个服务的 VM options 建议设置：

```
-Xms256m -Xmx512m
```

### 6.4 验证服务启动

```powershell
# 检查 Nacos 注册列表
Invoke-RestMethod -Uri "http://localhost:8848/nacos/v1/ns/service/list?pageNo=1&pageSize=20" | ConvertTo-Json

# 确认网关可访问
Invoke-RestMethod -Uri "http://localhost:8080/api/auth/captcha" -Method Get
```

---

## 七、第五步：获取 Token 并预热

### 7.1 登录获取 Token

```powershell
$body = @{ username = "testuser"; password = "123456" } | ConvertTo-Json
$response = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" `
    -Method Post -Body $body -ContentType "application/json"
$token = $response.data.token
Write-Host "Token: $token"
```

### 7.2 预热缓存

```powershell
# 预热商品详情缓存（跑 100 次请求触发 Caffeine + Redis 缓存写入）
for ($i = 0; $i -lt 100; $i++) {
    try {
        Invoke-WebRequest -Uri "http://localhost:8080/api/product/detail/1" `
            -Headers @{ "Authorization" = $token } | Out-Null
    } catch {}
}
Write-Host "缓存预热完成"
```

### 7.3 预热 Redis 库存

```powershell
# 通过 MySQL 连接设置 Redis 库存（为秒杀压测准备）
# 或者通过 Redis CLI 直接设置
docker exec -it maket-redis redis-cli -a root SET product:stock:1 100000
```

---

## 八、第六步：运行 JMeter 压测

### 8.1 修改 JMeter 脚本中的 Token

打开 `stress-test/maket-stress-test.jmx`，将 `${BEARER_TOKEN}` 替换为第 7.1 步获取的实际 token。

或者通过命令行参数传入：

```powershell
# 创建结果目录
mkdir stress-test\results -Force

# 场景一：商品详情查询（缓存命中）
jmeter -n -t stress-test/maket-stress-test.jmx `
  -JBEARER_TOKEN="你的token" `
  -JPRODUCT_ID=1 `
  -l stress-test/results/result-product.jtl `
  -e -o stress-test/reports/product/

# 场景二：秒杀库存扣减
# 先重置 Redis 库存
docker exec -it maket-redis redis-cli -a root SET product:stock:1 100000

jmeter -n -t stress-test/maket-stress-test.jmx `
  -JBEARER_TOKEN="你的token" `
  -JSKU_ID=1 `
  -l stress-test/results/result-seckill.jtl `
  -e -o stress-test/reports/seckill/

# 场景三：订单创建
jmeter -n -t stress-test/maket-stress-test.jmx `
  -JBEARER_TOKEN="你的token" `
  -JSKU_ID=1 `
  -l stress-test/results/result-order.jtl `
  -e -o stress-test/reports/order/
```

### 8.2 渐进式加压策略

```powershell
# 阶段 1：低并发验证（10 线程，60s）
jmeter -n -t stress-test/maket-stress-test.jmx -JTHREADS=10 -JDURATION=60 -l results/warmup.jtl

# 阶段 2：中等并发（50 线程，120s）
jmeter -n -t stress-test/maket-stress-test.jmx -JTHREADS=50 -JDURATION=120 -l results/mid.jtl

# 阶段 3：目标并发（100 线程，300s）
jmeter -n -t stress-test/maket-stress-test.jmx -JTHREADS=100 -JDURATION=300 -l results/target.jtl

# 阶段 4：极限压测（200 线程，300s）
jmeter -n -t stress-test/maket-stress-test.jmx -JTHREADS=200 -JDURATION=300 -l results/peak.jtl
```

### 8.3 查看报告

```powershell
# 打开 HTML 报告
start stress-test/reports/product/index.html
```

---

## 九、压测期间监控

### 9.1 Sentinel 控制台
```
http://localhost:8858
账号/密码：sentinel/sentinel
→ 查看实时 QPS、限流触发次数、降级状态
```

### 9.2 Nacos 控制台
```
http://localhost:8848/nacos
→ 查看服务注册状态
```

### 9.3 RocketMQ 控制台
```
http://localhost:18088
→ 查看消息积压、消费延迟
```

### 9.4 关键监控命令

```powershell
# Redis 连接数
docker exec -it maket-redis redis-cli -a root INFO clients | Select-String "connected_clients"

# Redis 内存
docker exec -it maket-redis redis-cli -a root INFO memory | Select-String "used_memory_human"

# MySQL 连接数
docker exec -it maket-mysql mysql -uroot -proot -e "SHOW PROCESSLIST" | Measure-Object -Line

# JVM 内存（如果启动了 Actuator）
curl http://localhost:8083/actuator/metrics/jvm.memory.used
```

---

## 十、停止服务

```powershell
# 停止 Docker 基础设施
docker-compose -f docker-compose-infrastructure.yml down

# 如需清理数据卷
docker-compose -f docker-compose-infrastructure.yml down -v
```

---

## 十一、常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| Nacos 连接失败 | Nacos 未完全启动 | 等待 30s 后重试，检查 `docker logs maket-nacos` |
| 服务启动报 `Unknown database` | 未导入数据库 | 执行第四步的 SQL 导入 |
| Sentinel 无数据 | 服务未连接 Sentinel | 检查 `application.yml` 中 `sentinel.transport.dashboard` 配置 |
| 注册需要验证码 | 验证码在 auth 服务日志中 | 查看 `maket-auth` 容器日志或 IDEA 控制台输出 |
| 登录返回 401 | Token 过期或密码错误 | 重新登录获取 Token |
| ES 连接失败 | ES 未完全启动 | 等待 60s，检查 `docker logs maket-es` |
| RocketMQ 发送失败 | Broker 未连接 Namesrv | 检查 `docker logs maket-rocketmq-broker` |
| 端口冲突 | 本地端口被占用 | `netstat -ano \| findstr "8080 8081 8083"` 查找并终止占用进程 |