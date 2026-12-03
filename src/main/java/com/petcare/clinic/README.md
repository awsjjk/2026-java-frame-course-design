# B 模块：挂号与门诊诊疗

本次只新增 clinic Java 包、mapper/clinic XML、clinic 测试及本说明；前端仅在 pages-clinic.js 代客挂号请求补充所选宠物 ownerId。不改公共配置、A/C/D 代码、生产数据库脚本或 Maven 依赖。

## 对照老师课设要求

本模块负责四张强关联表（超过每人至少三张的要求），均复用现有生产建表脚本：

| 表 | 业务职责 | 关联 |
| --- | --- | --- |
| doctor_schedule | 医生排班、挂号费、总号源与余号 | schedule_id 被预约表引用 |
| clinic_appointment | 挂号、退号、叫号和就诊状态 | schedule_id 关联排班；appt_id 被病历唯一引用 |
| medical_record | 诊断、治疗方案、医嘱 | appt_id 关联预约；emr_id 被处方引用 |
| prescription_item | 药品快照、用量和用法 | emr_id 关联病历，一份病历可有多项处方 |

关系：排班 1 → N 预约；预约 1 → 0或1 病历；病历 1 → N 处方明细。另通过现有外键关联 A 的宠物/用户和 D 的药品。

业务流程一：前台排班 → 宠主或前台挂号 → 原子扣号源 → 查询预约 → 退号并返还号源。
业务流程二：医生查询本人队列 → 叫号 → 填写诊断/治疗/处方 → 调用 D 扣库存与生单 → 完成就诊 → 宠主查看病历及历史。
第二条流程已通过 B 适配器连接真实 D 库存与账单服务，并用 H2 集成测试验证；小组实际 MySQL/Tomcat 环境仍需演示验收。

以上按完整业务流程组织，不将单独新增、修改算作两个功能；登录注册使用 A 模块已有实现。本模块提供页面对接、输入校验、角色/归属检查、事务和自动化测试。分支开发与 PR 记录用于体现协作；最终仍需按老师评分表在小组系统中演示运行。

## 功能与接口

对齐 docs/DESIGN.md 的 B01—B10：新增/查询/停复诊排班，挂号、预约分页、退号、叫号，病历处方提交、病历详情及宠物历史病历。查询返回适配现有前端的字段与统一 Result/PageResult。

挂号使用条件 UPDATE 原子减号源；退号先条件变更预约状态再返还号源。病历提交锁预约，检查接诊医生、防重复病历；价格只接受库存服务快照，任何失败在同一事务回滚。宠主预约及病历限制本人归属；医生预约列表限制本人排班。

使用现有 sql/petcare_init.sql 中四张 B 表，不需要修改建表结构。普通挂号与排班可以独立运行。

## 与 D 的实际对接

FinanceServiceAdapter 位于 B 的 service 包，实现 ClinicFinancePort，调用已合并的 InventoryFacadeService 与 BillFacadeService，不修改 D 的实现、公共配置或生产表结构。

- 药品扣库返回的名称、价格作为处方快照；数量、病历 ID、医生 ID 传给 D 记录出库流水。
- 自动生成门诊账单：bizType=1，bizId=emrId，ownerId 为预约宠主；费用包含诊疗费及处方药品。
- 适配器使用 MANDATORY，D 服务使用 REQUIRED，全部参加 B 的同一事务。库存不足或生单失败时，病历、处方、扣库、流水和预约完成状态整体回滚。
- 空处方仍生成诊疗费账单。重复提交病历不会重复扣库、生单。
- 原有隔离测试通过 Primary 测试替身验证 B；ModuleBFinanceIntegrationTest 不使用替身，调用真实 D 服务验证成功链路和失败回滚。

## 验证与 PR

运行 `mvn test`。ModuleBIntegrationTest 使用独立 B 测试建表脚本，覆盖权限、校验、余号竞争、退号幂等、医生归属、病历隐私及跨服务事务回滚。测试只使用 H2 内存库。新增真实 B/D 联调测试覆盖处方出库生单、库存不足回滚、账单冲突回滚和空处方计费。实际 MySQL/Tomcat 演示需小组环境补充验收。

提交仅勾选本说明所在 clinic 包、src/main/resources/mapper/clinic/、src/test/java/com/petcare/clinic/、src/test/resources/clinic/、frontend/js/pages-clinic.js。
推送分支 feat/module-b 后，创建 base=main、compare=feat/module-b 的 PR，由组长审核合并。

## 本次对接依据

核对 D 作者 nineo 的实现提交 7419ea8、修正提交 24856ba，以及 nineone0810-code 合并到 main 的 30278f8。接口与字段映射遵循 docs/MODULE-D.md，不改 D 的文件。

新增联调覆盖：上架药品正常开方；库存不足、药品下架、不存在时回滚；账单冲突时已扣库存与病历回滚；空处方仍计诊疗费；从 B 的 HTTP 接口提交病历，随后通过 D 的原有账单接口查询及支付。全部为 H2/MySQL 兼容模式自动化测试，真实 MySQL/Tomcat 环境仍需演示验收。

## B 模块审查修复

排班和预约列表改为 DoctorScheduleVO / ClinicAppointmentVO，时间字段使用 LocalDate/LocalDateTime，复用全局既有序列化器，确保日期与时间字符串格式一致。库存适配器防御 null 快照，由 B 服务转换成 BizCode.CONFLICT 并回滚；不再使用未注册的 30006，不改公共 BizCode。业务错误码与角色复用公共常量，挂号单号复用 OrderNoUtil。处方禁止同一 itemId 重复添加，医生应合并数量；校验发生在保存病历、扣库和生单之前。医嘱、用法用量统一 trim。B 的 Java 代码使用 Google Java Format 整理，移除联调测试无用探针与导入，叫号 HTTP 请求增加成功断言。

验收方式：当前分支自动化测试；另从最新 origin/main 导出隔离副本，只覆盖 B 模块后运行全部模块测试。隔离副本中的 A/C/D 与公共文件保持原样。此验证使用 Spring WebApplicationContext、MockMvc 和 H2，不代表已经在真实 MySQL/Tomcat 上启动部署。
