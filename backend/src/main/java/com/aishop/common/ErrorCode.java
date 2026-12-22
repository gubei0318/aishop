package com.aishop.common;

public enum ErrorCode {
    OK(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权访问该资源"),
    NOT_FOUND(404, "资源不存在"),
    RATE_LIMITED(4290, "请求过于频繁，请稍后再试"),

    USERNAME_EXISTS(1001, "用户名已存在"),
    USER_NOT_FOUND(1002, "账号不存在"),
    PASSWORD_ERROR(1003, "账号或密码错误"),
    ACCOUNT_LOCKED(1004, "连续失败过多，请 15 分钟后再试"),
    CAPTCHA_INVALID(1005, "图形验证码错误或已过期"),
    MENU_HAS_CHILDREN(1008, "存在子菜单，无法删除"),

    PRODUCT_UNAVAILABLE(2001, "商品不存在或已下架"),
    SKU_UNAVAILABLE(2002, "规格不存在或已停用"),
    STOCK_INSUFFICIENT(2003, "卡密库存不足"),
    CONSENT_REQUIRED(2004, "请先勾选同意使用手机号接收发货通知"),
    CARD_NOT_INVALIDATABLE(2005, "仅空闲卡密允许作废"),
    ORDER_STATUS_INVALID(2006, "订单状态不允许执行当前操作"),
    LOOKUP_TOKEN_INVALID(2007, "查单凭证无效或无权访问该订单"),

    TASK_UNAVAILABLE(3001, "任务未开始、已结束或名额已满"),
    TASK_DUPLICATE_SUBMIT(3002, "请勿重复提交该任务"),
    TASK_PAYOUT_NOT_ALLOWED(3003, "仅审核通过的记录可标记已返现"),

    PAY_GATEWAY_ERROR(5001, "支付通道异常"),
    INTERNAL_ERROR(5002, "系统内部错误");

    private final int code;
    private final String msg;

    ErrorCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() { return code; }
    public String getMsg() { return msg; }
}
