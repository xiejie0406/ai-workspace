-- 新冠标识文本兼容修复，仅供已批准的 medical-test-v1 合成开发库审查执行。
-- 执行前只读证据：xinguan 0行，phone/id_card BIGINT NULL DEFAULT NULL；未恢复历史数据。
-- 本脚本不设置确认变量、不切换数据库，不写业务记录。执行者须再次确认当前库及行数。
-- SET @medical_xinguan_identifiers_confirm = 'APPROVED_SYNTHETIC_IDENTIFIERS';
SET @medical_xinguan_identifiers_sql = IF(
 DATABASE() = 'medical-test-v1' AND @medical_xinguan_identifiers_confirm = 'APPROVED_SYNTHETIC_IDENTIFIERS'
 AND (SELECT COUNT(*) FROM `xinguan`) = 0
 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='xinguan' AND column_name IN ('phone','id_card') AND data_type='bigint' AND is_nullable='YES' AND column_default IS NULL)=2,
 'ALTER TABLE `xinguan` MODIFY COLUMN `phone` VARCHAR(32) NULL DEFAULT NULL, MODIFY COLUMN `id_card` VARCHAR(64) NULL DEFAULT NULL',
 'SELECT ''未满足原名合成开发库与显式确认护栏，未执行ALTER'' AS notice');
PREPARE medical_xinguan_identifiers_stmt FROM @medical_xinguan_identifiers_sql;
EXECUTE medical_xinguan_identifiers_stmt;
DEALLOCATE PREPARE medical_xinguan_identifiers_stmt;
-- 回退条件：若仍为空表，可回退原两列BIGINT NULL DEFAULT NULL并切换旧代码；不自动执行回退。
-- 已新增文本后只有全部为BIGINT范围内规范十进制、无前导零/空串/非数字时才可能无损回退，须另行审查。
-- 旧BIGINT先前已丢失的前导零无法通过转换恢复；不可宣称恢复原输入。
