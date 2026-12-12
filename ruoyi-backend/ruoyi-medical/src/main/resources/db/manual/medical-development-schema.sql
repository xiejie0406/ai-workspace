-- 智慧医疗：仅由源码推导的开发结构草案，不是原数据库备份，也不恢复历史数据。
-- 只供用户批准后恢复原名开发库与合成测试；本文件不创建数据库、不切库、不删表、不写业务记录。
-- 默认护栏：没有下列会话确认变量或当前数据库名不符时，每项仅SELECT提示，不执行建表。
-- 请先单独审查 medical-development-schema.metadata.json 中的类型/空值/索引歧义。
-- 审批后由操作者另行选择已有原名数据库 medical-test-v1，并在同一会话显式设置：
-- SET @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY';
-- 本文件绝不会自动设置该确认值。绑定表请另审查 medical-user-link.sql。

-- appointment ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Appointment.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `appointment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `status` INT NULL,
  `name` LONGTEXT NULL,
  `pid` BIGINT NULL,
  `image_url` LONGTEXT NULL,
  `price` LONGTEXT NULL,
  `applicable_people` LONGTEXT NULL,
  `time` DATE NULL,
  `examination_id` BIGINT NULL,
  `payment_status` LONGTEXT NULL,
  `user_id` BIGINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：appointment 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- appointment_info ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/AppointmentInfo.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `appointment_info` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `p_id` BIGINT NULL,
  `d_id` BIGINT NULL,
  `h_id` BIGINT NULL,
  `user_id` BIGINT NULL,
  `status` INT NULL,
  `type` LONGTEXT NULL,
  `money` LONGTEXT NULL,
  `name` LONGTEXT NULL,
  `number` LONGTEXT NULL,
  `time` DATE NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：appointment_info 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- article ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Article.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `article` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NULL,
  `title` LONGTEXT NULL,
  `introduce` LONGTEXT NULL,
  `tag` LONGTEXT NULL,
  `image` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：article 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- article_detail ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/ArticleDetail.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `article_detail` (
  `id` BIGINT NOT NULL,
  `title` LONGTEXT NULL,
  `author` LONGTEXT NULL,
  `posttime` DATETIME NULL,
  `content` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：article_detail 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- consultation ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Consultation.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `consultation` (
  `record_id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NULL,
  `doctor_id` BIGINT NULL,
  `consultation_date` DATE NULL,
  `consultation_img` LONGTEXT NULL,
  `consultation_content` LONGTEXT NULL,
  `response_content` LONGTEXT NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：consultation 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- dept ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Dept.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `dept` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `name` LONGTEXT NULL,
  `description` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：dept 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- dept_details ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/DeptDetails.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `dept_details` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NULL,
  `name` LONGTEXT NULL,
  `dept_id` INT NULL,
  `icon` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：dept_details 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- doctor_info ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/DoctorInfo.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `doctor_info` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `name` LONGTEXT NULL,
  `dept_id` BIGINT NULL,
  `introduction` LONGTEXT NULL,
  `dept_name` LONGTEXT NULL,
  `detail` LONGTEXT NULL,
  `image` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：doctor_info 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- doctor_schedule ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/DoctorSchedule.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `doctor_schedule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `doctor_id` BIGINT NULL,
  `department_id` BIGINT NULL,
  `schedule_start` DATETIME NULL,
  `schedule_end` DATETIME NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：doctor_schedule 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- hospitalization ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Hospitalization.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `hospitalization` (
  `ohospitalization_id` BIGINT NOT NULL AUTO_INCREMENT,
  `opatient_id` BIGINT NULL,
  `oadmission_date` DATE NULL,
  `odischarge_date` DATE NULL,
  `obed_number` BIGINT NULL,
  `odepartment_id` LONGTEXT NULL,
  `odoctor_id` LONGTEXT NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`ohospitalization_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：hospitalization 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- hpv ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/Hpv.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `hpv` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `description1` LONGTEXT NULL,
  `description2` LONGTEXT NULL,
  `name` LONGTEXT NULL,
  `price` INT NULL,
  `cid` INT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：hpv 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- hpv_category ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/HpvCategory.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `hpv_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：hpv_category 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- medical_expense ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/MedicalExpense.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `medical_expense` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `type` LONGTEXT NULL,
  `amount` DOUBLE NULL,
  `opatient_id` BIGINT NULL,
  `payment_status` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：medical_expense 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- medical_record ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/MedicalRecord.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `medical_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `opatient_id` BIGINT NULL,
  `doc_id` BIGINT NULL,
  `oconsultation_date` DATETIME NULL,
  `result` LONGTEXT NULL,
  `oprescription` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：medical_record 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- movie ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Movie.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `movie` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `name` LONGTEXT NULL,
  `keyword` LONGTEXT NULL,
  `description` LONGTEXT NULL,
  `actor` LONGTEXT NULL,
  `image` LONGTEXT NULL,
  `url` LONGTEXT NULL,
  `title` LONGTEXT NULL,
  `play_id` LONGTEXT NULL,
  `controls` TINYINT NULL,
  `playbut` TINYINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：movie 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- nucleic ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/Nucleic.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `nucleic` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` LONGTEXT NULL,
  `id_card` LONGTEXT NULL,
  `phone` LONGTEXT NULL,
  `time` DATE NULL,
  `week` LONGTEXT NULL,
  `hospital` LONGTEXT NULL,
  `address` LONGTEXT NULL,
  `price` DECIMAL(38,18) NULL,
  `type` LONGTEXT NULL,
  `cancel` INT NULL,
  `status` LONGTEXT NULL,
  `user_id` BIGINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：nucleic 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- patient ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Patient.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `patient` (
  `opatient_id` BIGINT NOT NULL AUTO_INCREMENT,
  `opatient_name` LONGTEXT NULL,
  `ogender` INT NULL,
  `odate_of_birth` DATE NULL,
  `ocontact_number` LONGTEXT NULL,
  `id` BIGINT NULL,
  `id_card` LONGTEXT NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`opatient_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：patient 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- physicalexamination ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/medical/entity/Physicalexamination.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `physicalexamination` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `is_deleted` INT NOT NULL DEFAULT 0,
  `detail` LONGTEXT NULL,
  `type` LONGTEXT NULL,
  `price` DOUBLE NULL,
  `reserved_quantity` INT NULL,
  `image_url` LONGTEXT NULL,
  `description` LONGTEXT NULL,
  `title` LONGTEXT NULL,
  `applicable_people` LONGTEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：physicalexamination 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- tb_voucher ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/Voucher.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `tb_voucher` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `sub_title` LONGTEXT NULL,
  `title` LONGTEXT NULL,
  `price` DECIMAL(38,18) NULL,
  `number` INT NULL,
  `user_id` BIGINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：tb_voucher 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- tb_voucher_order ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/VoucherOrder.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `tb_voucher_order` (
  `id` BIGINT NOT NULL,
  `user_id` BIGINT NULL,
  `voucher_id` BIGINT NULL,
  `pay_type` INT NULL,
  `status` INT NULL,
  `create_time` DATETIME NULL,
  `pay_time` DATETIME NULL,
  `use_time` DATETIME NULL,
  `refund_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：tb_voucher_order 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;

-- xinguan ← ruoyi-backend/ruoyi-medical/src/main/java/com/ruoyi/medical/legacy/uniapp/entity/Xinguan.java
SET @medical_development_ddl = IF(
  COALESCE(DATABASE() = 'medical-test-v1' AND @medical_development_schema_confirm = 'SOURCE_DERIVED_SYNTHETIC_ONLY', 0),
  'CREATE TABLE IF NOT EXISTS `xinguan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` LONGTEXT NULL,
  `phone` VARCHAR(32) NULL,
  `time` DATE NULL,
  `address` LONGTEXT NULL,
  `crowd_category` LONGTEXT NULL,
  `id_card` VARCHAR(64) NULL,
  `time_period` LONGTEXT NULL,
  `de_address` LONGTEXT NULL,
  `hospital` LONGTEXT NULL,
  `user_id` BIGINT NULL,
  `cancel` INT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci',
  'SELECT ''未获源码开发结构确认或当前数据库不符：xinguan 未执行建表'' AS medical_schema_guard_notice'
);
PREPARE medical_development_statement FROM @medical_development_ddl;
EXECUTE medical_development_statement;
DEALLOCATE PREPARE medical_development_statement;
