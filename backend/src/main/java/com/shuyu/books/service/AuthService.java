package com.shuyu.books.service;

import com.shuyu.books.dto.LoginDTO;
import com.shuyu.books.dto.RegisterDTO;
import com.shuyu.books.vo.UserVO;

/**
 * 用户认证业务层接口（Service 接口层：先定义功能规范，再由 Impl 类实现）。
 */
public interface AuthService {

    /**
     * 普通读者注册账号。
     *
     * @param registerDTO 注册请求对象（包含前端传来的用户名、明文密码、昵称）
     * @return UserVO 返回给前端的用户信息（不含密码，默认角色为 USER）
     */
    UserVO register(RegisterDTO registerDTO);

    /**
     * 用户登录校验（支持普通读者与管理员身份核对）。
     *
     * @param loginDTO 登录请求对象（包含用户名、明文密码、选择的登录身份 loginRole）
     * @return UserVO 登录成功后返回的用户基础信息（不含密码）
     */
    UserVO login(LoginDTO loginDTO);
}
