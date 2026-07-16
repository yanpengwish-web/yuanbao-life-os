# 元宝理财

元宝理财是与“元宝日程”“元宝生活”完全隔离的原生 Android 应用模块，包名为
`com.yuanbao.finance`，本地数据库、资源、后台任务和安装包均独立。

## 1.0.0 首版功能

- **估值**：展示纳斯达克100、标普500、恒生科技、沪深300、创业板50的当前
  PE/PB、日变动和估值温度；联网时按日刷新，失败时明确进入离线参考模式。
- **仓位**：支持手动添加、编辑、删除，以及支付宝/同花顺截图的设备内中文 OCR
  识别；导入前必须人工核对，低置信度记录不会静默加入。
- **仓位图和风险诊断**：生成持仓环图，按风险资产暴露、集中度、分散度和现金缓冲
  给出可解释评分与触发原因。
- **计划投入**：按上交所公布的 2026 年 A 股交易日自动补记计划本金，使用
  `(plan, tradingDate)` 唯一流水避免重复。计划投入是本地模拟账，不会向券商或基金
  销售机构下单、扣款或确认份额。
- **要闻**：聚合股市大事件、市场风向和政策，优先提供证监会官方原文，并支持打开
  来源页面。
- **本地备份**：持仓和计划可导出为 JSON，并可合并导入。

## 计算口径

首版称为“组合风险诊断”，不是投资顾问服务或监管风险评级。

```text
资金权重 = 单项市值 / 组合总值
风险资产暴露 = Σ(单项市值 × 资产风险权重) / (组合总值 - 保护现金)
```

默认使用平衡型风险暴露参考值 `50% ± 10%`。单股 `10%`、单基金 `30%` 是产品默认
集中度提醒线，不是监管标准。数据缺失、外币未折算或资产类型未知时，界面会给出
信息不足提示。

估值页面的百分比是“区间温度”：把当前 PE 映射至为每个指数单独说明的长期校准带。
它不等同于指数商授权的点时历史分位，也不是买卖信号。生产版若要提供严格的十年
日度历史分位，需要取得 Nasdaq、S&P DJI、恒生指数公司、中证指数或国证指数的
点时基本面数据许可。

## 主要来源

- ML Kit 中文文字识别：<https://developers.google.com/ml-kit/vision/text-recognition/v2/android>
- 中国证监会新闻发布：<https://www.csrc.gov.cn/csrc/xwfb/index.shtml>
- 上交所 2026 年休市安排：<https://www.sse.com.cn/disclosure/announcement/general/c/c_20251222_10802507.shtml>
- 沪深300官方事实表：<https://oss-ch.csindex.com.cn/static/html/csindex/public/uploads/indices/detail/files/zh_CN/000300factsheet.pdf>
- 创业板50官方事实表：<https://www.cnindex.com.cn/html2pdf/preview/jj_399673.pdf>

## 验证

核心层包含 OCR 解析和组合诊断单元测试。构建入口：

```powershell
.\gradlew.bat :finance:testDebugUnitTest :finance:assembleDebug
```
