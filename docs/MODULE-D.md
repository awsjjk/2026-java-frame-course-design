# 模块 D：药品库存与财务结算 —— 实现说明与验收手册

> 负责人：成员 D　｜　分支：`feat/module-d`　｜　对应设计文档：`docs/DESIGN.md` 第 2.2 / 2.4 / 3.3 / 4.2 / 4.4 / 4.5 / 5 / 6.4 节
>
> 本文档只描述模块 D 的落地细节；库表、状态枚举、错误码、URL 均以设计文档冻结版为准，未做任何变更。

---

## 1. 模块边界

模块 D 负责 **4 张表 + 10 组接口 + 2 个跨模块 Facade + 1 个支付回调**：

| 表 | 作用 | 关键约束 |
| --- | --- | --- |
| `inventory_item` | 药品/耗材主数据与可用库存 | `uk_sku_code` 唯一；`version` 乐观锁字段；逻辑删除 `is_deleted` |
| `stock_log` | 不可变出入库流水 | 入库正数、出库负数；`ref_biz_type` 记录 `PURCHASE/EMR/ADJUST` |
| `bill_order` | 统一账单主表 | `uk_biz_source(biz_type, biz_id)` 一张业务单据只能生一张账单 |
| `bill_detail` | 账单费用明细（名称/单价快照） | 删除/改价不影响历史账单对账 |

**红线**：模块 D 不写 `clinic` / `boarding` / `user` 的任何表；需要用户与宠物信息时只调用模块 A 的 `UserFacadeService`；支付寄养账单时只按冻结契约回调模块 C 的订单完成方法。

代码全部落在 `com.petcare.finance` 与 `resources/mapper/finance/`：

```
src/main/java/com/petcare/finance/
├── controller/   InventoryController, StockLogController, BillController, ReportController
├── service/      InventoryService, BillService, ReportService
│   ├── impl/     InventoryServiceImpl, BillServiceImpl, ReportServiceImpl
│   ├── InventoryFacadeService   ← 暴露给模块 B/C
│   └── BillFacadeService        ← 暴露给模块 B/C
├── mapper/       InventoryItemMapper, StockLogMapper, BillOrderMapper, BillDetailMapper
└── model/        entity / dto / vo
src/main/resources/mapper/finance/*.xml
```

---

## 2. 接口清单（对应 DESIGN 6.4）

| 编号 | 方法与路径 | 角色 | 说明 |
| --- | --- | --- | --- |
| D01 | `POST /api/inventory`<br>`PUT /api/inventory/{itemId}` | STAFF、ADMIN | 新增主数据；修改单价/阈值/上下架等（**部分字段更新**，库存数量不可直接改） |
| D02 | `GET /api/inventory` | DOCTOR、STAFF、ADMIN | 分页检索，支持 `category`、`keyword`（品名/SKU）、`status`、`lowStockOnly=true` |
| D03 | `POST /api/inventory/{itemId}/stock-in` | STAFF、ADMIN | 采购入库(1)/盘盈调增(3)，原子加库存并写流水 |
| D04 | `POST /api/inventory/{itemId}/stock-adjust` | STAFF、ADMIN | 盘亏报损(4) 原子减库存，余量不足报 `50002` |
| D05 | `GET /api/stock-logs` | STAFF、ADMIN | 流水分页，支持 `itemId`、`changeType`、`startDate`、`endDate` |
| D06 | `GET /api/bills` | 全角色 | 分页；宠主强制只看本人；支持 `payStatus`、`bizType`、`keyword`(账单号) |
| D07 | `GET /api/bills/{billId}` | 全角色 | 详情，`resultMap <collection>` 级联返回 `details`；宠主校验归属 |
| D08 | `POST /api/bills/{billId}/pay` | OWNER、STAFF、ADMIN | 幂等核销；寄养账单支付成功后回调 C |
| D09 | `PUT /api/bills/{billId}/void` | ADMIN | 未支付账单作废 `0 → 2` |
| D10 | `GET /api/reports/overview?days=7` | ADMIN | 营收分类汇总、近 N 天趋势、用药 Top10、低库存数 |

请求示例（D01 部分更新，只提交要改的字段）：

```json
PUT /api/inventory/3
{ "unitPrice": 52.00, "warningThreshold": 8, "status": 1 }
```

响应统一为 `Result<T>`；分页数据为 `PageResult<T>`（`total/pageNum/pageSize/list`）。账单详情中的费用项字段名为 `details`，与前端 `pages-finance.js` 一致。

---

## 3. 跨模块冻结契约（模块 B / C 直接注入使用）

```java
// 模块 D 提供
package com.petcare.finance.service;

public interface InventoryFacadeService {
    /** 处方原子扣库存 + 写 stock_log；库存不足 50002 / 已下架 50003；必须在调用方事务中运行 */
    ItemSnapshotDTO deductStockForPrescription(Long itemId, Integer quantity, Long emrId, Long operatorId);
}

public interface BillFacadeService {
    /** 生成待支付账单与明细；bizType+bizId 重复生单抛 50005 */
    BillCreateResultDTO createBill(BillCreateRequest request);
}
```

`BillCreateRequest` 组装方式（模块 B 的门诊账单）：

```java
BillCreateRequest request = new BillCreateRequest();
request.setOwnerId(ownerId);
request.setBizType(1);          // 1 门诊诊疗（bizId = emr_id）
request.setBizId(emrId);
request.setItems(List.of(
        new BillItemDTO(null, "门诊诊疗费", consultFee, 1),                 // itemId 为 null
        new BillItemDTO(itemId, snapshot.getItemName(), snapshot.getUnitPrice(), qty)
));
billFacadeService.createBill(request);
```

模块 C 的寄养账单：`bizType = 2`、`bizId = boarding_order.order_id`、费用项为「宠物寄养费（笼位号）」，数量为实际住宿天数。

**模块 D 回调模块 C**：`BillServiceImpl.payBill` 在 `bizType == 2` 且支付成功后，通过
`BoardingCompletionNotifier` 调用容器中 `markOrderCompleted(Long)` 方法（即 DESIGN 第五节冻结的
`BoardingCallbackService` 契约）。为避免模块 D 在 C 合并前重复声明同一个接口文件、造成 add/add
合并冲突，这里按**方法契约**做可选绑定：C 的实现合并后自动生效，尚未合并时只打印告警日志。
联调完成后可把 Notifier 换成直接注入 `BoardingCallbackService`，业务代码无需改动。

---

## 4. 事务与并发控制落地

| 场景 | 实现 |
| --- | --- |
| 处方扣库存 | `UPDATE inventory_item SET stock_qty = stock_qty - #{qty}, version = version + 1 WHERE item_id = ? AND status = 1 AND is_deleted = 0 AND stock_qty >= #{qty}`，影响 0 行再区分「不存在 / 已下架 / 不足」，**禁止先查后减** |
| 入库 / 调减 | 同样使用条件更新；`before_qty` 由「更新后库存 ± 变动量」反推，全程持有行锁，避免并发覆盖 |
| 账单幂等生单 | 先查 `biz_type + biz_id`，再依赖 `uk_biz_source` 唯一索引兜底，重复调用抛 `50005` |
| 支付幂等 | `UPDATE bill_order ... WHERE bill_id = ? AND pay_status = 0`，影响 0 行抛 `50004`，防止重复核销 |
| 作废 | `UPDATE ... WHERE pay_status = 0`，已支付/已作废同样抛 `50004` |
| 事务注解 | 写操作统一 `@Transactional(rollbackFor = Exception.class)`；`deductStockForPrescription` 传播行为默认 `REQUIRED`，加入模块 B 的病历事务，任一处失败整体回滚 |

报表口径：营收 = `pay_status = 1` 的账单按 `paid_at` 落在统计区间内求和；趋势按日补齐（无营收的日期补 0）；用药 Top10 取已支付门诊账单中 `item_id` 非空的明细，**按 `item_id` 归并**（展示药品当前品名，排序为 `用量 DESC, 金额 DESC, item_id ASC`），因此药品改名或重名不会拆散/误合并统计。

---

## 5. 测试覆盖

`src/test/java/com/petcare/finance/ModuleDIntegrationTest.java`（Spring Test + MockMvc + H2）。
测试建表拆成两个脚本，避免改动全组共用的 `schema-h2.sql`：

- `src/test/resources/sql/schema-h2.sql`：模块 A 的表（原样复用，未修改）
- `src/test/resources/sql/schema-h2-finance.sql`：模块 D 的 4 张表（本模块新增）

1. **库存闭环**：建档 → 重复 SKU `50001` → 宠主越权 `10003` → 入库 20 → 报损 5 → 超量调减 `50002` → 非法入库类型 `10001` → 阈值调整后 `lowStockOnly` 命中 → 流水记录前后数量/操作人/备注 → 宠主查库存/流水被拦截。
2. **扣库存原子性**：扣 3 后余 7 且生成 `EMR` 负向流水；扣 100 报 `50002` 且不产生脏流水；下架报 `50003`；数量 0 报 `10001`。
3. **账单生命周期**：生单 81 元（诊疗费 + 2 盒药）→ 重复生单 `50005` → 空操作人 `10001` → 宠主数据隔离 → 明细级联 2 条 → 支付成功（列表回显收银员）→ 重复支付 `50004` → 报表营收/趋势/用药 Top10 → 寄养账单支付触发 C 回调 → 作废后不可支付 → 最终报表 381 元。
4. **用药统计口径**：A 药开 2 盒 → 改名 → 再开 1 盒；B 药与 A 原名重名开 1 盒 → Top10 按 `item_id` 归并为 A=3、B=1，且展示 A 的当前品名。

运行：

```bash
mvn test            # 8 个用例（模块 A 3 + 模块 D 4 + 骨架 1）
mvn clean package   # 产出 target/petcare-ssm.war
```

---

## 6. 本地验收步骤

1. **建库**：MySQL 8 先执行 `sql/petcare_init.sql`（16 张表全量 DDL），再执行 `sql/module-d-seed.sql`
   （模块 D 的 5 条药品种子数据）。种子单独成文件，避免与 B/C 在同一脚本末尾追加数据时冲突。
2. **配置**：设置环境变量 `MYSQL_PASSWORD=<你的 root 密码>`；如需改库地址用 `PETCARE_DB_URL`。
3. **打包部署**：`mvn clean package`，将 `target/petcare-ssm.war` 放入 Tomcat 9 `webapps`，访问 `http://localhost:8080/petcare-ssm`。
4. **前端**：直接打开 `frontend/index.html`，在「后端服务地址配置」填入 `http://localhost:8080/petcare-ssm`。
5. **模块 D 演示路径**（前台/管理员账号）：
   - 「药品与耗材库」→ 新增药品 → 入库 → 查看出入库流水；
   - 医生开处方后，「财务账单」出现待支付账单 → 明细 → 支付核销 / 作废（管理员）；
   - 管理员「工作台」查看总营收、门诊/寄养分类营收、趋势图与用药 Top10。
6. **对接验收**：模块 B/C 合并后按 `docs/DESIGN.md` 7.2 的闭环 1/2/3 复跑，重点核对库存扣减、`stock_log` 负向流水、账单明细与支付回写。

---

## 7. 交接注意

- 模块 D **只修改自己目录**：`src/main/java/com/petcare/finance/**`、`src/main/resources/mapper/finance/**`、
  `src/test/java/com/petcare/finance/**`、`src/test/resources/sql/schema-h2-finance.sql`、`docs/MODULE-D.md`、
  `sql/module-d-seed.sql`。**不改** `common`、`config`、`pom.xml`、`sql/petcare_init.sql`、`sql/schema-h2.sql`，
  保证与模块 A/B/C 的分支合并时零冲突。
- 寄养回调不再声明 C 的接口文件，而是按 `markOrderCompleted(Long)` 方法契约动态绑定；
  C 的实现类请勿注入模块 D 的 Service（避免循环依赖）。
- 前端 `pages-finance.js` 字段已对齐：`stockQty/warningThreshold/lowStockOnly`、`bill.details`、`report.clinicRevenue/boardingRevenue/totalRevenue/revenueTrend/topMedicines/lowStockCount`。
- 按 `AGENTS.md`：本分支未合并 `main`，需走 Pull Request 审查后再合并。
