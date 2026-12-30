# 现量读数

由 `python tools/gen_status.py` 从本地产物生成，不要手改；规则与守卫写法见 `AGENTS.md`。

| 项 | 读数 | 出处 |
|---|---|---|
| 生成时间 | 2026-12-30 21:18 | 本机时钟 |
| 最近提交日期 | 2026-12-30 | `git log -1 --format=%cs` |
| eco 基线 | neoecoae-21.3.3-0920014d.jar | `build.gradle` |
| eco 基线 SHA-256 | 0920014df159b40c137ba970394591853dcc7fad57bdb9b995671187109124a4 | 基线 jar 逐字节 |
| 编译类 / 点名 eco 类型 | 516 / 151（缺 0） | `tools/audit_eco_abi.py` 口径 |
| eco 成员引用 / ABI 缺失 | 581 / 132 | `tools/audit_eco_abi.py` |
| 构造子描述符 / 缺失 | 71 / 0 | `tools/audit_eco_ctors.py` |
| JUnit | 329/329（失败 0，错误 0，跳过 0） | `build/test-results/test/*.xml` |
| GameTest | 423/423 | `run-gametest/logs/latest.log` |

ABI 缺失数是 javap 对父类成员、接口默认方法与 `<init>` 的已知假阳性，跨版本比对时看增量而非绝对值。
GameTest 取最近一次 `All N required tests passed` 的日志；失败日志不计入。
