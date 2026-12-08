package org.jeecg.modules.bems.mqtt.handler;

import com.alibaba.fastjson.JSONObject;
import org.jeecg.modules.bems.mqtt.vo.HandleResult;

import java.util.Set;

/**
 * 按 cmd 分发的消息处理器。
 * <p>
 * 现场主题格式为 /{productKey}/{deviceName}/user/update，
 * 设备类型无法从主题判断，只能按报文里的 cmd 分发。
 */
public interface CmdHandler {

    /**
     * 支持的 cmd 集合，如 result、image_result
     */
    Set<String> supportCmds();

    /**
     * 处理消息
     *
     * @param topic      原始 topic
     * @param payload    原始报文
     * @param productKey 主题第 1 段
     * @param deviceName 主题第 2 段（缺省时取报文 device_name）
     * @param json       已解析的报文
     * @return 需要应答时返回 HandleResult，不需要应答返回 null
     */
    HandleResult handle(String topic, String payload,
                        String productKey, String deviceName, JSONObject json);
}
