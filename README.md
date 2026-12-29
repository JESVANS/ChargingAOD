<p align="center">
  <img src="docs/logo.svg" width="120" alt="ChargingAOD Logo" />
</p>

<h1 align="center">ChargingAOD · 每日充电看板</h1>

<p align="center">
  为 <strong>Galaxy Watch 8 Classic (SM_L500 / Wear OS 6)</strong> 打造的轻量低功耗床头充电看板与动态时钟 AOD 应用
</p>

## 动画与风格展示

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/demo_dot_matrix_entry.gif" width="220" alt="潮流点阵体入场动画演示" /><br />
      <strong>潮流点阵体</strong><br />
      </td>
    <td align="center" width="33%">
      <img src="docs/demo_samsung_switch.gif" width="220" alt="三星经典数字切换动画演示" /><br />
      <strong>三星经典</strong><br />
      </td>
    <td align="center" width="33%">
      <img src="docs/demo_hollow_switch.gif" width="220" alt="极简镂空描边沿边缘切换动画演示" /><br />
      <strong>极简镂空描边 </strong><br />
      </td>
  </tr>
</table>

---

## 核心特性

- **无感充电唤起与系统 AOD 联动**
  - 通过静默前台监听服务实时响应插电（`ACTION_POWER_CONNECTED`）、息屏 / Dreaming 与息屏状态，配合 `DisplayManager.DisplayListener` 在从其他表盘/界面回到闲置状态时即时重现看板。
  - 与手表系统 **息屏显示 (AOD)** 开关联动：系统 AOD 关闭时自动静默不唤起，正在显示的看板也会立即退出。
  - **零通知打扰**：不申请通知栏展示权限，后台静默运行且不打断日常使用。
- **三款定制纯矢量数字字体与专属切字动效**
  - **三星经典（`SAMSUNG_BOLD`）**：圆润旗舰几何数字；入场为「冒号居中弹出 → 左右数字弹出 → 日期上顶」，分钟切换采用**笔画擦除 + 手写字迹**动画。
  - **极简镂空描边（`HOLLOW_NEON`）**：纯轮廓透底描边（OLED 低像素负载）；分钟切换采用**沿外圈及内孔边缘动态擦除 + 激光光点描边**。
  - **潮流点阵体（`DOT_MATRIX`）**：5×7 精密圆点矩阵；入场先呈现暗点阵列、亮点随机点亮、日期直接淡入；分钟切换时**公用亮点稳态不变，变化点位并行逐个熄灭与点亮**。
- **时段 × 天气融合动态背景**
  - 免 Key 接入 [Open-Meteo](https://open-meteo.com/) 实时天气（支持自动定位或手动预设城市，30 分钟本地缓存）。
  - 将清晨 / 上午 / 午后 / 傍晚 / 深夜与晴 / 多云 / 阴 / 雾 / 雨 / 雷雨 / 雪天融合渲染为多层动态天空、星月、雨雪及云雾背景。
- **动态电量秒针环与起点样式自定义**
  - 外圈电量环同步作为实时秒针使用：起点标记（红点 / 指针）指向当前秒数，末端保留白点，满电（100%）重合时自动切换为与百分比同色的绿点 / 绿指针。
  - 入场动画起点自动提前 3 秒锚定，约 2.87 秒扫环结束后与真实时间零跳变无缝衔接转动。
  - 设置中支持实时预览切换 **逐秒跳动（默认，带机械感轻快回弹缓动）** / **连续扫秒**，以及 **点状（默认）** / **指针（燕尾镂空圆孔箭头）** 样式。
- **表盘交互与 OLED 防烧屏**
  - 支持加速度计自动四向旋转（`0° / 90° / 180° / 270°`，平放充电座防误触发死区）。
  - 防烧屏微位移错峰至每分钟第 **30 秒**触发，不与整分数字动画重叠。
  - 长按看板直接进入设置页；按返回键在充电中保持热任务退回桌面以便秒级回显。

## 内存与省电优化

- **离电零唤醒**：`SCREEN_OFF` / `DREAMING_STARTED` 广播及 `DisplayListener` 仅在充电期间动态注册，拔掉充电器后零背景唤醒。
- **智能分级帧率与零重绘开销**：入场动画 `60fps`，动态天气/星点背景 `24fps`，连续扫秒 `20fps`；逐秒跳动模式仅在 `220ms` 跳格期间升至 `60fps`（呼吸脉冲期 `12fps`），静止期精准休眠至下一整秒，切到后台降至 `0fps`；动态动画值在 `Canvas` 阶段局部读取，避免整棵 Compose 树重组，并复用 `Brush` / `Path` / 原始坐标数组消除帧内 GC 分配。
- **低功耗传感器与节流 IPC**：重力传感器采用 `2Hz` 批处理采样；`ACTION_BATTERY_CHANGED` 对 `computeChargeTimeRemaining()` 进行节流与去重；HTTP 天气请求启用 `gzip` 压缩与并发互斥。

## 构建与安装

- 环境要求：Android Studio（JDK 11+）、Android SDK `compileSdk = 37`、`minSdk = 36`（Wear OS 6）。

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 开源协议

本项目基于 **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)** 开源发布。
