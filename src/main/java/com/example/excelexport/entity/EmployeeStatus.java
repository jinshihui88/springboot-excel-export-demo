package com.example.excelexport.entity;

/** 员工在职状态：数据库存数字，导出时转成中文名称。 */
public enum EmployeeStatus {

    PENDING(0, "待入职"),
    ACTIVE(1, "在职"),
    LEFT(2, "离职");

    private final int code;
    private final String displayName;

    EmployeeStatus(int code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public static String displayNameOf(Integer code) {
        if (code == null) {
            return "未知";
        }
        for (EmployeeStatus status : values()) {
            if (status.code == code) {
                return status.displayName;
            }
        }
        return "未知";
    }

    public int getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }
}
