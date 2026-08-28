package com.example.wechatlogin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wechatlogin.entity.LoginSession;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录会话数据访问接口。
 */
@Mapper
public interface LoginSessionMapper extends BaseMapper<LoginSession> {
}
