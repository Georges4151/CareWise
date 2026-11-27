-- =============================================================
-- 《基于 SpringBoot 的居家养老智能咨询客服系统》数据库脚本
-- 库名：eldercare    字符集：utf8mb4    存储引擎：InnoDB
-- 说明：脚本可重复执行（CREATE TABLE IF NOT EXISTS / INSERT IGNORE）
-- =============================================================

CREATE DATABASE IF NOT EXISTS eldercare DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE eldercare;

-- -------------------------------------------------------------
-- 4.3.1 账号与权限
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS sys_user (
  id              bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  username        varchar(50)     NOT NULL                COMMENT '登录名（老人用手机号，客服用工号）',
  password        varchar(100)    NOT NULL                COMMENT '密码（BCrypt 密文）',
  real_name       varchar(50)     DEFAULT NULL            COMMENT '姓名',
  phone           varchar(20)     DEFAULT NULL            COMMENT '手机号（展示时脱敏）',
  avatar          varchar(255)    DEFAULT NULL            COMMENT '头像地址',
  role_code       varchar(20)     NOT NULL                COMMENT '角色编码 ELDERLY 老人用户 / AGENT 客服 / ADMIN 管理员',
  status          tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1正常',
  last_login_time datetime        DEFAULT NULL            COMMENT '最后登录时间',
  create_time     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted         tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_phone (phone),
  KEY idx_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS sys_role (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  role_code   varchar(20)     NOT NULL                COMMENT '角色编码 ELDERLY / AGENT / ADMIN',
  role_name   varchar(50)     NOT NULL                COMMENT '角色名称',
  remark      varchar(255)    DEFAULT NULL            COMMENT '备注',
  status      tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1正常',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色表';

CREATE TABLE IF NOT EXISTS sys_menu (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  parent_id   bigint unsigned NOT NULL DEFAULT 0      COMMENT '父菜单ID，0 为顶级',
  menu_name   varchar(50)     NOT NULL                COMMENT '菜单名称',
  menu_code   varchar(100)    NOT NULL                COMMENT '菜单编码，同时作为接口权限标识，如 policy:publish',
  path        varchar(255)    DEFAULT NULL            COMMENT '前端路由路径',
  icon        varchar(100)    DEFAULT NULL            COMMENT '菜单图标',
  sort        int             NOT NULL DEFAULT 0      COMMENT '排序值，越小越靠前',
  status      tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1正常',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_menu_code (menu_code),
  KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='菜单（权限）表';

CREATE TABLE IF NOT EXISTS sys_role_menu (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  role_id     bigint unsigned NOT NULL                COMMENT '角色ID，关联 sys_role.id',
  menu_code   varchar(100)    NOT NULL                COMMENT '菜单编码，关联 sys_menu.menu_code',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_menu (role_id, menu_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色菜单关联表';

-- -------------------------------------------------------------
-- 4.3.2 老人档案与画像
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS elderly_profile (
  id               bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id          bigint unsigned NOT NULL                COMMENT '关联用户ID sys_user.id',
  age              int             DEFAULT NULL            COMMENT '年龄（冗余，便于查询）',
  birth_date       date            DEFAULT NULL            COMMENT '出生日期（用于自动计算年龄）',
  gender           tinyint         NOT NULL DEFAULT 0      COMMENT '性别 0未知 1男 2女',
  province         varchar(50)     DEFAULT NULL            COMMENT '省，用于政策匹配',
  city             varchar(50)     DEFAULT NULL            COMMENT '市，用于政策匹配',
  district         varchar(50)     DEFAULT NULL            COMMENT '区县',
  address          varchar(255)    DEFAULT NULL            COMMENT '详细地址',
  care_type        tinyint         DEFAULT NULL            COMMENT '居住照护类型 1独居 2与配偶 3与子女 4机构',
  emergency_contact varchar(50)    DEFAULT NULL            COMMENT '紧急联系人',
  emergency_phone  varchar(20)     DEFAULT NULL            COMMENT '紧急联系电话',
  profile_summary  varchar(500)    DEFAULT NULL            COMMENT '画像摘要（AI 生成，供问答快速使用）',
  create_time      datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time      datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted          tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_id (user_id),
  KEY idx_region (province, city, district)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='老人档案表';

CREATE TABLE IF NOT EXISTS health_record (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  elderly_id  bigint unsigned NOT NULL                COMMENT '关联老人档案ID elderly_profile.id',
  record_type tinyint         NOT NULL DEFAULT 1      COMMENT '记录类型 1体检 2就诊 3自测',
  record_date date            DEFAULT NULL            COMMENT '记录日期',
  hospital    varchar(100)    DEFAULT NULL            COMMENT '机构名称',
  summary     varchar(500)    DEFAULT NULL            COMMENT '结果摘要',
  report_url  varchar(255)    DEFAULT NULL            COMMENT '报告图片/PDF 地址',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_elderly_date (elderly_id, record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='体检/就诊记录表';

CREATE TABLE IF NOT EXISTS medication_record (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  elderly_id  bigint unsigned NOT NULL                COMMENT '关联老人档案ID elderly_profile.id',
  drug_name   varchar(100)    NOT NULL                COMMENT '药品名称',
  dosage      varchar(50)     DEFAULT NULL            COMMENT '用量',
  frequency   varchar(50)     DEFAULT NULL            COMMENT '频次（如每日两次）',
  start_date  date            DEFAULT NULL            COMMENT '开始日期',
  end_date    date            DEFAULT NULL            COMMENT '结束日期',
  remark      varchar(255)    DEFAULT NULL            COMMENT '备注',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_elderly_id (elderly_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用药记录表';

CREATE TABLE IF NOT EXISTS elderly_tag (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  elderly_id  bigint unsigned NOT NULL                COMMENT '关联老人档案ID elderly_profile.id',
  tag_type    tinyint         NOT NULL                COMMENT '标签类型 1慢病 2过敏 3忌口 4口味偏好 5营养需求 6其他',
  tag_value   varchar(50)     NOT NULL                COMMENT '标签值，如 高血压、花生',
  source      tinyint         NOT NULL DEFAULT 1      COMMENT '来源 1档案自动抽取 2用户手动 3管理员维护',
  confirmed   tinyint         NOT NULL DEFAULT 0      COMMENT '用户是否已确认 0否 1是',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_elderly_tag (elderly_id, tag_type, tag_value),
  KEY idx_elderly_type (elderly_id, tag_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='画像标签表';

CREATE TABLE IF NOT EXISTS diet_recipe (
  id            bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  name          varchar(100)    NOT NULL                COMMENT '菜名',
  meal_type     tinyint         NOT NULL DEFAULT 1      COMMENT '餐次 1早餐 2午餐 3晚餐 4加餐',
  ingredients   varchar(500)    DEFAULT NULL            COMMENT '食材',
  taboo         varchar(255)    DEFAULT NULL            COMMENT '禁忌人群/食材',
  nutrition     varchar(500)    DEFAULT NULL            COMMENT '营养说明',
  suitable_tags varchar(255)    DEFAULT NULL            COMMENT '适用标签，逗号分隔，如 高血压,低盐',
  image_url     varchar(255)    DEFAULT NULL            COMMENT '图片地址',
  status        tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0下架 1上架',
  create_time   datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time   datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted       tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_meal_type (meal_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='菜谱表';

-- -------------------------------------------------------------
-- 4.3.3 政策资讯
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS policy_category (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  parent_id   bigint unsigned NOT NULL DEFAULT 0      COMMENT '父分类ID，0 为顶级',
  name        varchar(50)     NOT NULL                COMMENT '分类名称',
  sort        int             NOT NULL DEFAULT 0      COMMENT '排序值，越小越靠前',
  status      tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1正常',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策分类表';

CREATE TABLE IF NOT EXISTS policy_info (
  id             bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  title          varchar(200)    NOT NULL                COMMENT '标题',
  category_id    bigint unsigned NOT NULL                COMMENT '分类ID，关联 policy_category.id',
  province       varchar(50)     DEFAULT NULL            COMMENT '适用省，空表示全国',
  city           varchar(50)     DEFAULT NULL            COMMENT '适用市，空表示全省/全国',
  publish_org    varchar(100)    DEFAULT NULL            COMMENT '发布单位',
  publish_date   date            DEFAULT NULL            COMMENT '发布日期',
  effective_date date            DEFAULT NULL            COMMENT '生效日期',
  summary        varchar(500)    DEFAULT NULL            COMMENT '摘要',
  content        longtext                                COMMENT '官方原文',
  interpret      longtext                                COMMENT '口语化解读（审核后发布）',
  source_url     varchar(500)    DEFAULT NULL            COMMENT '原文链接',
  source_type    tinyint         NOT NULL DEFAULT 1      COMMENT '来源类型 1人工录入 2爬虫抓取',
  status         tinyint         NOT NULL DEFAULT 0      COMMENT '状态 0草稿 1待审核 2已发布 3已下架',
  view_count     int             NOT NULL DEFAULT 0      COMMENT '浏览量',
  audit_by       bigint unsigned DEFAULT NULL            COMMENT '审核人ID，关联 sys_user.id',
  audit_time     datetime        DEFAULT NULL            COMMENT '审核时间',
  create_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_status_cate (status, category_id),
  KEY idx_publish_date (publish_date),
  KEY idx_title (title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策信息表';

CREATE TABLE IF NOT EXISTS policy_draft (
  id                 bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id            bigint unsigned DEFAULT NULL            COMMENT '抓取任务ID，关联 crawl_task.id',
  raw_title          varchar(500)    DEFAULT NULL            COMMENT '抓取到的原始标题',
  raw_content        longtext                                COMMENT '抓取到的原始正文',
  raw_url            varchar(500)    DEFAULT NULL            COMMENT '原始链接',
  suggested_category varchar(100)    DEFAULT NULL            COMMENT 'AI 建议分类名称',
  ai_summary         varchar(500)    DEFAULT NULL            COMMENT 'AI 生成的摘要',
  fetch_time         datetime        DEFAULT NULL            COMMENT '抓取时间',
  handle_status      tinyint         NOT NULL DEFAULT 0      COMMENT '处理状态 0未处理 1已入库 2已忽略',
  handle_by          bigint unsigned DEFAULT NULL            COMMENT '处理人ID，关联 sys_user.id',
  policy_id          bigint unsigned DEFAULT NULL            COMMENT '入库后生成的政策ID，关联 policy_info.id',
  create_time        datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_task_id (task_id),
  KEY idx_handle_status (handle_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策抓取草稿表';

CREATE TABLE IF NOT EXISTS policy_favorite (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id     bigint unsigned NOT NULL                COMMENT '用户ID，关联 sys_user.id',
  policy_id   bigint unsigned NOT NULL                COMMENT '政策ID，关联 policy_info.id',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_policy (user_id, policy_id),
  KEY idx_policy_id (policy_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策收藏表';

CREATE TABLE IF NOT EXISTS policy_read_log (
  id             bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id        bigint unsigned NOT NULL                COMMENT '用户ID，关联 sys_user.id',
  policy_id      bigint unsigned NOT NULL                COMMENT '政策ID，关联 policy_info.id',
  read_count     int             NOT NULL DEFAULT 1      COMMENT '累计浏览次数',
  last_read_time datetime        DEFAULT NULL            COMMENT '最后浏览时间',
  create_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_user_policy (user_id, policy_id),
  KEY idx_policy_id (policy_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策浏览记录表';

CREATE TABLE IF NOT EXISTS crawl_task (
  id              bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_name       varchar(100)    NOT NULL                COMMENT '任务名称',
  target_url      varchar(500)    NOT NULL                COMMENT '目标站点列表页地址',
  list_selector   varchar(255)    DEFAULT NULL            COMMENT '列表页 CSS 选择器',
  detail_selector varchar(255)    DEFAULT NULL            COMMENT '详情页 CSS 选择器',
  cron_expr       varchar(50)     DEFAULT NULL            COMMENT '定时表达式（cron）',
  status          tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1启用',
  last_run_time   datetime        DEFAULT NULL            COMMENT '最后执行时间',
  last_result     varchar(500)    DEFAULT NULL            COMMENT '最后执行结果说明',
  create_time     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策抓取任务表';

CREATE TABLE IF NOT EXISTS crawl_log (
  id            bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id       bigint unsigned NOT NULL                COMMENT '抓取任务ID，关联 crawl_task.id',
  run_time      datetime        DEFAULT NULL            COMMENT '执行时间',
  success_count int             NOT NULL DEFAULT 0      COMMENT '成功条数',
  fail_count    int             NOT NULL DEFAULT 0      COMMENT '失败条数',
  error_msg     varchar(500)    DEFAULT NULL            COMMENT '错误信息',
  create_time   datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_task_time (task_id, run_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='政策抓取日志表';

-- -------------------------------------------------------------
-- 4.3.4 知识库
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS knowledge_category (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  parent_id   bigint unsigned NOT NULL DEFAULT 0      COMMENT '父分类ID，0 为顶级',
  name        varchar(50)     NOT NULL                COMMENT '分类名称',
  sort        int             NOT NULL DEFAULT 0      COMMENT '排序值，越小越靠前',
  status      tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1正常',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识分类表';

CREATE TABLE IF NOT EXISTS qa_knowledge (
  id                bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  category_id       bigint unsigned NOT NULL                COMMENT '分类ID，关联 knowledge_category.id',
  question          varchar(255)    NOT NULL                COMMENT '标准问题',
  similar_questions varchar(1000)   DEFAULT NULL            COMMENT '相似问法，换行分隔',
  answer            text                                    COMMENT '标准答案',
  keywords          varchar(255)    DEFAULT NULL            COMMENT '关键词，逗号分隔',
  ref_policy_id     bigint unsigned DEFAULT NULL            COMMENT '关联政策ID，可为空',
  source_type       tinyint         NOT NULL DEFAULT 1      COMMENT '来源类型 1人工录入 2政策抽取 3问法挖掘',
  status            tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0禁用 1启用',
  audit_status      tinyint         NOT NULL DEFAULT 0      COMMENT '审核状态 0待审核 1已通过 2已驳回',
  hit_count         int             NOT NULL DEFAULT 0      COMMENT '命中次数',
  vec_status        tinyint         NOT NULL DEFAULT 0      COMMENT '向量入库状态 0未入库 1已入库 2失败',
  create_time       datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time       datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted           tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_category_status (category_id, status),
  KEY idx_hit_count (hit_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识条目表';

CREATE TABLE IF NOT EXISTS qa_unknown (
  id             bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  session_id     bigint unsigned DEFAULT NULL            COMMENT '会话ID，关联 chat_session.id',
  question       varchar(500)    NOT NULL                COMMENT '未命中的用户问题',
  ask_count      int             NOT NULL DEFAULT 1      COMMENT '被提问次数',
  last_ask_time  datetime        DEFAULT NULL            COMMENT '最后提问时间',
  handle_status  tinyint         NOT NULL DEFAULT 0      COMMENT '处理状态 0待处理 1已转知识 2已忽略',
  handle_by      bigint unsigned DEFAULT NULL            COMMENT '处理人ID，关联 sys_user.id',
  knowledge_id   bigint unsigned DEFAULT NULL            COMMENT '转成的知识条目ID，关联 qa_knowledge.id',
  create_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_session_id (session_id),
  KEY idx_handle_status (handle_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='未命中问题表';

CREATE TABLE IF NOT EXISTS quick_reply (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  owner_id    bigint unsigned NOT NULL DEFAULT 0      COMMENT '归属客服ID，0 表示公共话术',
  title       varchar(100)    NOT NULL                COMMENT '话术标题',
  content     text                                    COMMENT '话术内容',
  category    varchar(50)     DEFAULT NULL            COMMENT '话术分类',
  use_count   int             NOT NULL DEFAULT 0      COMMENT '使用次数',
  sort        int             NOT NULL DEFAULT 0      COMMENT '排序值，越小越靠前',
  status      tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0停用 1正常',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  KEY idx_owner_id (owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='快捷话术表';

-- -------------------------------------------------------------
-- 4.3.5 会话与客服
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS chat_session (
  id              bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  session_no      varchar(32)     NOT NULL                COMMENT '会话编号（唯一）',
  user_id         bigint unsigned NOT NULL                COMMENT '老人用户ID，关联 sys_user.id',
  session_type    tinyint         NOT NULL DEFAULT 1      COMMENT '会话类型 1AI 会话 2人工会话',
  agent_id        bigint unsigned DEFAULT NULL            COMMENT '客服ID，AI 会话为空',
  status          tinyint         NOT NULL DEFAULT 0      COMMENT '状态 0排队中 1AI 进行中 2人工进行中 3已结束 4超时关闭',
  source          varchar(30)     DEFAULT NULL            COMMENT '入口 首页问答/政策页/人工入口',
  transfer_reason varchar(255)    DEFAULT NULL            COMMENT '转人工原因',
  ai_summary      varchar(500)    DEFAULT NULL            COMMENT 'AI 阶段摘要，供客服接手时查看',
  start_time      datetime        DEFAULT NULL            COMMENT '开始时间',
  end_time        datetime        DEFAULT NULL            COMMENT '结束时间',
  rating          tinyint         DEFAULT NULL            COMMENT '评分 1-5，冗余便于统计',
  create_time     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted         tinyint         NOT NULL DEFAULT 0      COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_session_no (session_no),
  KEY idx_user (user_id),
  KEY idx_agent_status (agent_id, status),
  KEY idx_status_start (status, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会话表';

CREATE TABLE IF NOT EXISTS chat_message (
  id                bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  session_id        bigint unsigned NOT NULL                COMMENT '会话ID，关联 chat_session.id',
  sender_type       tinyint         NOT NULL                COMMENT '发送者类型 1用户 2AI 3客服 4系统',
  sender_id         bigint unsigned DEFAULT NULL            COMMENT '发送者ID',
  content_type      tinyint         NOT NULL DEFAULT 1      COMMENT '内容类型 1文本 2图片 3菜谱卡片 4政策卡片',
  content           text                                    COMMENT '内容或图片地址',
  ref_knowledge_ids varchar(255)    DEFAULT NULL            COMMENT '引用的知识条目ID，逗号分隔',
  ref_policy_ids    varchar(255)    DEFAULT NULL            COMMENT '引用的政策ID，逗号分隔',
  confidence        decimal(4,3)    DEFAULT NULL            COMMENT 'AI 置信度（0.000-1.000）',
  read_flag         tinyint         NOT NULL DEFAULT 0      COMMENT '对方是否已读 0未读 1已读',
  create_time       datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (id),
  KEY idx_session_time (session_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会话消息表';

CREATE TABLE IF NOT EXISTS cs_agent_status (
  id             bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  agent_id       bigint unsigned NOT NULL                COMMENT '客服ID，关联 sys_user.id',
  online_status  tinyint         NOT NULL DEFAULT 0      COMMENT '在线状态 0离线 1在线 2忙碌',
  current_count  int             NOT NULL DEFAULT 0      COMMENT '当前接待会话数',
  max_count      int             NOT NULL DEFAULT 5      COMMENT '最大并发会话数',
  last_heartbeat datetime        DEFAULT NULL            COMMENT '最后心跳时间',
  create_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_agent_id (agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='客服坐席状态表';

CREATE TABLE IF NOT EXISTS service_evaluation (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  session_id  bigint unsigned NOT NULL                COMMENT '会话ID，关联 chat_session.id',
  user_id     bigint unsigned NOT NULL                COMMENT '评价用户ID',
  agent_id    bigint unsigned DEFAULT NULL            COMMENT '被评价客服ID，AI 会话为空',
  score       tinyint         NOT NULL                COMMENT '评分 1-5',
  comment     varchar(500)    DEFAULT NULL            COMMENT '评价内容',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_session (session_id),
  KEY idx_agent_id (agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='服务评价表';

CREATE TABLE IF NOT EXISTS notice (
  id           bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  title        varchar(200)    NOT NULL                COMMENT '公告标题',
  content      text                                    COMMENT '公告内容',
  notice_type  tinyint         NOT NULL DEFAULT 3      COMMENT '公告类型 1政策更新 2客服回复 3系统公告',
  target_role  varchar(20)     DEFAULT NULL            COMMENT '目标角色 ELDERLY / AGENT / ADMIN，空表示全部',
  publish_time datetime        DEFAULT NULL            COMMENT '发布时间',
  expire_time  datetime        DEFAULT NULL            COMMENT '过期时间',
  status       tinyint         NOT NULL DEFAULT 1      COMMENT '状态 0草稿 1已发布 2已下线',
  create_time  datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_target_status (target_role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公告表';

CREATE TABLE IF NOT EXISTS notice_read (
  id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  notice_id   bigint unsigned NOT NULL                COMMENT '公告ID，关联 notice.id',
  user_id     bigint unsigned NOT NULL                COMMENT '用户ID，关联 sys_user.id',
  read_time   datetime        DEFAULT NULL            COMMENT '阅读时间',
  create_time datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_notice_user (notice_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公告已读表';

-- -------------------------------------------------------------
-- 4.3.6 系统
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS sys_config (
  id           bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  config_key   varchar(100)    NOT NULL                COMMENT '配置键，如 ai.model',
  config_value varchar(500)    DEFAULT NULL            COMMENT '配置值',
  value_type   varchar(20)     NOT NULL DEFAULT 'string' COMMENT '值类型 string/number/decimal/boolean',
  remark       varchar(255)    DEFAULT NULL            COMMENT '配置说明',
  create_time  datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time  datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统参数表';

CREATE TABLE IF NOT EXISTS operation_log (
  id           bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id      bigint unsigned DEFAULT NULL            COMMENT '操作人ID',
  role_code    varchar(20)     DEFAULT NULL            COMMENT '操作人角色编码',
  module       varchar(50)     DEFAULT NULL            COMMENT '业务模块',
  action       varchar(50)     DEFAULT NULL            COMMENT '操作动作',
  request_uri  varchar(255)    DEFAULT NULL            COMMENT '请求地址',
  ip           varchar(50)     DEFAULT NULL            COMMENT '客户端 IP',
  cost_ms      int             DEFAULT NULL            COMMENT '耗时（毫秒）',
  result_code  int             DEFAULT NULL            COMMENT '结果码，0 表示成功',
  create_time  datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_user_time (user_id, create_time),
  KEY idx_module_time (module, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志表';

CREATE TABLE IF NOT EXISTS stats_daily (
  id             bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  stat_date      date            NOT NULL                COMMENT '统计日期',
  qa_count       int             NOT NULL DEFAULT 0      COMMENT '问答总量',
  ai_count       int             NOT NULL DEFAULT 0      COMMENT 'AI 回答量',
  human_count    int             NOT NULL DEFAULT 0      COMMENT '人工接待量',
  transfer_count int             NOT NULL DEFAULT 0      COMMENT '转人工次数',
  hit_rate       decimal(4,3)    NOT NULL DEFAULT 0.000  COMMENT '知识命中率',
  avg_rating     decimal(3,2)    NOT NULL DEFAULT 0.00   COMMENT '平均评分',
  create_time    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='每日统计表';

-- -------------------------------------------------------------
-- 基础初始化数据
-- -------------------------------------------------------------

-- 角色初始化
INSERT IGNORE INTO sys_role (role_code, role_name, remark, status) VALUES
('ELDERLY', '老人用户', '老人端主要使用者，可自行注册或由子女/社区代注册', 1),
('AGENT',   '客服',     '养老机构或社区坐席人员，由管理员开通账号', 1),
('ADMIN',   '管理员',   '政策、知识库、账号、系统参数维护', 1);

-- 系统参数初始化（对应开发文档 12.1 关键配置项）
INSERT IGNORE INTO sys_config (config_key, config_value, value_type, remark) VALUES
('ai.provider',              'local',                       'string',  '模型提供方 local/vendor'),
('ai.base_url',              'http://127.0.0.1:11434/v1',    'string',  '对话模型兼容接口地址'),
('ai.api_key',               'ollama',                      'string',  '对话模型访问密钥，本地 Ollama 可为任意非空值'),
('ai.model',                 'qwen2.5:3b',                  'string',  '当前使用的对话模型'),
('ai.timeout_ms',            '60000',                       'number',  '单次调用超时（毫秒）'),
('ai.temperature',           '0.3',                         'decimal', '对话温度'),
('ai.embedding_provider',    'local',                       'string',  '向量模型提供方 local/vendor'),
('ai.embedding_base_url',    'http://127.0.0.1:11434/v1',    'string',  '向量模型兼容接口地址'),
('ai.embedding_api_key',     'ollama',                      'string',  '向量模型访问密钥'),
('ai.embedding_model',       'bge-m3',                      'string',  '向量模型名称'),
('ai.vector_enabled',        'true',                        'boolean', '是否启用向量检索'),
('ai.chroma_url',            'http://127.0.0.1:8000',       'string',  'ChromaDB 服务地址'),
('ai.chroma_collection',     'qa_knowledge',                'string',  'ChromaDB 集合名称'),
('ai.similarity_threshold',  '0.45',                        'decimal', '向量余弦相似度下限'),
('ai.top_k',                 '5',                           'number',  '送入 Prompt 的片段数'),
('chat.history_rounds',      '10',                         'number',  '问答上下文轮数'),
('agent.max_session',        '5',                          'number',  '单客服最大并发会话数'),
('chat.queue_timeout_min',   '5',                          'number',  '排队超时时间（分钟）'),
('chat.idle_close_min',      '30',                         'number',  '人工会话空闲关闭时间（分钟）'),
('redis.db.cache',           '0',                          'number',  '缓存库编号'),
('redis.db.state',           '1',                          'number',  '登录态、队列、限流等状态库编号'),
('cache.policy.ttl_seconds', '3600',                       'number',  '政策详情缓存时长（秒）'),
('cache.profile.ttl_seconds','1800',                       'number',  '画像缓存时长（秒）'),
('limit.ask.per_minute',     '10',                         'number',  '单用户每分钟问答次数上限'),
('agent.heartbeat_seconds',  '30',                         'number',  '客服每隔多少秒上报一次在线状态，超过 3 倍时间未上报自动置为离线');

-- 管理员账号初始化（默认密码 123456，BCrypt 密文）
INSERT IGNORE INTO sys_user (username, password, real_name, phone, role_code, status) VALUES
('admin', '$2b$10$p1FeflZZAZsXrv7of73bwOxSYyDOqz.zsrVZ7h8Gi.iYpVsdgCPtS', '系统管理员', '13800000000', 'ADMIN', 1);

-- -------------------------------------------------------------
-- 常用问题收藏
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS chat_favorite_question (
  id bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id bigint unsigned NOT NULL COMMENT '用户ID，关联 sys_user.id',
  session_id bigint unsigned DEFAULT NULL COMMENT '来源会话ID，关联 chat_session.id',
  question varchar(500) NOT NULL COMMENT '收藏的问题',
  answer text COMMENT '收藏时的回答摘要',
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_question (user_id, question(191)),
  KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='常用问题收藏表';

-- -------------------------------------------------------------
-- AI 回答反馈
-- -------------------------------------------------------------

CREATE TABLE IF NOT EXISTS ai_feedback (
  id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  message_id  bigint       NOT NULL                COMMENT 'AI 消息 ID，关联 chat_message.id',
  user_id     bigint       NOT NULL                COMMENT '反馈用户 ID，关联 sys_user.id',
  rating      tinyint      NOT NULL                COMMENT '1 有用，-1 没用',
  reason      varchar(32)  DEFAULT NULL            COMMENT '原因：irrelevant/outdated/confusing/medical/other',
  remark      varchar(200) DEFAULT NULL            COMMENT '补充说明',
  created_at  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_message_user (message_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 回答反馈';
