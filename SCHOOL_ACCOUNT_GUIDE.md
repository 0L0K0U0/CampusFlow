# CampusFlow 学校账号接入与验收说明 / School Account Integration Guide

## 1. 学校 Moodle 平台接入（Moodle REST Web Services）

CampusFlow 通过学校 Moodle 开放的标准 Web Services REST 接口同步课程任务，自动分类为 **Quiz（测验）**、**Assignment（作业）**、**Exam（考试）** 和 **Other（其他）**。

### 方法 A：使用 Moodle 安全密钥（Token，推荐）
1. 在电脑或手机浏览器登录学校 Moodle 网页端。
2. 点击右上角个人头像 → **偏好设置 (Preferences)** → **安全密钥 (Security keys)**。
3. 复制服务名称为 **`Moodle mobile web service`** 对应的密钥（Token）。
4. 打开 App 底部 **「账号同步」** → 点击 **「配置 / 授权」**：
   - 填写学校 Moodle 网址（需使用 `https://`，例如 `https://moodle.university.edu`）。
   - 粘贴复制的 Token，点击 **「验证并保存」**。

### 方法 B：使用学号密码换取 Token（适用于开放客户端直连的学校）
1. 在 **「配置 / 授权」** 弹窗中切换为 **「使用学号密码换取 Token」**。
2. 输入学校 Moodle 网址、学号及密码，App 会通过 HTTPS 调用 `/login/token.php?service=moodle_mobile_app` 换取安全令牌，并仅在本地加密存储令牌（不保存明文密码）。

### 调用的 Moodle 只读接口
- `core_webservice_get_site_info`：验证登录与获取学生信息
- `core_enrol_get_users_courses`：获取已选课程列表
- `core_calendar_get_action_events_by_timesort`：获取即将到期的课程待办事件
- `mod_assign_get_assignments`、`mod_quiz_get_quizzes_by_courses`：补全作业与测验详情及跳转链接

---

## 2. 学校 Outlook 邮箱接入（Microsoft Graph 只读权限）

CampusFlow 使用微软官方 **OAuth 2.0 授权码 + PKCE** 流程连接学校 Microsoft 365 / Outlook 邮箱，**仅申请只读权限 (`User.Read`, `Mail.Read`)**，绝不申请发信、删信或改写权限。

### 在 Microsoft Entra ID (Azure) 注册应用（供学校 IT 或个人开发测试）
1. 登录 [Microsoft Entra 管理中心](https://entra.microsoft.com/) → **应用注册 (App registrations)** → **新注册**。
2. **支持的账户类型**：选择「任何组织目录中的账户和个人 Microsoft 账户」或贵校单租户。
3. **重定向 URI**：选择 **公共客户端/本机 (移动和桌面)**，填写：
   ```text
   campusflow://auth
   ```
4. 进入 **API 权限 (API permissions)** → 添加权限 → **Microsoft Graph** → **委托的权限 (Delegated permissions)**：
   - `User.Read`
   - `Mail.Read`
   - `offline_access`
5. 复制应用 **Client ID**（以及学校 **Tenant ID**，若支持多租户可填 `common`）。
6. 打开 App **「账号同步」→「微软登录 / 配置」**，填入 Client ID 与 Tenant ID，点击 **「跳转微软官方登录 (只读 Mail.Read)」** 完成学校账号授权。

### 邮件待办提取规则
- 默认仅扫描**最近 7 天**收件箱 (`me/mailFolders/Inbox/messages`)。
- 自动识别提交作业、回复老师/助教、参加测验/考试、完成选课或活动报名等行动项，提炼为一句清晰的待办描述。
- 若邮件未写明具体截止时间（或表述为「待定 / TBD / 近期 / 下周」），截止时间将自动标为 **「待确认」**（英文界面显示 **To be confirmed**）。
- 点击任务卡片上的 **Outlook** 标签即可直接跳转到原始邮件。

---

## 3. 同步去重、勾选保留与容错机制

- **保留勾选状态**：重复同步 Moodle 或 Outlook 时，按 `moodleEventId` / `outlookMessageId` 更新截止时间与描述，**绝不覆盖用户在 App 内勾选的完成状态**。
- **跨源智能合并**：当 Moodle 活动与 Outlook 提醒邮件指向同一课程的同一任务时，自动合并为单条待办，同时保留 **Moodle** 与 **Outlook** 两个来源链接。
- **断网/鉴权失败容错**：连接失败时在首页与同步中心明确提示错误原因，并完整保留上次成功同步的待办清单。

---

## 4. 离线演示与验收测试说明

无需真实校园账号，打开 App 即可直接使用内置演示数据，并在 **「账号同步 → 演示数据与验收测试台」** 一键测试：
1. **重置 / 加载演示数据**：包含逾期作业、48 小时内临近测验、Moodle+Outlook 已合并任务、含「待确认」日期的中文/英文邮件待办、手动待办与已完成项。
2. **模拟邮件同步并合并去重**：模拟拉取新邮件并与已有 Moodle 任务合并去重，同时保留原有勾选状态。
3. **模拟 Moodle 连接失败**：触发 `HTTP 401` 错误提示并验证已有清单不受影响。

---

## 5. 构建可安装 APK / Build APK

```bash
gradle :app:assembleDebug
# 输出路径: app/build/outputs/apk/debug/app-debug.apk
```
