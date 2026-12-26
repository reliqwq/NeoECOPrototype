---
navigation:
  title: ECOP 网络子系统频道通讯核心
  icon: neoecoprototype:subsystem_channel_module
  position: 100
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:subsystem_channel_module
  - neoecoprototype:wireless_link_card
  - neoecoprototype:l1_signal_booster_card
---

# ECOP 网络子系统频道通讯核心

<Row>
  <BlockImage id="neoecoprototype:subsystem_channel_module" scale="4"></BlockImage>
</Row>

## 简介

ECOP 提供方便快捷的无线方案。将 **ECOP 网络子系统频道通讯核心**（简称“无线通讯核心”）接入 ME 控制器网络，再用 <ItemLink id="neoecoprototype:wireless_link_card" /> 绑定设备，即可获得 **6 个 ME 控制器单面的频道数**。

## 怎么搭

1. 将无线通讯核心贴着 ME 控制器或它的密集线缆放置，接入控制器网络。
2. 手持 <ItemLink id="neoecoprototype:wireless_link_card" />，Shift+右键无线通讯核心进行标记。
3. 再 Shift+右键任意网络设备，建立无线连接。

手持卡片时 **Shift+滚轮** 在「连接 / 断开」模式间切换：连接模式下放置设备会自动连到卡片标记的出口，Shift+右键设备负责标记或连线；断开模式下放置设备不会自动连接，Shift+右键设备会拆掉它身上的所有无线链路。**右键空气** 可查看标记出口所在网络的剩余频道。

## 界面查看

右键无线通讯核心打开面板：

- **左列（选节点）**：选择一个无线出口，查看该出口当前承载网络的频道占用情况。
- **中列（看总览）**：查看整台核心的频道使用情况、剩余总数和所在维度。
- **右列（精确控制）**：高亮所选接入点与远端设备、刷新频道状态，或断开选中的设备。

## 必读规则

- **自动连接**：快捷栏里有已标记且处于连接模式的链路复用连接卡放下的设备会自动连接网络。<br/>
   安装 Curios 后，处于连接模式的卡片放在对应的饰品栏位也会触发自动连接。<br/>
   切到断开模式不会自动连接。
- **距离限制**<br/>
   默认 50 格。<br/>
   无线通讯核心右侧升级槽可放 <ItemLink id="neoecoprototype:l1_signal_booster_card" />：每张使范围翻倍，依次为 100、200、400 格。<br/>
   放满 4 张后不再限制距离。
- **默认每条在线链路 50 AE/t 的耗电**
- **会连成环的链路会被拒绝**
