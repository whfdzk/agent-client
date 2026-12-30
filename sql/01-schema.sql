-- 智能客服工单：建库建表。可以反复执行，会先删掉这个库里的旧表。
CREATE DATABASE IF NOT EXISTS xunda DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE xunda;

-- ========== 账号、商品、订单 ==========
DROP TABLE IF EXISTS kf_user;
CREATE TABLE kf_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(32)  NOT NULL COMMENT '登录名',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt',
  nickname      VARCHAR(32)  NOT NULL,
  role          VARCHAR(16)  NOT NULL DEFAULT 'customer' COMMENT 'customer 顾客，agent 客服，admin 管理员',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常，0 停用',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB COMMENT='用户';

DROP TABLE IF EXISTS kf_product;
CREATE TABLE kf_product (
  id              BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name            VARCHAR(40)   NOT NULL COMMENT '例如 空气炸锅',
  model           VARCHAR(20)   NOT NULL COMMENT '型号，例如 K1',
  price           DECIMAL(10,2) NOT NULL,
  warranty_months INT           NOT NULL COMMENT '保修几个月',
  intro           VARCHAR(200)  NOT NULL DEFAULT ''
) ENGINE=InnoDB COMMENT='商品';

DROP TABLE IF EXISTS kf_order;
CREATE TABLE kf_order (
  id         BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_no   VARCHAR(24)   NOT NULL,
  user_id    BIGINT        NOT NULL,
  product_id BIGINT        NOT NULL,
  amount     DECIMAL(10,2) NOT NULL COMMENT '实付',
  status     VARCHAR(16)   NOT NULL COMMENT 'paid 待发货，shipped 运输中，signed 已签收，refunding 退款中，refunded 已退款',
  express_company VARCHAR(20) NOT NULL DEFAULT '',
  express_no VARCHAR(30)   NOT NULL DEFAULT '',
  express_step VARCHAR(100) NOT NULL DEFAULT '' COMMENT '最新的物流进展',
  paid_at    DATETIME(3)   NOT NULL,
  shipped_at DATETIME(3)   NULL,
  signed_at  DATETIME(3)   NULL,
  UNIQUE KEY uk_no (order_no),
  KEY idx_user (user_id, id)
) ENGINE=InnoDB COMMENT='订单';

DROP TABLE IF EXISTS kf_refund;
CREATE TABLE kf_refund (
  id         BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_id   BIGINT        NOT NULL,
  user_id    BIGINT        NOT NULL,
  amount     DECIMAL(10,2) NOT NULL,
  reason     VARCHAR(200)  NOT NULL,
  status     VARCHAR(16)   NOT NULL DEFAULT 'pending' COMMENT 'pending 等客服处理，approved 同意，rejected 拒绝',
  ticket_id  BIGINT        NULL,
  open_order BIGINT        NULL COMMENT '还没被拒绝时等于 order_id，被拒绝就清空。靠唯一索引保证一个订单不会退两次',
  handled_by BIGINT        NULL,
  handle_note VARCHAR(200) NOT NULL DEFAULT '',
  created_at DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  handled_at DATETIME(3)   NULL,
  UNIQUE KEY uk_open (open_order)
) ENGINE=InnoDB COMMENT='退款申请。AI 只能帮忙填，提交要顾客点，同意要客服点';

-- ========== 对话 ==========
DROP TABLE IF EXISTS kf_conversation;
CREATE TABLE kf_conversation (
  id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  customer_id  BIGINT       NOT NULL,
  status       VARCHAR(16)  NOT NULL DEFAULT 'ai' COMMENT 'ai AI 在答，waiting 等客服接，human 客服在答，closed 结束了',
  agent_id     BIGINT       NULL COMMENT '接手的客服',
  ticket_id    BIGINT       NULL COMMENT '转人工时建的工单',
  title        VARCHAR(60)  NOT NULL DEFAULT '' COMMENT '第一句话',
  last_text    VARCHAR(100) NOT NULL DEFAULT '',
  rating       TINYINT      NULL COMMENT '结束后顾客打的分，1 到 5',
  created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  last_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  closed_at    DATETIME(3)  NULL,
  KEY idx_customer (customer_id, id),
  KEY idx_status (status, last_at)
) ENGINE=InnoDB COMMENT='一次咨询';

DROP TABLE IF EXISTS kf_message;
CREATE TABLE kf_message (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  conv_id    BIGINT      NOT NULL,
  sender     VARCHAR(16) NOT NULL COMMENT 'customer 顾客，ai，agent 客服，system 系统提示',
  sender_id  BIGINT      NULL,
  type       VARCHAR(16) NOT NULL DEFAULT 'text' COMMENT 'text 文字，orders 订单卡片，refund 退款申请单',
  content    TEXT        NOT NULL COMMENT 'JSON',
  question_id BIGINT     NULL COMMENT 'AI 的回答对应顾客的哪一句',
  feedback   TINYINT     NOT NULL DEFAULT 0 COMMENT '1 有用，-1 没用',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_conv (conv_id, id),
  KEY idx_feedback (feedback, id)
) ENGINE=InnoDB COMMENT='对话里的一句';

-- ========== 工单 ==========
DROP TABLE IF EXISTS kf_ticket;
CREATE TABLE kf_ticket (
  id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  conv_id     BIGINT       NULL,
  customer_id BIGINT       NOT NULL,
  agent_id    BIGINT       NULL,
  title       VARCHAR(80)  NOT NULL,
  category    VARCHAR(16)  NOT NULL DEFAULT '咨询' COMMENT '咨询、售后、退款、安全、投诉',
  risk        VARCHAR(8)   NOT NULL DEFAULT 'low' COMMENT 'high 高，mid 中，low 低',
  reason      VARCHAR(100) NOT NULL DEFAULT '' COMMENT '为什么转人工',
  handoff     TEXT         NULL COMMENT '带给客服的前情，JSON',
  status      VARCHAR(16)  NOT NULL DEFAULT 'open' COMMENT 'open 没人接，doing 处理中，done 已解决',
  resolution  VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '怎么解决的，结单时客服写',
  due_at      DATETIME(3)  NOT NULL COMMENT '最晚什么时候处理完，风险越高越早',
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  taken_at    DATETIME(3)  NULL,
  done_at     DATETIME(3)  NULL,
  KEY idx_status (status, risk, due_at),
  KEY idx_customer (customer_id, id),
  KEY idx_agent (agent_id, status)
) ENGINE=InnoDB COMMENT='工单';

DROP TABLE IF EXISTS kf_ticket_log;
CREATE TABLE kf_ticket_log (
  id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  ticket_id  BIGINT       NOT NULL,
  actor      VARCHAR(32)  NOT NULL COMMENT '谁做的，名字',
  text       VARCHAR(200) NOT NULL,
  created_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_ticket (ticket_id, id)
) ENGINE=InnoDB COMMENT='工单进度，顾客也看得到';

-- ========== 知识库 ==========
DROP TABLE IF EXISTS kf_doc;
CREATE TABLE kf_doc (
  id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  title       VARCHAR(80)  NOT NULL,
  category    VARCHAR(16)  NOT NULL COMMENT '商品使用、故障排查、售后政策、物流发货、活动优惠、其他',
  product_id  BIGINT       NULL COMMENT '讲的是哪个商品，通用的为空',
  content     TEXT         NOT NULL COMMENT '小节标题用 ## 开头',
  status      VARCHAR(16)  NOT NULL DEFAULT 'published' COMMENT 'draft 等审核，published 在用，obsolete 作废，rejected 没通过',
  source      VARCHAR(16)  NOT NULL DEFAULT 'manual' COMMENT 'manual 人写的，ticket 从工单来的',
  ticket_id   BIGINT       NULL,
  replaced_by BIGINT       NULL COMMENT '被哪一篇替掉了',
  reviewer_id BIGINT       NULL,
  hits        BIGINT       NOT NULL DEFAULT 0 COMMENT '被引用过多少次',
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_status (status, id)
) ENGINE=InnoDB COMMENT='知识库文章';

DROP TABLE IF EXISTS kf_chunk;
CREATE TABLE kf_chunk (
  id      BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  doc_id  BIGINT       NOT NULL,
  seq     INT          NOT NULL COMMENT '第几块',
  section VARCHAR(80)  NOT NULL DEFAULT '' COMMENT '在哪个小节下面',
  text    TEXT         NOT NULL,
  model   VARCHAR(40)  NOT NULL COMMENT '向量是哪个模型算的，换了模型要全部重算',
  vector  MEDIUMBLOB   NOT NULL COMMENT '一串小数，每个 4 字节',
  UNIQUE KEY uk_doc (doc_id, seq)
) ENGINE=InnoDB COMMENT='文章切成的块，只有在用的文章才有';

-- ========== 规则、用量、评测 ==========
DROP TABLE IF EXISTS kf_risk_rule;
CREATE TABLE kf_risk_rule (
  id       BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name     VARCHAR(30)  NOT NULL,
  category VARCHAR(16)  NOT NULL COMMENT '建工单时归到哪一类',
  level    VARCHAR(8)   NOT NULL COMMENT 'high 马上转，不让 AI 答；mid 先答，再提醒可以转人工',
  words    VARCHAR(500) NOT NULL COMMENT '逗号隔开。一组里用加号连着的要同时出现，例如 冒+烟',
  enabled  TINYINT      NOT NULL DEFAULT 1,
  hits     BIGINT       NOT NULL DEFAULT 0
) ENGINE=InnoDB COMMENT='转人工规则';

DROP TABLE IF EXISTS kf_setting;
CREATE TABLE kf_setting (
  name  VARCHAR(40)  NOT NULL PRIMARY KEY,
  value VARCHAR(100) NOT NULL,
  note  VARCHAR(100) NOT NULL DEFAULT ''
) ENGINE=InnoDB COMMENT='能在管理端改的数';

DROP TABLE IF EXISTS kf_usage;
CREATE TABLE kf_usage (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT      NOT NULL,
  conv_id    BIGINT      NULL,
  purpose    VARCHAR(16) NOT NULL COMMENT 'answer 回答顾客，suggest 建议回复，draft 知识草稿，summary 前情',
  model      VARCHAR(60) NOT NULL,
  tier       VARCHAR(8)  NOT NULL COMMENT 'main 主力模型，cheap 便宜的，cache 没调模型',
  prompt_tokens     INT  NOT NULL DEFAULT 0,
  completion_tokens INT  NOT NULL DEFAULT 0,
  saved_tokens      INT  NOT NULL DEFAULT 0 COMMENT '命中缓存省下的',
  cost       BIGINT      NOT NULL DEFAULT 0 COMMENT '花了多少，单位是百万分之一元',
  estimated  TINYINT     NOT NULL DEFAULT 0 COMMENT '1 表示 token 是本地估的，不是模型返回的',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_time (created_at),
  KEY idx_user (user_id, created_at)
) ENGINE=InnoDB COMMENT='每调一次模型记一行';

DROP TABLE IF EXISTS kf_eval_case;
CREATE TABLE kf_eval_case (
  id       INT          NOT NULL PRIMARY KEY,
  set_name VARCHAR(8)   NOT NULL COMMENT 'dev 调参数用，test 正式测用，两份不能混',
  kind     VARCHAR(8)   NOT NULL COMMENT 'answer 知识库里有，risk 必须转人工，unknown 知识库里没有，也该转',
  question VARCHAR(200) NOT NULL,
  doc_id   BIGINT       NULL COMMENT '正确的出处',
  section  VARCHAR(80)  NOT NULL DEFAULT ''
) ENGINE=InnoDB COMMENT='评测题';
