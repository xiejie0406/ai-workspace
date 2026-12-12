package com.ruoyi.mixun.util.string;

public class LimitedStringBuilder {
    private StringBuilder sb;
    private int maxLength;

    public LimitedStringBuilder(int maxLength) {
        this.maxLength = maxLength;
        this.sb = new StringBuilder(maxLength);
    }

    public LimitedStringBuilder append(String str) {
        if (sb.length() + str.length() <= maxLength) {
            sb.append(str);
        } else if (sb.length() < maxLength) {
            // 只追加部分字符串，以保证总长度不超过maxLength
            sb.append(str.substring(0, maxLength - sb.length()));
        }
        // 超过长度时，不抛出错误，也不做其他处理
        return this;
    }

    public LimitedStringBuilder deleteLastChar() {
        if (sb.length() > 0) { // 确保StringBuilder非空再删除
            sb.setLength(sb.length() - 1);
        }
        return this;
    }

    @Override
    public String toString() {
        return sb.toString();
    }
    // 添加其他你可能需要的方法，比如 insert, delete 等，并做类似的长度限制处理
}