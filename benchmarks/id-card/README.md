# IdCardValidator 对照测试

在 `bench/id-card-scan` 分支用 PowerShell 7 和 JDK 17 或 21 运行。脚本从 Git 读取原版 `f45d060` 并将类名改为 `Original`，与补丁 `9a6d035` 一起编译。请保留这两个提交的历史。

```powershell
mvn -B -ntp dependency:get "-Dartifact=jakarta.validation:jakarta.validation-api:3.0.2"
pwsh -File benchmarks/id-card/run.ps1
```

若本地 Maven 仓库不在默认位置，在第二条命令末尾加 `-ApiJar <jakarta.validation-api-3.0.2.jar 路径>` 即可。运行时不需要启动 Spring。

先对比 2,192,722 个输入的布尔结果。包括 null、长度 0 到 32、15 位和 18 位样本逐位替换所有 UTF-16 码元、两种格式的全部月日组合以及四位年份。遍历月日和年份时重新生成 18 位号码的校验码。

随后每个场景各启 5 个 JVM。每个 JVM 预先生成 10,000 条以 99 开头的合成数据，每轮交替安排两个实现的先后顺序。先预热 30 轮，再记录 21 轮，用 `System.nanoTime` 和 `ThreadMXBean.getThreadAllocatedBytes` 分别测耗时、当前线程分配的字节数。每轮检查通过条数。数据生成和正确性对照不计时。

[runs.csv](runs.csv) 每行是一次 JVM 里各项测量的中位数。模式 15、18 对应两种合法格式，模式 0 各占一半，每 5 条随机选一位换成问号。下表取模式 0 在 5 个 JVM 中的中位数，只测 `isValid` 本身。

| JDK | 原版耗时 | 补丁耗时 | 原版分配字节 | 补丁分配字节 |
| --- | ---: | ---: | ---: | ---: |
| 17.0.21.1 | 851,300 ns | 115,700 ns | 2,120,000 | 0 |
| 21.0.13.0.3 | 906,900 ns | 116,000 ns | 2,200,000 | 0 |
