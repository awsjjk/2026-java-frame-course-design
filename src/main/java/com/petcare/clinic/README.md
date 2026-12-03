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
第二条流程的 B 端代码与事务已实现，D 缺席时不会假装完成；最终业务闭环仍需要 D 适配器联调。

以上按完整业务流程组织，不将单独新增、修改算作两个功能；登录注册使用 A 模块已有实现。本模块提供页面对接、输入校验、角色/归属检查、事务和自动化测试。分支开发与 PR 记录用于体现协作；最终仍需按老师评分表在小组系统中演示运行。

## 功能与接口

对齐 docs/DESIGN.md 的 B01—B10：新增/查询/停复诊排班，挂号、预约分页、退号、叫号，病历处方提交、病历详情及宠物历史病历。查询返回适配现有前端的字段与统一 Result/PageResult。

挂号使用条件 UPDATE 原子减号源；退号先条件变更预约状态再返还号源。病历提交锁预约，检查接诊医生、防重复病历；价格只接受库存服务快照，任何失败在同一事务回滚。宠主预约及病历限制本人归属；医生预约列表限制本人排班。

使用现有 sql/petcare_init.sql 中四张 B 表，不需要修改建表结构。普通挂号与排班可以独立运行。

## 与 D 的对接边界（未实现 D 模块）

D 目前没有库存/账单实现，且其冻结文档没有给出 DTO 的完整 Java 类型。B 用 ClinicFinancePort 声明调用方接口，避免在 B 中创建 D 文件、访问 D Mapper 或伪造成功。D 同学后续在自己的 service 包提供一个实现该接口的 Spring Bean：

- deductStockForPrescription 委托 D 文档中的 InventoryFacadeService，返回药品名称与单价。
- createClinicBill 委托 BillFacadeService，bizType=1，bizId=emrId，费用包含诊疗费与药品明细。
- 两者必须使用同一个数据源和事务管理器，传播 REQUIRED 或 MANDATORY，禁止 REQUIRES_NEW/异步调用。

没有实现该端口时应用仍可启动，提交病历返回业务错误 30006，预约保持就诊中，不保存不完整的病历。待 D 适配器实现后才能真实验收“处方扣库存与生成账单”的跨模块流程。这不是 D 的生产实现；测试中的替身只用于验证 B 事务边界。

## 验证与 PR

运行 `mvn test`。ModuleBIntegrationTest 使用独立 B 测试建表脚本，覆盖权限、校验、余号竞争、退号幂等、医生归属、病历隐私及跨服务事务回滚。测试只使用 H2 内存库。实际 MySQL/Tomcat 与 D 联调需小组环境补充验收。

提交仅勾选本说明所在 clinic 包、src/main/resources/mapper/clinic/、src/test/java/com/petcare/clinic/、src/test/resources/clinic/、frontend/js/pages-clinic.js。
推送分支 feat/xyphier-module-b 后，创建 base=main、compare=feat/xyphier-module-b 的 PR，由组长审核合并。
