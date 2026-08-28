package com.example.wechatlogin.wechat;

/**
 * 微信公众号事件消息。
 *
 * @param msgType 消息类型
 * @param event 事件类型
 * @param openid 发送方 openid
 * @param eventKey 原始事件参数
 * @param sceneId 解析后的二维码场景值
 */
public record WechatEvent(String msgType, String event, String openid, String eventKey, String sceneId) {
}
