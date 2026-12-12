-- 工具真实HTTP响应来源仅由中心Producer写入，不接受Worker/API自报。
-- 原行NULL保留历史；不会据未证实的旧失败回执授予重试。
ALTER TABLE paiflow_tool_operation ADD COLUMN receipt_origin VARCHAR(191) NULL AFTER failure_kind;
