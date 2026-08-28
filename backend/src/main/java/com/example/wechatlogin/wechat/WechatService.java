package com.example.wechatlogin.wechat;

/**
 * 微信公众号能力统一封装。
 */
public interface WechatService {

    /**
     * 获取公众号 access_token。
     *
     * @return access_token
     */
    String getAccessToken();

    /**
     * 生成带参数公众号二维码。
     *
     * @param sceneId 登录场景值
     * @param expireSeconds 二维码有效期秒数
     * @return 二维码图片 URL
     */
    String createQrCode(String sceneId, int expireSeconds);

    /**
     * 通过公众号客服消息发送登录验证码。
     *
     * @param openid 微信 openid
     * @param code 四位数字验证码
     */
    void sendLoginCode(String openid, String code);

    /**
     * 校验微信服务器请求签名。
     *
     * @param signature 微信签名
     * @param timestamp 时间戳
     * @param nonce 随机串
     * @return 是否通过校验
     */
    boolean verifySignature(String signature, String timestamp, String nonce);

    /**
     * 解析微信 XML 消息。
     *
     * @param xml 微信 XML 消息体
     * @return 事件消息
     */
    WechatEvent parseEvent(String xml);

    /**
     * 判断当前是否启用本地模拟模式。
     *
     * @return true 表示启用模拟模式
     */
    boolean isMockMode();
}
